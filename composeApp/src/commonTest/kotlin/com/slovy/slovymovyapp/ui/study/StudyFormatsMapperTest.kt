package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.learning.Card
import com.slovy.slovymovyapp.data.learning.CardKind
import com.slovy.slovymovyapp.data.learning.CardScheduling
import com.slovy.slovymovyapp.data.learning.CardState
import com.slovy.slovymovyapp.data.learning.CardVariant
import com.slovy.slovymovyapp.data.learning.StudyFormat
import com.slovy.slovymovyapp.data.learning.StudyFormatSelection
import com.slovy.slovymovyapp.data.learning.session.SessionCard
import com.slovy.slovymovyapp.data.remote.WordResult
import com.slovy.slovymovyapp.i18n.UiText
import slovymovyapp.composeapp.generated.resources.Res
import slovymovyapp.composeapp.generated.resources.study_explainer_fill_gap
import slovymovyapp.composeapp.generated.resources.study_explainer_intro
import slovymovyapp.composeapp.generated.resources.study_explainer_label_hardest
import slovymovyapp.composeapp.generated.resources.study_explainer_listen
import slovymovyapp.composeapp.generated.resources.study_explainer_source_only
import slovymovyapp.composeapp.generated.resources.study_explainer_source_only_title
import slovymovyapp.composeapp.generated.resources.study_explainer_spelling
import slovymovyapp.composeapp.generated.resources.study_explainer_translation_to_word
import slovymovyapp.composeapp.generated.resources.study_explainer_word_to_translation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class StudyFormatsMapperTest {

    private val bothOff = StudyFormatSelection(emptySet(), playsTranslationKinds = true)

    @Test
    fun pageListsEveryStepInLadderOrderAndOffersOnlySourceOnlyAsASwitch() {
        val page = studyFormatsUiState(Language.DUTCH, StudyFormatSelection.ALL)

        assertEquals(
            StudyFormatStep.entries,
            page.steps.map { it.step },
            "Steps must follow the ladder, the order the families unlock in",
        )
        assertEquals(StudyFormat.SOURCE_ONLY, page.sourceOnly.format, "The card switches the hardest format")
        val intro = assertIs<UiText.Resource>(page.intro)
        assertEquals(Res.string.study_explainer_intro, intro.key)
        assertEquals("nl", page.languageCode, "The source-only card's glyph is the studied language's code")
    }

    @Test
    fun stepsCarryTheirFixedCopyAndTheCardNamesTheSourceLanguage() {
        val page = studyFormatsUiState(Language.DUTCH, StudyFormatSelection.ALL)

        val expectedDescriptions = mapOf(
            StudyFormatStep.WORD_TO_TRANSLATION to Res.string.study_explainer_word_to_translation,
            StudyFormatStep.TRANSLATION_TO_WORD to Res.string.study_explainer_translation_to_word,
            StudyFormatStep.FILL_THE_GAP to Res.string.study_explainer_fill_gap,
            StudyFormatStep.SPELLING to Res.string.study_explainer_spelling,
            StudyFormatStep.LISTEN to Res.string.study_explainer_listen,
        )
        expectedDescriptions.forEach { (step, key) ->
            val description = assertIs<UiText.Resource>(page.step(step).description, "Description of $step")
            assertEquals(key, description.key, "Description of $step")
        }
        val sourceOnlyDescription = assertIs<UiText.Resource>(page.sourceOnly.description)
        assertEquals(Res.string.study_explainer_source_only, sourceOnlyDescription.key)
        val sourceOnlyTitle = assertIs<UiText.Resource>(page.sourceOnly.title)
        assertEquals(Res.string.study_explainer_source_only_title, sourceOnlyTitle.key)
        assertEquals(
            listOf(Language.DUTCH.selfName),
            sourceOnlyTitle.args,
            "The source-only card must name the studied language as it names itself",
        )
        val hardest = assertIs<UiText.Resource>(page.sourceOnly.label)
        assertEquals(Res.string.study_explainer_label_hardest, hardest.key)
    }

    @Test
    fun cardFollowsTheSourceOnlyFormat() {
        assertTrue(studyFormatsUiState(Language.DUTCH, StudyFormatSelection.ALL).sourceOnly.enabled)
        assertFalse(studyFormatsUiState(Language.DUTCH, bothOff).sourceOnly.enabled)
        assertTrue(
            studyFormatsUiState(
                Language.DUTCH,
                StudyFormatSelection(setOf(StudyFormat.SOURCE_ONLY), playsTranslationKinds = true),
            ).sourceOnly.enabled,
            "The easiest format has no control on the page and does not change the card",
        )
    }

    @Test
    fun targetOnlySetupHasNoPage() {
        val card = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_SOURCE_DEFINITION, targetLang = null),
            translationTargets = emptyList(),
        )

        assertFalse(card.hasStudyFormatsPage(), "Without translation languages there is one format and nothing to choose")
    }

    @Test
    fun unknownLanguageHasNoPage() {
        val card = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.ENGLISH),
            langCode = "xx",
        )

        assertFalse(card.hasStudyFormatsPage(), "A language the app does not know cannot name itself on the page")
    }

    @Test
    fun bilingualSetupHasAPage() {
        val card = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.ENGLISH),
        )

        assertTrue(card.hasStudyFormatsPage())
    }

    private fun StudyFormatsUiState.step(step: StudyFormatStep): StudyFormatStepUiState =
        assertNotNull(steps.firstOrNull { it.step == step }, "Missing step $step")

    private fun sessionCard(
        variant: CardVariant,
        translationTargets: List<Language>,
        langCode: String = Language.DUTCH.code,
    ): SessionCard =
        SessionCard(
            card = Card(
                id = Uuid.parse("00000000-0000-0000-0000-000000000201"),
                senseId = Uuid.parse("00000000-0000-0000-0000-000000000101"),
                lemmaId = Uuid.parse("00000000-0000-0000-0000-000000000301"),
                langCode = langCode,
                family = variant.kind.family,
                answerKey = "gezellig",
                scheduling = CardScheduling(
                    state = CardState.REVIEW,
                    stability = 1.0,
                    difficulty = 1.0,
                    dueEpochMs = 0L,
                    lastReviewEpochMs = null,
                    reps = 0,
                    lapses = 0,
                    createdAtEpochMs = 0L,
                    availableAfterEpochMs = null,
                    suspended = false,
                ),
            ),
            variant = variant,
            wordResult = WordResult(card = null),
            senseId = "00000000-0000-0000-0000-000000000101",
            example = null,
            translationTargets = translationTargets,
        )
}
