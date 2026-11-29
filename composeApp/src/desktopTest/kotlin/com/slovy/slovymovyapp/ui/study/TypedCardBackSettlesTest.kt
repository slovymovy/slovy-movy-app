package com.slovy.slovymovyapp.ui.study

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.slovy.slovymovyapp.i18n.UiText
import com.slovy.slovymovyapp.ui.ThemedPreview
import kotlin.test.Test
import kotlin.test.assertFalse

/**
 * The back of a typed card must stop laying itself out once its entrance glow is over. A check
 * sized from the word beside it, next to a word sized to the room the check leaves, once flipped a
 * long lemma between two font sizes on every frame: the card shook and the device never idled.
 *
 * Desktop only: it needs an off-screen scene, which the Android host tests do not have.
 */
class TypedCardBackSettlesTest {

    @Test
    fun correctBackSettlesForLongWords() {
        assertSettles(resultName = "correct") { StudyTypedResultUiState.Correct(hintedPositions = emptySet()) }
    }

    @Test
    fun synonymBackSettlesForLongWords() {
        assertSettles(resultName = "synonym") { word -> StudyTypedResultUiState.Synonym(attempt = word.reversed()) }
    }

    private fun assertSettles(resultName: String, result: (String) -> StudyTypedResultUiState) {
        for (word in LONG_WORDS) for (widthDp in PHONE_WIDTHS_DP) {
            val state = StudySessionUiState.Active(
                progress = StudySessionProgressUiState(current = 3, total = 12),
                card = StudyCardUiState.Typed(
                    id = "typed",
                    chipLabel = UiText.Plain("Type"),
                    promptText = "frightening",
                    partOfSpeech = UiText.Plain("adjective"),
                    lemma = word,
                    languageCode = "nl",
                    result = result(word),
                    back = StudyCardBackUiState(
                        headline = word,
                        isLemmaHeadline = true,
                        translations = "frightening, scary",
                        definition = "Causing fear.",
                    ),
                ),
                side = StudyCardSide.BACK,
                canOpenStudyFormats = false,
                ratingOptions = listOf(
                    StudyRatingUiState(StudyRating.AGAIN, "< 1min"),
                    StudyRatingUiState(StudyRating.GOOD, "1d"),
                ),
            )
            val scene = ImageComposeScene(
                width = widthDp * DENSITY.toInt(),
                height = SCREEN_HEIGHT_DP * DENSITY.toInt(),
                density = Density(DENSITY, 1f),
            ) {
                ThemedPreview(darkTheme = false) {
                    StudySessionScreenContent(state = state, onCancel = {}, onEnd = {})
                }
            }
            try {
                for (frame in 0 until SETTLE_FRAMES + IDLE_FRAMES) {
                    // Each frame comes back as a full-size image held in native memory, which the
                    // garbage collector does not see filling up: left open, they starve the machine.
                    scene.render(frame * FRAME_NANOS).close()
                    if (frame >= SETTLE_FRAMES) {
                        assertFalse(
                            scene.hasInvalidations(),
                            "The $resultName back of '$word' at ${widthDp}dp still redraws at frame $frame",
                        )
                    }
                }
            } finally {
                scene.close()
            }
        }
    }

    private companion object {
        val LONG_WORDS = listOf("angstaanjagend", "aansprakelijkheid", "verantwoordelijkheidsgevoel")
        val PHONE_WIDTHS_DP = listOf(360, 375, 390, 393, 402, 414, 430)
        const val SCREEN_HEIGHT_DP = 844
        const val DENSITY = 3f
        const val FRAME_NANOS = 16_000_000L

        // The check's glow runs for about a second; well past it, nothing may be pending.
        const val SETTLE_FRAMES = 120
        const val IDLE_FRAMES = 30
    }
}
