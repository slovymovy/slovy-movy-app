package com.slovy.slovymovyapp.ui.study

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import com.slovy.slovymovyapp.i18n.UiText
import com.slovy.slovymovyapp.ui.ThemedPreview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The spelling field edits its own text state and mirrors it into the card model, while a hint
 * rewrites the model and has to reach the field. Both directions must hold when they interleave:
 * letters typed after a hint continue from the hinted text, not from what the field held before.
 *
 * Desktop only: it needs an off-screen scene that takes key events, which the Android host tests
 * do not have. Letters are typed through the field's own insert-text accessibility action, the
 * public way to feed it input without a window.
 */
class TypedFieldSyncTest {

    @Test
    fun typingAndHintsStayInStep() {
        var card by mutableStateOf(card())
        val scene = ImageComposeScene(
            width = WIDTH_DP * DENSITY.toInt(),
            height = HEIGHT_DP * DENSITY.toInt(),
            density = Density(DENSITY, 1f),
        ) {
            ThemedPreview(darkTheme = false) {
                StudySessionScreenContent(
                    state = StudySessionUiState.Active(
                        progress = StudySessionProgressUiState(current = 1, total = 3),
                        card = card,
                        side = StudyCardSide.FRONT,
                        ratingOptions = emptyList(),
                    ),
                    onCancel = {},
                    onEnd = {},
                    onTypedInputChange = { card = card.withInput(it) },
                    onRevealTypedHint = { card.withNextLetterHint()?.let { hinted -> card = hinted } },
                )
            }
        }
        var frame = 0
        fun settle() = repeat(SETTLE_FRAMES) { scene.render(frame++ * FRAME_NANOS).close() }
        fun type(text: String) {
            val field = scene.semanticsOwners
                .flatMap { it.unmergedRootSemanticsNode.withDescendants() }
                .single { SemanticsActions.InsertTextAtCursor in it.config }
            val insert = field.config[SemanticsActions.InsertTextAtCursor].action
            text.forEach { char -> assertTrue(insert!!(AnnotatedString(char.toString())), "The field must take '$char'") }
            settle()
        }
        try {
            settle()
            type("ge")
            assertEquals("ge", card.input.value.text, "Typed letters must reach the model")

            card = card.withNextLetterHint()!!
            settle()
            assertEquals("gez", card.input.value.text, "The hint reveals the next letter in the model")

            type("el")
            assertEquals("gezel", card.input.value.text, "Typing must continue after the hinted letter")
            assertEquals(setOf(2), card.input.hintedPositions, "The hinted letter stays a hint while typing on")

            // A wrong tail is cut by the hint; the field must drop it too, or the next letter lands after it.
            type("xx")
            card = card.withNextLetterHint()!!
            settle()
            type("i")
            assertEquals("gezelli", card.input.value.text, "The field must follow a hint that cut a wrong tail")
        } finally {
            scene.close()
        }
    }

    private fun card() = StudyCardUiState.Typed(
        id = "typed",
        chipLabel = UiText.Plain("Type"),
        promptText = "cosy",
        partOfSpeech = UiText.Plain("adjective"),
        lemma = "gezellig",
        languageCode = "nl",
        back = StudyCardBackUiState(
            headline = "gezellig",
            isLemmaHeadline = true,
            translations = "cosy",
            definition = "Pleasant and warm.",
        ),
    )

    private fun SemanticsNode.withDescendants(): List<SemanticsNode> =
        listOf(this) + children.flatMap { it.withDescendants() }

    private companion object {
        const val WIDTH_DP = 390
        const val HEIGHT_DP = 844
        const val DENSITY = 2f
        const val FRAME_NANOS = 16_000_000L
        const val SETTLE_FRAMES = 20
    }
}
