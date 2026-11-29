package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.learning.StudyFormat
import com.slovy.slovymovyapp.i18n.UiText

/**
 * The "How you'll practice" page: the path a word takes through the formats, as read-only steps,
 * and under it the one format the learner can switch off here, as a card that is the switch.
 */
data class StudyFormatsUiState(
    val intro: UiText,
    /** The studied language's code, shown as the glyph of the source-only card. */
    val languageCode: String,
    /** The always-shown steps in ladder order, the order the formats unlock in. */
    val steps: List<StudyFormatStepUiState>,
    /** The hardest format, the last step of the path and the page's only setting. */
    val sourceOnly: StudyFormatSwitchUiState,
)

/** The read-only steps of the path, in ladder order. */
enum class StudyFormatStep {
    WORD_TO_TRANSLATION,
    TRANSLATION_TO_WORD,
    FILL_THE_GAP,
    SPELLING,
    LISTEN,
}

data class StudyFormatStepUiState(
    val step: StudyFormatStep,
    val title: UiText,
    val description: UiText,
)

data class StudyFormatSwitchUiState(
    /** The format the card switches. */
    val format: StudyFormat,
    val title: UiText,
    val description: UiText,
    /** The difficulty tag shown after the title. */
    val label: UiText,
    val enabled: Boolean,
)
