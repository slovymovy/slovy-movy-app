package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.i18n.UiText
import slovymovyapp.composeapp.generated.resources.*

/**
 * The "How you'll practice" page: the path a word takes through the formats, as read-only steps,
 * and under it the definition-only format as a card.
 *
 * With translation languages the steps are what the learner gets and the card is the page's one
 * setting, a switch. Without them every step is out of reach, because each needs a translation,
 * and the card is not a choice but the one format in use.
 */
data class StudyFormatsUiState(
    val intro: UiText,
    /** The studied language's code, shown as the glyph of the card. */
    val languageCode: String,
    /** The steps in ladder order, the order the formats unlock in. */
    val steps: List<StudyFormatStepUiState>,
    /** The definition-only format, the last step of the path. */
    val sourceOnly: StudyFormatCardUiState,
)

/** The read-only steps of the path, in ladder order. Every one of them needs a translation. */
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
    /** False when the language has no translation languages, so the format cannot be played. */
    val available: Boolean,
)

data class StudyFormatCardUiState(
    val title: UiText,
    val description: UiText,
    /** The difficulty tag shown after the title; none when the card is the only format in use. */
    val label: UiText?,
    /** Whether the format is played. Always true on a card that cannot be switched. */
    val enabled: Boolean,
    /** Whether the card is a switch. False when there is no other format to fall back to. */
    val switchable: Boolean,
)

/**
 * Builds the page for [language]. [hasTranslations] says whether the learner has a translation
 * language for it; [sourceOnlyEnabled] is the stored switch, which only matters when they do.
 */
fun studyFormatsUiState(
    language: Language,
    sourceOnlyEnabled: Boolean,
    hasTranslations: Boolean,
): StudyFormatsUiState {
    fun step(step: StudyFormatStep, title: UiText, description: UiText): StudyFormatStepUiState =
        StudyFormatStepUiState(step = step, title = title, description = description, available = hasTranslations)
    return StudyFormatsUiState(
        intro = UiText.Resource(
            if (hasTranslations) Res.string.study_explainer_intro else Res.string.study_explainer_intro_no_translations,
        ),
        languageCode = language.code,
        steps = listOf(
            step(
                StudyFormatStep.WORD_TO_TRANSLATION,
                UiText.Resource(Res.string.study_explainer_word_to_translation_title),
                UiText.Resource(Res.string.study_explainer_word_to_translation),
            ),
            step(
                StudyFormatStep.TRANSLATION_TO_WORD,
                UiText.Resource(Res.string.study_explainer_translation_to_word_title),
                UiText.Resource(Res.string.study_explainer_translation_to_word),
            ),
            step(
                StudyFormatStep.FILL_THE_GAP,
                UiText.Resource(Res.string.study_explainer_fill_gap_title),
                UiText.Resource(Res.string.study_explainer_fill_gap),
            ),
            step(
                StudyFormatStep.SPELLING,
                UiText.Resource(Res.string.study_explainer_spelling_title),
                UiText.Resource(Res.string.study_explainer_spelling),
            ),
            step(
                StudyFormatStep.LISTEN,
                UiText.Resource(Res.string.study_explainer_listen_title),
                UiText.Resource(Res.string.study_explainer_listen),
            ),
        ),
        sourceOnly = if (hasTranslations) {
            StudyFormatCardUiState(
                title = UiText.Resource(Res.string.study_explainer_source_only_title, listOf(language.selfName)),
                description = UiText.Resource(Res.string.study_explainer_source_only),
                label = UiText.Resource(Res.string.study_explainer_label_hardest),
                enabled = sourceOnlyEnabled,
                switchable = true,
            )
        } else {
            // Definitions are played whatever the stored switch says: there is nothing else.
            StudyFormatCardUiState(
                title = UiText.Resource(Res.string.study_explainer_source_only_title, listOf(language.selfName)),
                description = UiText.Resource(Res.string.study_explainer_definition),
                label = null,
                enabled = true,
                switchable = false,
            )
        },
    )
}
