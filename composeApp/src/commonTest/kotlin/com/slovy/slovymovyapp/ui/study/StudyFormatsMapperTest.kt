package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.i18n.UiText
import slovymovyapp.composeapp.generated.resources.Res
import slovymovyapp.composeapp.generated.resources.study_explainer_definition
import slovymovyapp.composeapp.generated.resources.study_explainer_fill_gap
import slovymovyapp.composeapp.generated.resources.study_explainer_intro
import slovymovyapp.composeapp.generated.resources.study_explainer_intro_no_translations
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

class StudyFormatsMapperTest {

    @Test
    fun pageListsEveryStepInLadderOrderAndOffersOnlySourceOnlyAsASwitch() {
        val page = studyFormatsUiState(Language.DUTCH, sourceOnlyEnabled = true, hasTranslations = true)

        assertEquals(
            StudyFormatStep.entries,
            page.steps.map { it.step },
            "Steps must follow the ladder, the order the families unlock in",
        )
        val intro = assertIs<UiText.Resource>(page.intro)
        assertEquals(Res.string.study_explainer_intro, intro.key)
        assertEquals("nl", page.languageCode, "The source-only card's glyph is the studied language's code")
    }

    @Test
    fun stepsCarryTheirFixedCopyAndTheCardNamesTheSourceLanguage() {
        val page = studyFormatsUiState(Language.DUTCH, sourceOnlyEnabled = true, hasTranslations = true)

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
        assertTrue(studyFormatsUiState(Language.DUTCH, sourceOnlyEnabled = true, hasTranslations = true).sourceOnly.enabled)
        assertFalse(studyFormatsUiState(Language.DUTCH, sourceOnlyEnabled = false, hasTranslations = true).sourceOnly.enabled)
    }

    @Test
    fun withTranslationsEveryStepIsAvailableAndTheCardIsASwitch() {
        val page = studyFormatsUiState(Language.DUTCH, sourceOnlyEnabled = true, hasTranslations = true)

        assertTrue(page.steps.all { it.available }, "Every step is played with a translation language")
        assertTrue(page.sourceOnly.switchable)
    }

    @Test
    fun withoutTranslationsTheStepsAreOutOfReachAndTheCardIsTheOnlyFormat() {
        // The stored switch is off, yet definitions are all that can be played.
        val page = studyFormatsUiState(Language.DUTCH, sourceOnlyEnabled = false, hasTranslations = false)

        assertEquals(StudyFormatStep.entries, page.steps.map { it.step }, "The steps are still listed")
        assertTrue(page.steps.none { it.available }, "Every step needs a translation")
        assertFalse(page.sourceOnly.switchable, "There is nothing to fall back to, so nothing to switch")
        assertTrue(page.sourceOnly.enabled, "Definitions are played whatever the stored switch says")
        assertEquals(null, page.sourceOnly.label, "The only format in use is not tagged as the hardest")
        val intro = assertIs<UiText.Resource>(page.intro)
        assertEquals(Res.string.study_explainer_intro_no_translations, intro.key)
        val title = assertIs<UiText.Resource>(page.sourceOnly.title)
        assertEquals(Res.string.study_explainer_source_only_title, title.key)
        assertEquals(listOf(Language.DUTCH.selfName), title.args)
        val description = assertIs<UiText.Resource>(page.sourceOnly.description)
        assertEquals(Res.string.study_explainer_definition, description.key)
    }

    private fun StudyFormatsUiState.step(step: StudyFormatStep): StudyFormatStepUiState =
        assertNotNull(steps.firstOrNull { it.step == step }, "Missing step $step")
}
