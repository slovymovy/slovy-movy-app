package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.i18n.UiText
import slovymovyapp.composeapp.generated.resources.*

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
    val title: UiText,
    val description: UiText,
    /** The difficulty tag shown after the title. */
    val label: UiText,
    val enabled: Boolean,
)

fun studyFormatsUiState(language: Language, sourceOnlyEnabled: Boolean): StudyFormatsUiState =
    StudyFormatsUiState(
        intro = UiText.Resource(Res.string.study_explainer_intro),
        languageCode = language.code,
        steps = listOf(
            StudyFormatStepUiState(
                step = StudyFormatStep.WORD_TO_TRANSLATION,
                title = UiText.Resource(Res.string.study_explainer_word_to_translation_title),
                description = UiText.Resource(Res.string.study_explainer_word_to_translation),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.TRANSLATION_TO_WORD,
                title = UiText.Resource(Res.string.study_explainer_translation_to_word_title),
                description = UiText.Resource(Res.string.study_explainer_translation_to_word),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.FILL_THE_GAP,
                title = UiText.Resource(Res.string.study_explainer_fill_gap_title),
                description = UiText.Resource(Res.string.study_explainer_fill_gap),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.SPELLING,
                title = UiText.Resource(Res.string.study_explainer_spelling_title),
                description = UiText.Resource(Res.string.study_explainer_spelling),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.LISTEN,
                title = UiText.Resource(Res.string.study_explainer_listen_title),
                description = UiText.Resource(Res.string.study_explainer_listen),
            ),
        ),
        sourceOnly = StudyFormatSwitchUiState(
            title = UiText.Resource(Res.string.study_explainer_source_only_title, listOf(language.selfName)),
            description = UiText.Resource(Res.string.study_explainer_source_only),
            label = UiText.Resource(Res.string.study_explainer_label_hardest),
            enabled = sourceOnlyEnabled,
        ),
    )
