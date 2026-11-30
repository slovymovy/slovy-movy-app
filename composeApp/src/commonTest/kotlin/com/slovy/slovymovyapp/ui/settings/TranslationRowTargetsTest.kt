package com.slovy.slovymovyapp.ui.settings

import com.slovy.slovymovyapp.data.Language
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The translation rows of a learning-language card in Settings come from the configured targets,
 * the downloaded translation DBs and the running downloads; a target in several of them is one row.
 */
class TranslationRowTargetsTest {

    @Test
    fun aConfiguredTargetThatIsAlsoDownloadedIsListedOnce() {
        val targets = LearningLanguageUiState.translationRowTargets(
            language = Language.ENGLISH,
            configured = setOf(Language.RUSSIAN),
            downloaded = setOf(Language.RUSSIAN),
            downloading = setOf(Language.RUSSIAN),
        )

        assertEquals(
            listOf(Language.RUSSIAN),
            targets,
            "Russian is configured, downloaded and downloading, yet gets a single row"
        )
    }

    @Test
    fun rowsAreTheUnionInLanguageOrderWithoutTheLearningLanguage() {
        val targets = LearningLanguageUiState.translationRowTargets(
            language = Language.DUTCH,
            configured = setOf(Language.RUSSIAN, Language.DUTCH),
            downloaded = setOf(Language.ENGLISH, Language.RUSSIAN),
            downloading = setOf(Language.POLISH),
        )

        assertEquals(
            listOf(Language.RUSSIAN, Language.DUTCH, Language.ENGLISH, Language.POLISH)
                .filter { it != Language.DUTCH }
                .sortedBy { it.ordinal },
            targets,
            "every source contributes its targets once, sorted by ordinal, and Dutch never translates Dutch"
        )
    }
}
