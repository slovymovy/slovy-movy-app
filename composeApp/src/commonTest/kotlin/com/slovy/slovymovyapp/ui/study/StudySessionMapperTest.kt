package com.slovy.slovymovyapp.ui.study

import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.favorites.FavoritesRepository.Companion.normalizeLemma
import com.slovy.slovymovyapp.data.learning.Card
import com.slovy.slovymovyapp.data.learning.CardKind
import com.slovy.slovymovyapp.data.learning.CardScheduling
import com.slovy.slovymovyapp.data.learning.CardState
import com.slovy.slovymovyapp.data.learning.CardVariant
import com.slovy.slovymovyapp.data.learning.session.ExamplePair
import com.slovy.slovymovyapp.data.learning.session.SessionCard
import com.slovy.slovymovyapp.data.remote.LanguageCard
import com.slovy.slovymovyapp.data.remote.LanguageCardExample
import com.slovy.slovymovyapp.data.remote.LanguageCardPosEntry
import com.slovy.slovymovyapp.data.remote.LanguageCardResponseSense
import com.slovy.slovymovyapp.data.remote.LanguageCardTranslation
import com.slovy.slovymovyapp.data.remote.LearnerLevel
import com.slovy.slovymovyapp.data.remote.PartOfSpeech
import com.slovy.slovymovyapp.data.remote.SenseFrequency
import com.slovy.slovymovyapp.data.remote.WordResult
import com.slovy.slovymovyapp.i18n.UiText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

private const val PrimarySenseId = "00000000-0000-0000-0000-000000000101"

class StudySessionMapperTest {

    @Test
    fun mapsWordToTranslationRecognitionCard() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("gezellig", mapped.promptWord)
        assertEquals(StudyRecognitionMode.BILINGUAL, mapped.mode)
        assertEquals("cosy, sociable", mapped.back.headline)
        assertFalse(mapped.back.isMultiLanguageHeadline, "Single-language headline keeps full size")
        assertEquals("a feeling of warmth", mapped.back.definition)
        assertEquals("een gevoel van warmte", mapped.back.definitionTranslation)
        assertEquals("Het was zo <w>gezellig</w>.", mapped.back.examples.single().text)
        assertEquals("It was so cosy.", mapped.back.examples.single().translation)
    }

    @Test
    fun bilingualBackShowsStudiedWordUnderTranslation() {
        val otherSenseId = "00000000-0000-0000-0000-000000000102"
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            studiedSenseIds = setOf(PrimarySenseId, otherSenseId),
            extraSenses = listOf(
                buildSense(
                    senseId = otherSenseId,
                    definition = "convivial gathering",
                    translation = "sociable evening",
                    exampleText = "Een <w>gezellig</w> avondje.",
                    exampleTranslation = "A cosy evening.",
                ),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        // The headline stays the answer; the word the learner was asked about sits below it so the
        // back can be read without flipping back. No speaker here — the front already voices it.
        assertEquals("cosy, sociable", mapped.back.headline)
        assertEquals("gezellig", mapped.back.sourceWord)
        assertNull(mapped.back.audioText, "The front of this card already carries the speaker")
        mapped.senses.forEach { senseUi ->
            assertEquals(
                "gezellig",
                senseUi.back.sourceWord,
                "Every swipeable sense back must repeat the studied word",
            )
        }
    }

    @Test
    fun lemmaHeadlineBackOmitsSourceWord() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_SOURCE_DEFINITION, targetLang = null),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("gezellig", mapped.back.headline)
        assertNull(mapped.back.sourceWord, "The word is already the headline; it must not repeat")
    }

    @Test
    fun bilingualRecognitionFiltersSensesToStudiedOnly() {
        val studiedSenseId = "00000000-0000-0000-0000-000000000101"
        val otherSenseId = "00000000-0000-0000-0000-000000000102"
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            studiedSenseIds = setOf(studiedSenseId, otherSenseId),
            extraSenses = listOf(
                buildSense(
                    senseId = otherSenseId,
                    definition = "convivial gathering",
                    translation = "sociable evening",
                    exampleText = "Een <w>gezellig</w> avondje.",
                    exampleTranslation = "A cosy evening.",
                ),
                buildSense(
                    senseId = "00000000-0000-0000-0000-000000000103",
                    definition = "not-studied",
                    translation = "not-studied-translation",
                    exampleText = "Niet bestudeerd.",
                    exampleTranslation = "Not studied.",
                ),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(studiedSenseId, mapped.activeSenseId)
        assertEquals(listOf(studiedSenseId, otherSenseId), mapped.senses.map { it.id })
        assertEquals(listOf(1, 2), mapped.senses.map { it.num })
        val activeSenseBack = mapped.senses.single { it.id == studiedSenseId }.back
        assertEquals(mapped.back.headline, activeSenseBack.headline)
        assertEquals(mapped.back.definition, activeSenseBack.definition)
        assertEquals(
            mapped.back.examples.single().text,
            activeSenseBack.examples.single().text,
        )
        val otherBack = mapped.senses.single { it.id == otherSenseId }.back
        assertEquals("sociable evening", otherBack.headline)
        assertEquals("convivial gathering", otherBack.definition)
        assertEquals("Een <w>gezellig</w> avondje.", otherBack.examples.single().text)
        assertEquals("A cosy evening.", otherBack.examples.single().translation)
    }

    @Test
    fun monolingualRecognitionPopulatesStudiedSenses() {
        val studiedSenseId = "00000000-0000-0000-0000-000000000101"
        val otherSenseId = "00000000-0000-0000-0000-000000000102"
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_SOURCE_DEFINITION, targetLang = null),
            studiedSenseIds = setOf(studiedSenseId, otherSenseId),
            extraSenses = listOf(
                buildSense(
                    senseId = otherSenseId,
                    definition = "convivial gathering",
                    translation = "sociable evening",
                    exampleText = "Een <w>gezellig</w> avondje.",
                    exampleTranslation = "A cosy evening.",
                ),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(StudyRecognitionMode.MONOLINGUAL, mapped.mode)
        assertEquals(studiedSenseId, mapped.activeSenseId)
        assertEquals(listOf(studiedSenseId, otherSenseId), mapped.senses.map { it.id })
        mapped.senses.forEach { senseUi ->
            assertEquals("gezellig", senseUi.back.headline)
        }
        assertEquals("een gevoel van warmte", mapped.senses.first().back.definition)
        assertEquals("convivial gathering", mapped.senses.last().back.definition)
    }

    @Test
    fun mapsListeningTranslationCard() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.LISTENING_TRANSLATION, targetLang = Language.ENGLISH.code),
        )

        val mapped = assertIs<StudyCardUiState.Listening>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("gezellig", mapped.promptAudioText)
        assertEquals("gezellig", mapped.back.headline)
        assertEquals("cosy, sociable", mapped.back.translations)
        assertEquals("een gevoel van warmte", mapped.back.definition)
        assertEquals("a feeling of warmth", mapped.back.definitionTranslation)
        assertEquals("Het was zo <w>gezellig</w>.", mapped.back.examples.single().text)
        assertEquals("It was so cosy.", mapped.back.examples.single().translation)
    }

    @Test
    fun sourceBackShowsAllConfiguredTranslationLanguagesEqually() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.RUSSIAN, Language.ENGLISH),
            extraTranslations = mapOf(
                Language.RUSSIAN to listOf(LanguageCardTranslation(targetLangWord = "уютный")),
            ),
            extraTargetLangDefinitions = mapOf(Language.RUSSIAN to "чувство тепла"),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        // Same bullet-per-language block as the word-details screen, one line per language.
        assertEquals("• cosy, sociable\n• уютный", mapped.back.translations)
        assertEquals("• a feeling of warmth\n• чувство тепла", mapped.back.definitionTranslation)
    }

    @Test
    fun translationToWordTyped_rendersTheTypedCard() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD_TYPED, targetLang = Language.ENGLISH.code),
        )

        val mapped = assertIs<StudyCardUiState.Typed>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("cosy, sociable", mapped.promptText, "The prompt is the translation cue")
        assertEquals("gezellig", mapped.lemma, "The expected answer is the lemma")
        assertEquals("nl", mapped.languageCode, "The keyboard hint locale is the studied language")
        assertEquals(UiText.Resource(PartOfSpeech.ADJECTIVE.displayName), mapped.partOfSpeech, "The entry's part of speech becomes the placeholder")
        assertEquals("gezellig", mapped.back.headline, "The back is the same source back as the tap-to-check card")
        assertTrue(mapped.back.isLemmaHeadline)
        assertFalse(mapped.canCheck, "Nothing typed yet, so Check stays disabled")
    }

    @Test
    fun sourceBackSkipsConfiguredLanguagesWithoutData_andDropsBulletsForSingleLanguage() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.ENGLISH, Language.RUSSIAN),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        // Russian is configured but has no data for this sense, so only English renders — and a
        // single displayed language needs no bullet prefix.
        assertEquals("cosy, sociable", mapped.back.translations)
    }

    @Test
    fun oneMultiLanguageBlockBulletsBothBlocks() {
        // Words exist in EN+RU but a definition translation only in EN: both blocks still agree
        // on the bulleted format so one card never mixes styles.
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.ENGLISH, Language.RUSSIAN),
            extraTranslations = mapOf(
                Language.RUSSIAN to listOf(LanguageCardTranslation(targetLangWord = "уютный")),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("• cosy, sociable\n• уютный", mapped.back.translations)
        assertEquals("• a feeling of warmth", mapped.back.definitionTranslation)
    }

    @Test
    fun blankAndDuplicateTranslationDataIsFilteredFromTheBack() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.ENGLISH, Language.RUSSIAN),
            extraTranslations = mapOf(
                Language.RUSSIAN to listOf(
                    LanguageCardTranslation(targetLangWord = "уютный"),
                    LanguageCardTranslation(targetLangWord = ""),
                    LanguageCardTranslation(targetLangWord = "уютный"),
                ),
            ),
            extraTargetLangDefinitions = mapOf(Language.RUSSIAN to ""),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        // Blank and duplicate words are dropped; the blank Russian definition produces no orphan
        // bullet line.
        assertEquals("• cosy, sociable\n• уютный", mapped.back.translations)
        assertEquals("• a feeling of warmth", mapped.back.definitionTranslation)
    }

    @Test
    fun monolingualBackStaysTranslationFree() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_SOURCE_DEFINITION, targetLang = null),
            translationTargets = listOf(Language.ENGLISH, Language.RUSSIAN),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertNull(mapped.back.translations)
        assertNull(mapped.back.definitionTranslation)
    }

    @Test
    fun bilingualBackShowsAllConfiguredLanguagesEqually() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            translationTargets = listOf(Language.ENGLISH, Language.RUSSIAN),
            extraTranslations = mapOf(
                Language.RUSSIAN to listOf(LanguageCardTranslation(targetLangWord = "уютный")),
            ),
            extraTargetLangDefinitions = mapOf(Language.RUSSIAN to "чувство тепла"),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        // The answer headline and the definition both carry every configured language in the
        // shared format; the source-language definition follows below.
        assertEquals("• cosy, sociable\n• уютный", mapped.back.headline)
        assertTrue(mapped.back.isMultiLanguageHeadline, "Multi-language headline must step the type down")
        assertNull(mapped.back.translations)
        assertEquals("• a feeling of warmth\n• чувство тепла", mapped.back.definition)
        assertEquals("een gevoel van warmte", mapped.back.definitionTranslation)
    }

    @Test
    fun mapsSynonymsWithLibraryAwareness() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            synonyms = listOf("knus", "aangenaam", "prettig"),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(
            sessionCard.toStudyCardUiState(setOf(normalizeLemma("Knus"), normalizeLemma("prettig"))),
        )

        assertEquals(
            listOf(
                StudySynonymUiState("knus", known = true),
                StudySynonymUiState("prettig", known = true),
                StudySynonymUiState("aangenaam", known = false),
            ),
            mapped.back.synonyms,
        )
    }

    @Test
    fun listeningCardPopulatesStudiedSenses() {
        val studiedSenseId = "00000000-0000-0000-0000-000000000101"
        val otherSenseId = "00000000-0000-0000-0000-000000000102"
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.LISTENING_TRANSLATION, targetLang = Language.ENGLISH.code),
            studiedSenseIds = setOf(studiedSenseId, otherSenseId),
            extraSenses = listOf(
                buildSense(
                    senseId = otherSenseId,
                    definition = "convivial gathering",
                    translation = "sociable evening",
                    exampleText = "Een <w>gezellig</w> avondje.",
                    exampleTranslation = "A cosy evening.",
                ),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Listening>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(studiedSenseId, mapped.activeSenseId)
        assertEquals(listOf(studiedSenseId, otherSenseId), mapped.senses.map { it.id })
        assertEquals(listOf(1, 2), mapped.senses.map { it.num })
        val activeSenseBack = mapped.senses.single { it.id == studiedSenseId }.back
        assertEquals("gezellig", activeSenseBack.headline)
        assertEquals("cosy, sociable", activeSenseBack.translations)
        assertEquals("een gevoel van warmte", activeSenseBack.definition)
        val otherBack = mapped.senses.single { it.id == otherSenseId }.back
        assertEquals("gezellig", otherBack.headline)
        assertEquals("sociable evening", otherBack.translations)
        assertEquals("convivial gathering", otherBack.definition)
    }

    @Test
    fun productionCardPopulatesStudiedSensesForBackSide() {
        val studiedSenseId = "00000000-0000-0000-0000-000000000101"
        val otherSenseId = "00000000-0000-0000-0000-000000000102"
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            studiedSenseIds = setOf(studiedSenseId, otherSenseId),
            extraSenses = listOf(
                buildSense(
                    senseId = otherSenseId,
                    definition = "convivial gathering",
                    translation = "sociable evening",
                    exampleText = "Een <w>gezellig</w> avondje.",
                    exampleTranslation = "A cosy evening.",
                ),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(studiedSenseId, mapped.activeSenseId)
        assertEquals(listOf(studiedSenseId, otherSenseId), mapped.senses.map { it.id })
        assertEquals("gezellig", mapped.senses.first().back.headline)
        assertEquals("cosy, sociable", mapped.senses.first().back.translations)
        assertEquals("sociable evening", mapped.senses.last().back.translations)
    }

    @Test
    fun recognitionCardOffersTheWordInASentenceAsItsHint() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_TRANSLATION, targetLang = Language.ENGLISH.code),
            synonyms = listOf("knus"),
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(2, mapped.hints.hints.size)
        assertEquals(listOf("knus"), assertIs<StudyHint.Synonyms>(mapped.hints.hints[1]).words)
        val hint = assertIs<StudyHint.Example>(mapped.hints.hints[0])
        assertEquals("Het was zo gezellig.", hint.cloze.text)
        assertEquals(listOf(11..18), hint.cloze.answerRanges)
        assertEquals(true, hint.cloze.filled)
        assertEquals("Het was zo gezellig.", hint.audioText)
        assertEquals(0, mapped.hints.revealedCount)
    }

    @Test
    fun recognitionCardShowsAnUntaggedExampleWhenNoTaggedOneExists() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_SOURCE_DEFINITION, targetLang = null),
            primaryExampleText = "Het was zo gezellig.",
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        val hint = assertIs<StudyHint.Example>(mapped.hints.hints.single())
        assertEquals("Het was zo gezellig.", hint.cloze.text)
        assertEquals(emptyList(), hint.cloze.answerRanges)
    }

    @Test
    fun definitionToWordHintsGoFromLetterToBlankedExampleToSynonyms() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.SOURCE_DEFINITION_TO_WORD, targetLang = null),
            synonyms = listOf("knus", "Gezellig", "knus"),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(3, mapped.hints.hints.size)
        assertEquals('g', assertIs<StudyHint.FirstLetter>(mapped.hints.hints[0]).hint.letter)
        val example = assertIs<StudyHint.Example>(mapped.hints.hints[1])
        assertEquals(listOf(11..18), example.cloze.answerRanges)
        assertEquals(false, example.cloze.filled)
        assertNull(example.audioText, "A blanked sentence must not be spoken")
        // The word itself is never offered as its own synonym.
        assertEquals(listOf("knus"), assertIs<StudyHint.Synonyms>(mapped.hints.hints[2]).words)
    }

    @Test
    fun productionCardNeverPrintsAnUntaggedExampleAsAHint() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.SOURCE_DEFINITION_TO_WORD, targetLang = null),
            primaryExampleText = "Het was zo gezellig.",
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertIs<StudyHint.FirstLetter>(mapped.hints.hints.single())
    }

    @Test
    fun translationToWordHintsAreTheLetterThenSynonyms() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            synonyms = listOf("knus"),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(2, mapped.hints.hints.size)
        assertIs<StudyHint.FirstLetter>(mapped.hints.hints[0])
        assertEquals(listOf("knus"), assertIs<StudyHint.Synonyms>(mapped.hints.hints[1]).words)
    }

    @Test
    fun listeningCardHintsMatchTheRecognitionCard() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.LISTENING_TRANSLATION, targetLang = Language.ENGLISH.code),
            synonyms = listOf("knus"),
        )

        val mapped = assertIs<StudyCardUiState.Listening>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(2, mapped.hints.hints.size)
        val example = assertIs<StudyHint.Example>(mapped.hints.hints[0])
        assertEquals("Het was zo gezellig.", example.cloze.text)
        assertEquals(true, example.cloze.filled)
        assertEquals("Het was zo gezellig.", example.audioText)
        assertEquals(listOf("knus"), assertIs<StudyHint.Synonyms>(mapped.hints.hints[1]).words)
    }

    @Test
    fun blankedExampleIsSkippedWhenItRepeatsTheWordOutsideItsTags() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.SOURCE_DEFINITION_TO_WORD, targetLang = null),
            primaryExampleText = "Gezellig? Ja, het was heel <w>gezellig</w>.",
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertIs<StudyHint.FirstLetter>(mapped.hints.hints.single())
    }

    @Test
    fun synonymsThatContainTheWordAreNotOfferedAsHints() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.TRANSLATION_TO_WORD, targetLang = Language.ENGLISH.code),
            synonyms = listOf("gezellig zijn", "Gezéllig", "knus"),
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(listOf("knus"), assertIs<StudyHint.Synonyms>(mapped.hints.hints.last()).words)
    }

    @Test
    fun recognitionCardSkipsAnUntaggedExampleThatDoesNotShowTheWord() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.WORD_TO_SOURCE_DEFINITION, targetLang = null),
            primaryExampleText = "Het was erg knus.",
        )

        val mapped = assertIs<StudyCardUiState.Recognition>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals(emptyList(), mapped.hints.hints)
    }

    @Test
    fun blankedExampleIsSkippedWhenItShowsAnInflectionOrAWordOfTheLemma() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.SOURCE_DEFINITION_TO_WORD, targetLang = null),
            primaryExampleText = "Een gezellige avond, heel <w>gezellig</w>.",
        )

        val mapped = assertIs<StudyCardUiState.Production>(sessionCard.toStudyCardUiState(emptySet()))

        assertIs<StudyHint.FirstLetter>(mapped.hints.hints.single())
    }

    @Test
    fun sourceClozeFirstLetterDescribesTheLemmaEvenWhenTheSentenceInflectsIt() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.CLOZE_SOURCE, targetLang = Language.ENGLISH.code),
            example = ExamplePair(
                exampleIndex = 0,
                text = "Het was nog gezelliger.",
                clozeRanges = listOf(12..21),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Cloze>(sessionCard.toStudyCardUiState(emptySet()))

        val hint = assertIs<StudyHint.FirstLetter>(mapped.hints.hints.single()).hint
        assertEquals('g', hint.letter)
        // "gezellig" (lemma, 8), the word on the back, not "gezelliger" (the blanked form, 10).
        assertEquals(8, hint.letterCount)
    }

    @Test
    fun hintsRevealOneAtATimeUntilNoneAreLeft() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.SOURCE_DEFINITION_TO_WORD, targetLang = null),
        )
        val card = assertNotNull(sessionCard.toStudyCardUiState(emptySet()))

        val once = assertNotNull(card.withNextHintRevealed())
        assertEquals(1, once.hints.revealed.size)
        assertIs<StudyHint.Example>(once.hints.next)
        val twice = assertNotNull(once.withNextHintRevealed())
        assertEquals(2, twice.hints.revealed.size)
        assertNull(twice.hints.next)
        assertNull(twice.withNextHintRevealed())
    }

    @Test
    fun mapsSourceClozeCard() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.CLOZE_SOURCE, targetLang = Language.ENGLISH.code),
            example = ExamplePair(
                exampleIndex = 0,
                text = "Het was zo gezellig.",
                clozeRanges = listOf(11..18),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Cloze>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("Het was zo gezellig.", mapped.prompt.text)
        assertEquals(listOf(11..18), mapped.prompt.answerRanges)
        // Fixture translation is untagged, so the first-letter hint is the only one.
        val hint = assertIs<StudyHint.FirstLetter>(mapped.hints.hints.single()).hint
        assertEquals('g', hint.letter)
        assertEquals(8, hint.letterCount)
        assertEquals(7, hint.dotCount)
        assertNotNull(mapped.back.cloze)
        assertEquals("gezellig", mapped.back.headline)
        assertEquals("een gevoel van warmte", mapped.back.definition)
        assertEquals("a feeling of warmth", mapped.back.definitionTranslation)
        val clozeTranslation = assertNotNull(mapped.back.clozeTranslation)
        assertEquals("It was so cosy.", clozeTranslation.text)
        assertEquals(true, clozeTranslation.filled)
    }

    @Test
    fun sourceClozeCardHighlightsTranslationHintWhenTranslationTagged() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.CLOZE_SOURCE, targetLang = Language.ENGLISH.code),
            example = ExamplePair(
                exampleIndex = 0,
                text = "Het was zo gezellig.",
                clozeRanges = listOf(11..18),
            ),
            primaryExampleTranslation = "It was so <w>cosy</w>.",
        )

        val mapped = assertIs<StudyCardUiState.Cloze>(sessionCard.toStudyCardUiState(emptySet()))

        // Tagged translation: the first hint highlights the answer word in it, the next is the letter.
        assertEquals(2, mapped.hints.hints.size)
        assertIs<StudyHint.FirstLetter>(mapped.hints.hints[1])
        val hint = assertIs<StudyHint.Translation>(mapped.hints.hints[0]).cloze
        assertEquals("It was so cosy.", hint.text)
        assertEquals(listOf(10..13), hint.answerRanges)
        assertEquals(true, hint.filled)
    }

    @Test
    fun translationClozeCardExposesFirstLetterHintFromLemma() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.CLOZE_TRANSLATION, targetLang = Language.ENGLISH.code),
            example = ExamplePair(
                exampleIndex = 0,
                text = "It was so cosy.",
                clozeRanges = listOf(10..13),
            ),
            // Inflected form in the source example differs from the lemma; the hint uses the lemma.
            primaryExampleText = "Het was zo <w>gezelliger</w>.",
        )

        val mapped = assertIs<StudyCardUiState.Cloze>(sessionCard.toStudyCardUiState(emptySet()))

        val hint = assertIs<StudyHint.FirstLetter>(mapped.hints.hints[0]).hint
        assertEquals('g', hint.letter)
        // "gezellig" (lemma, 8) rather than "gezelliger" (inflected form, 10).
        assertEquals(8, hint.letterCount)
        assertEquals(7, hint.dotCount)
        // The second step is the sentence the prompt translates, with the word blanked.
        val sentence = assertIs<StudyHint.Example>(mapped.hints.hints[1])
        assertEquals("Het was zo gezelliger.", sentence.cloze.text)
        assertEquals(listOf(11..20), sentence.cloze.answerRanges)
        assertEquals(false, sentence.cloze.filled)
        assertNull(sentence.audioText, "A blanked sentence must not be spoken")
        assertEquals(2, mapped.hints.hints.size)
    }

    @Test
    fun mapsSourceClozeCardWithMultipleTaggedRanges() {
        val sessionCard = sessionCard(
            variant = CardVariant(CardKind.CLOZE_SOURCE, targetLang = Language.ENGLISH.code),
            example = ExamplePair(
                exampleIndex = 0,
                text = "Vergeet niet om je paspoort mee te nemen.",
                clozeRanges = listOf(28..30, 35..39),
            ),
        )

        val mapped = assertIs<StudyCardUiState.Cloze>(sessionCard.toStudyCardUiState(emptySet()))

        assertEquals("Vergeet niet om je paspoort mee te nemen.", mapped.prompt.text)
        assertEquals(listOf(28..30, 35..39), mapped.prompt.answerRanges)
        // Untagged fixture translation: the first-letter hint comes first.
        val hint = assertIs<StudyHint.FirstLetter>(mapped.hints.hints.first()).hint
        assertEquals('g', hint.letter)
        assertEquals(8, hint.letterCount)
        assertEquals(7, hint.dotCount)
        assertNotNull(mapped.back.cloze)
        assertEquals(listOf(28..30, 35..39), mapped.back.cloze.answerRanges)
    }

    @Test
    fun frontSideReplacesEveryAnswerRangeWithBlank() {
        val state = StudyClozeTextUiState(
            text = "Vergeet niet om je paspoort mee te nemen.",
            answerRanges = listOf(28..30, 35..39),
        )

        val display = state.toDisplayText()

        assertEquals("Vergeet niet om je paspoort \u00A0\u00A0\u00A0\u00A0\u00A0\u00A0 te \u00A0\u00A0\u00A0\u00A0\u00A0\u00A0.", display.text)
        assertEquals(listOf(28..33, 38..43), display.answerRanges)
    }

    @Test
    fun backSideHighlightsEveryAnswerRange() {
        val state = StudyClozeTextUiState(
            text = "Vergeet niet om je paspoort mee te nemen.",
            answerRanges = listOf(28..30, 35..39),
            filled = true,
        )

        val display = state.toDisplayText()

        assertEquals("Vergeet niet om je paspoort mee te nemen.", display.text)
        assertEquals(listOf(28..30, 35..39), display.answerRanges)
    }

    @Test
    fun backSideStripsNestedTagsFromAnswerRange() {
        val state = StudyClozeTextUiState(
            text = "take <w>away</w> today.",
            answerRanges = listOf(0..15),
            filled = true,
        )

        val display = state.toDisplayText()

        assertEquals("take away today.", display.text)
        assertEquals(listOf(0..8), display.answerRanges)
    }

    @Test
    fun frontSideUsesPlainAnswerLengthForNestedTags() {
        val state = StudyClozeTextUiState(
            text = "take <w>away</w> today.",
            answerRanges = listOf(0..15),
        )

        val display = state.toDisplayText()

        assertEquals("\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0 today.", display.text)
        assertEquals(listOf(0..8), display.answerRanges)
    }

    private fun sessionCard(
        variant: CardVariant,
        example: ExamplePair? = null,
        studiedSenseIds: Set<String> = emptySet(),
        extraSenses: List<LanguageCardResponseSense> = emptyList(),
        synonyms: List<String> = emptyList(),
        primaryExampleText: String = "Het was zo <w>gezellig</w>.",
        primaryExampleTranslation: String = "It was so cosy.",
        translationTargets: List<Language> = listOf(Language.ENGLISH),
        extraTranslations: Map<Language, List<LanguageCardTranslation>> = emptyMap(),
        extraTargetLangDefinitions: Map<Language, String> = emptyMap(),
    ): SessionCard {
        return SessionCard(
            card = Card(
                id = Uuid.parse("00000000-0000-0000-0000-000000000201"),
                senseId = Uuid.parse(PrimarySenseId),
                lemmaId = Uuid.parse("00000000-0000-0000-0000-000000000301"),
                langCode = Language.DUTCH.code,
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
            wordResult = WordResult(
                card = languageCard(
                    extraSenses,
                    synonyms,
                    primaryExampleText,
                    primaryExampleTranslation,
                    extraTranslations,
                    extraTargetLangDefinitions,
                ),
            ),
            senseId = PrimarySenseId,
            example = example,
            studiedSenseIds = studiedSenseIds,
            translationTargets = translationTargets,
        )
    }

    private fun languageCard(
        extraSenses: List<LanguageCardResponseSense>,
        synonyms: List<String>,
        primaryExampleText: String,
        primaryExampleTranslation: String,
        extraTranslations: Map<Language, List<LanguageCardTranslation>>,
        extraTargetLangDefinitions: Map<Language, String>,
    ): LanguageCard =
        LanguageCard(
            lemma = "gezellig",
            zipfFrequency = 4.2f,
            entries = listOf(
                LanguageCardPosEntry(
                    pos = PartOfSpeech.ADJECTIVE,
                    formsViews = emptyList(),
                    senses = listOf(
                        LanguageCardResponseSense(
                            senseId = PrimarySenseId,
                            senseDefinition = "een gevoel van warmte",
                            learnerLevel = LearnerLevel.A2,
                            frequency = SenseFrequency.HIGH,
                            semanticGroupId = "warmth",
                            examples = listOf(
                                LanguageCardExample(
                                    text = primaryExampleText,
                                    targetLangTranslations = mapOf(Language.ENGLISH to primaryExampleTranslation),
                                ),
                            ),
                            targetLangDefinitions =
                                mapOf(Language.ENGLISH to "a feeling of warmth") + extraTargetLangDefinitions,
                            synonyms = synonyms,
                            translations = mapOf(
                                Language.ENGLISH to listOf(
                                    LanguageCardTranslation(targetLangWord = "cosy"),
                                    LanguageCardTranslation(targetLangWord = "sociable"),
                                ),
                            ) + extraTranslations,
                        ),
                    ) + extraSenses,
                ),
            ),
        )

    private fun buildSense(
        senseId: String,
        definition: String,
        translation: String,
        exampleText: String,
        exampleTranslation: String,
    ): LanguageCardResponseSense =
        LanguageCardResponseSense(
            senseId = senseId,
            senseDefinition = definition,
            learnerLevel = LearnerLevel.A2,
            frequency = SenseFrequency.HIGH,
            semanticGroupId = senseId,
            examples = listOf(
                LanguageCardExample(
                    text = exampleText,
                    targetLangTranslations = mapOf(Language.ENGLISH to exampleTranslation),
                ),
            ),
            targetLangDefinitions = mapOf(Language.ENGLISH to definition),
            translations = mapOf(
                Language.ENGLISH to listOf(LanguageCardTranslation(targetLangWord = translation)),
            ),
        )
}
