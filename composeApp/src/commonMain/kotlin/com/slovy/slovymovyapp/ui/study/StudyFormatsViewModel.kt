package com.slovy.slovymovyapp.ui.study

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slovy.slovymovyapp.analytics.Analytics
import com.slovy.slovymovyapp.analytics.AnalyticsEvent
import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.settings.SettingsRepository
import com.slovy.slovymovyapp.logging.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

class StudyFormatsViewModel(
    private val language: Language,
    private val settings: SettingsRepository,
    /** The learner's translation languages for a language, as the study session resolves them. */
    private val translationTargets: suspend (Language) -> List<Language>,
    private val appScope: CoroutineScope,
    private val source: String,
) : ViewModel() {
    var state by mutableStateOf<StudyFormatsUiState?>(null)
        private set
    val scrollState = ScrollState(0)

    private var hasTranslations = true

    init {
        viewModelScope.launch {
            hasTranslations = translationTargets(language).isNotEmpty()
            state = studyFormatsUiState(language, settings.isSourceOnlyEnabled(language), hasTranslations)
        }
    }

    fun toggleSourceOnly() {
        if (state?.sourceOnly?.switchable != true) return
        // Queue the write in tap order before the page can close. The next card reads the same setting.
        appScope.launch(start = CoroutineStart.UNDISPATCHED) {
            val enabled = try {
                settings.toggleSourceOnly(language)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.warn("StudyFormats", "Unable to save source-only setting for ${language.code}", e)
                return@launch
            }
            state = studyFormatsUiState(language, enabled, hasTranslations)
            Analytics.logEvent(
                AnalyticsEvent.STUDY_FORMAT_TOGGLED,
                mapOf("lang" to language.code, "format" to "source_only", "enabled" to enabled, "source" to source),
            )
        }
    }
}
