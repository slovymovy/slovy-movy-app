package com.slovy.slovymovyapp.speech


import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.logging.AppLogger
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.AVFAudio.*
import platform.Foundation.NSSelectorFromString
import platform.Foundation.NSRange
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.darwin.NSObject

actual class TextToSpeechManager actual constructor(androidContext: Any?) : SpeechPlayer {

    private val synthesizer = AVSpeechSynthesizer()
    private val delegate = TTSDelegate()
    private var currentVoice: AVSpeechSynthesisVoice? = null

    private val statusListeners = mutableMapOf<Any, (TTSStatus) -> Unit>()

    // Generation counter to track speech requests and ignore stale callbacks
    private var speechGeneration: Long = 0

    init {
        synthesizer.delegate = delegate
        delegate.setCallbacks(
            onStart = { statusListeners.values.toList().forEach { it(TTSStatus.SPEAKING) } },
            onSpeechEnded = { generation ->
                // Only deactivate if this callback is for the current generation
                if (generation == speechGeneration) {
                    deactivateAudioSession()
                    statusListeners.values.toList().forEach { it(TTSStatus.IDLE) }
                }
            }
        )
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun activateAudioSession() {
        val audioSession = AVAudioSession.sharedInstance()
        try {
            // Reapply category each time to ensure ducking is configured
            // (another component may have changed the session category)
            audioSession.setCategory(
                AVAudioSessionCategoryPlayback,
                AVAudioSessionCategoryOptionDuckOthers,
                null
            )
            audioSession.setActive(true, null)
        } catch (e: Exception) {
            AppLogger.warn(TAG, "Unable to activate iOS audio session for speech playback", e)
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun deactivateAudioSession() {
        val audioSession = AVAudioSession.sharedInstance()
        try {
            audioSession.setActive(
                false,
                AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
                null
            )
        } catch (e: Exception) {
            AppLogger.warn(TAG, "Unable to deactivate iOS audio session after speech playback", e)
        }
    }

    actual fun speak(text: String, language: Language) {
        val voices = AVSpeechSynthesisVoice.speechVoices()
        val voicesForLanguage = voices
            .filterIsInstance<AVSpeechSynthesisVoice>()
            .filter { it.language.startsWith(language.code) }
        val voiceForLanguage = voicesForLanguage.firstOrNull { it.isEnabledByDefault() }
            ?: voicesForLanguage.firstOrNull()
        if (voiceForLanguage == null) {
            AppLogger.warn(TAG, "No iOS TTS voice available for ${language.code}", null)
            // Nothing will play: silence whatever still does, so the IDLE reported here is true.
            stop()
            return
        }
        currentVoice = voiceForLanguage
        speak(text)
    }

    actual override fun speak(text: String) {
        // Nothing will follow the flush on these paths, so end the current speech through stop(), which
        // reports IDLE itself instead of waiting for a cancel callback.
        if (text.isEmpty()) {
            stop()
            return
        }
        val voice = currentVoice ?: run {
            AppLogger.warn(TAG, "Cannot play iOS speech without a selected voice", null)
            stop()
            return
        }
        // Forget the current utterance BEFORE flushing it: its cancel callback (which may run inside the
        // flush) must not report IDLE and release the audio session when a new utterance follows at once.
        delegate.clearUtterances()
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        // Increment generation for the new utterance
        speechGeneration++
        activateAudioSession()
        val utterance = AVSpeechUtterance.speechUtteranceWithString(text)
        //TODO maybe we need to make speed configurable
        utterance.rate = 0.3f
        utterance.pitchMultiplier = 1.0f
        utterance.volume = 1.0f
        utterance.voice = voice

        // Register this utterance with its generation before speaking
        delegate.registerUtterance(utterance, speechGeneration)
        synthesizer.speakUtterance(utterance)
    }

    actual override suspend fun getAvailableLanguages(): List<Text2SpeechLanguage> =
        withContext(Dispatchers.IO) {
            val languages = mutableListOf<Text2SpeechLanguage>()
            val availableVoices = AVSpeechSynthesisVoice.speechVoices()

            val availableLanguage = availableVoices
                .map { (it as AVSpeechSynthesisVoice).language }
                .toSet()

            Language.entries.forEach { language ->
                val isAvailable = availableLanguage.any {
                    it.startsWith(language.code) || language.code.startsWith(it)
                }

                languages.add(
                    Text2SpeechLanguage(
                        language = language,
                        isAvailable = isAvailable,
                        missingData = false
                    )
                )
            }

            languages
        }

    actual override suspend fun getVoicesForLanguage(language: Text2SpeechLanguage): List<Text2SpeechVoice> =
        withContext(Dispatchers.IO) {
            val allVoices = AVSpeechSynthesisVoice.speechVoices()

            allVoices
                .map { it as AVSpeechSynthesisVoice }
                .filter { voice ->
                    voice.language.startsWith(language.language.code) ||
                            language.language.code.startsWith(voice.language)
                }
                .map { voice ->
                    Text2SpeechVoice(
                        id = voice.identifier,
                        name = voice.name,
                        language = language.language,
                        localeTag = voice.language,
                        quality = when (voice.quality) {
                            AVSpeechSynthesisVoiceQualityPremium -> VoiceQuality.BEST
                            AVSpeechSynthesisVoiceQualityEnhanced -> VoiceQuality.GOOD
                            else -> VoiceQuality.MEDIUM
                        },
                        networkConnectionRequired = false,
                        enabledByDefault = voice.isEnabledByDefault()
                    )
                }
        }

    actual override fun setVoice(voice: Text2SpeechVoice) {
        val selectedVoice = AVSpeechSynthesisVoice.voiceWithIdentifier(voice.id)
        if (selectedVoice == null) {
            AppLogger.warn(TAG, "Unable to select iOS TTS voice ${voice.id}", null)
        }
        currentVoice = selectedVoice
    }

    actual override fun openSettings() {
        //TODO will work not for all iOS, in general access to device settings can be restricted grom app.
        val settingsUrl = NSURL.URLWithString("App-prefs:root=General&path=ACCESSIBILITY/VOICEOVER/Speech")
        if (settingsUrl != null && UIApplication.sharedApplication.canOpenURL(settingsUrl)) {
            UIApplication.sharedApplication.openURL(settingsUrl, emptyMap<Any?, Any>(), null)
        }
    }

    // iOS exposes a single system synthesizer; there is no engine to rebind.
    actual override fun stop() {
        // Forget the utterance BEFORE stopping so its cancel callback is ignored; IDLE is reported below
        delegate.clearUtterances()
        // Stop synthesizer to cancel any queued utterances
        synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        // Deactivate session and set idle state
        deactivateAudioSession()
        statusListeners.values.toList().forEach { it(TTSStatus.IDLE) }
    }

    actual override fun addOnStatusChangeListener(key: Any, listener: (TTSStatus) -> Unit) {
        statusListeners[key] = listener
    }

    actual override fun removeOnStatusChangeListener(key: Any) {
        statusListeners.remove(key)
    }
}

private const val TAG = "TextToSpeechManager"

private fun AVSpeechSynthesisVoice.isEnabledByDefault(): Boolean {
    val canReadVoiceTraits = hasVoiceTraits()
    val blockedByTrait = hasVoiceTrait(AVSpeechSynthesisVoiceTraitIsNoveltyVoice) ||
            hasVoiceTrait(AVSpeechSynthesisVoiceTraitIsPersonalVoice)
    val blockedByFallbackName = !canReadVoiceTraits && hasKnownNoveltyName()

    return !blockedByTrait &&
            !blockedByFallbackName &&
            isSystemDefaultVoiceForLocale()
}

@OptIn(ExperimentalForeignApi::class)
private fun AVSpeechSynthesisVoice.hasVoiceTraits(): Boolean {
    return respondsToSelector(NSSelectorFromString("voiceTraits"))
}

@OptIn(ExperimentalForeignApi::class)
private fun AVSpeechSynthesisVoice.hasVoiceTrait(trait: ULong): Boolean {
    if (!hasVoiceTraits()) return false
    return (voiceTraits and trait) != 0uL
}

private fun AVSpeechSynthesisVoice.hasKnownNoveltyName(): Boolean {
    val searchableName = "${identifier.lowercase()} ${name.lowercase()}"
    return KNOWN_NOVELTY_VOICE_NAMES.any { it in searchableName }
}

private fun AVSpeechSynthesisVoice.isSystemDefaultVoiceForLocale(): Boolean {
    return AVSpeechSynthesisVoice.voiceWithLanguage(language)?.identifier == identifier
}

private val KNOWN_NOVELTY_VOICE_NAMES = setOf(
    "bad news",
    "bahh",
    "bells",
    "boing",
    "bubbles",
    "cellos",
    "deranged",
    "fred",
    "good news",
    "hysterical",
    "junior",
    "organ",
    "princess",
    "trinoids",
    "whisper",
    "zarvox"
)

@OptIn(ExperimentalForeignApi::class)
private class TTSDelegate : NSObject(), AVSpeechSynthesizerDelegateProtocol {

    private var onStart: (() -> Unit)? = null
    private var onSpeechEnded: ((Long) -> Unit)? = null

    private var started: Boolean = false

    // The one utterance whose end is still awaited (speak() always flushes the queue first), and its generation.
    private var currentUtterance: AVSpeechUtterance? = null
    private var currentGeneration: Long = -1

    // Whether the awaited utterance has reported any start-of-speech callback yet.
    private var begun: Boolean = false

    fun setCallbacks(
        onStart: () -> Unit,
        onSpeechEnded: (Long) -> Unit
    ) {
        this.onStart = onStart
        this.onSpeechEnded = onSpeechEnded
    }

    fun registerUtterance(utterance: AVSpeechUtterance, generation: Long) {
        currentUtterance = utterance
        currentGeneration = generation
        started = false
        begun = false
    }

    fun clearUtterances() {
        // Forget the utterance so any pending callbacks are ignored
        currentUtterance = null
        currentGeneration = -1
        started = false
        begun = false
    }

    // Callbacks of a flushed utterance can arrive after the next one is registered, so each callback is
    // matched to the awaited utterance by reference (=== rather than isEqual, which may compare by value).
    private fun isCurrent(utterance: AVSpeechUtterance): Boolean = currentUtterance === utterance

    // iOS 27.2 hands the delegate a different instance than the one passed to speakUtterance, so the
    // reference never matches there and the text is all that is left to compare. A replay carries the
    // same text as the utterance it flushed, which is why didFinish and didCancel add their own rules.
    private fun hasCurrentText(utterance: AVSpeechUtterance): Boolean {
        val current = currentUtterance ?: return false
        return current.speechString == utterance.speechString
    }

    // Does not ask synthesizer.isSpeaking(): the queue never holds a second utterance, and the flag is not
    // guaranteed to be cleared yet while the end callback runs.
    private fun endCurrent() {
        val generation = currentGeneration
        currentUtterance = null
        currentGeneration = -1
        started = false
        begun = false
        onSpeechEnded?.invoke(generation)
    }

    @ObjCSignatureOverride
    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        didStartSpeechUtterance: AVSpeechUtterance
    ) {
        if (isCurrent(didStartSpeechUtterance) || hasCurrentText(didStartSpeechUtterance)) begun = true
    }

    @ObjCSignatureOverride
    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        didFinishSpeechUtterance: AVSpeechUtterance
    ) {
        // A finish matched by text only counts once the awaited utterance has begun: the finish of the
        // previous utterance, still on its way when the same text is replayed, arrives before that.
        val current = isCurrent(didFinishSpeechUtterance) || (begun && hasCurrentText(didFinishSpeechUtterance))
        if (current) {
            endCurrent()
        } else {
            AppLogger.debug(TAG, null) { "Ignored didFinish of an utterance that is no longer awaited" }
        }
    }

    @ObjCSignatureOverride
    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        didCancelSpeechUtterance: AVSpeechUtterance
    ) {
        // By reference only: a cancel is what flushing the previous utterance produces, and it can arrive
        // after the replay has begun, so the text cannot tell the two apart. speak() and stop() report
        // their own IDLE; this is left for cancels the app did not ask for.
        if (isCurrent(didCancelSpeechUtterance)) endCurrent()
    }

    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        willSpeakRangeOfSpeechString: CValue<NSRange>,
        utterance: AVSpeechUtterance
    ) {
        // A range callback delivered after the utterance ended must not flip the status back to SPEAKING.
        if (!isCurrent(utterance) && !hasCurrentText(utterance)) return
        begun = true
        if (!started) {
            started = true
            onStart?.invoke()
        }
    }
}
