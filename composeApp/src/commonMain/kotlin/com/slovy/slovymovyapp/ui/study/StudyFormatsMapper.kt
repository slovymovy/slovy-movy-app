package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.learning.StudyFormat
import com.slovy.slovymovyapp.data.learning.StudyFormatSelection
import com.slovy.slovymovyapp.data.learning.session.SessionCard
import com.slovy.slovymovyapp.i18n.UiText
import slovymovyapp.composeapp.generated.resources.*

/**
 * Builds the formats page for [language] from the learner's current [selection]. Only the
 * source-only format is offered as a switch; the steps before it are always shown as part of
 * the path.
 */
fun studyFormatsUiState(language: Language, selection: StudyFormatSelection): StudyFormatsUiState =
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
            format = StudyFormat.SOURCE_ONLY,
            title = UiText.Resource(Res.string.study_explainer_source_only_title, listOf(language.selfName)),
            description = UiText.Resource(Res.string.study_explainer_source_only),
            label = UiText.Resource(Res.string.study_explainer_label_hardest),
            enabled = StudyFormat.SOURCE_ONLY in selection.enabled,
        ),
    )

/**
 * Whether the formats page exists for this card: only with translation languages, since without
 * them there is one format and nothing to choose, and only for a known language. The menu row
 * and the page both use this, so the row never opens nothing.
 */
fun SessionCard.hasStudyFormatsPage(): Boolean =
    translationTargets.isNotEmpty() && Language.fromCodeOrNull(card.langCode) != null
