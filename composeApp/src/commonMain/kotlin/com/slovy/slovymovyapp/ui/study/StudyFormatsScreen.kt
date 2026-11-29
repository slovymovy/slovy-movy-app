package com.slovy.slovymovyapp.ui.study

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slovy.slovymovyapp.data.learning.StudyFormat
import com.slovy.slovymovyapp.i18n.UiText
import com.slovy.slovymovyapp.i18n.resolve
import com.slovy.slovymovyapp.ui.ThemePreviewProvider
import com.slovy.slovymovyapp.ui.ThemedPreview
import com.slovy.slovymovyapp.ui.icons.SlovyIcons
import com.slovy.slovymovyapp.ui.icons.StudyFormatFillTheGap
import com.slovy.slovymovyapp.ui.icons.StudyFormatListen
import com.slovy.slovymovyapp.ui.icons.StudyFormatSpelling
import com.slovy.slovymovyapp.ui.icons.StudyFormatTranslationToWord
import com.slovy.slovymovyapp.ui.icons.StudyFormatWordToTranslation
import com.slovy.slovymovyapp.ui.icons.ThinkingOtter
import com.slovy.slovymovyapp.ui.theme.AppSpacing
import com.slovy.slovymovyapp.ui.theme.LocalIsDarkTheme
import com.slovy.slovymovyapp.ui.theme.serifFontFamily
import com.slovy.slovymovyapp.ui.theme.uiItalic
import org.jetbrains.compose.resources.stringResource
import slovymovyapp.composeapp.generated.resources.Res
import slovymovyapp.composeapp.generated.resources.study_explainer_done
import slovymovyapp.composeapp.generated.resources.study_explainer_title

/** The formats page opened from Settings for one learning language. */
@Composable
fun StudyFormatsScreen(
    viewModel: StudyFormatsViewModel,
    onBack: () -> Unit,
) {
    LaunchedEffect(viewModel.closed) {
        if (viewModel.closed) onBack()
    }
    val state = viewModel.state ?: return
    StudyFormatsContent(
        state = state,
        scrollState = viewModel.scrollState,
        onToggle = viewModel::toggle,
        onDismiss = onBack,
        modifier = Modifier.fillMaxSize(),
    )
}

// The page's own measures, from the "How you'll practice v2" design handoff.
private val PageSidePadding = 20.dp
private val NodeColumnWidth = 28.dp
private val StepNodeSize = 26.dp
private val StepGlyphSize = 14.dp
private val StepMinHeight = 54.dp
private val RailWidth = 2.dp
private val ConnectorHeight = 8.dp
private val CardNodeSize = 30.dp
private val CardBorderWidth = 2.dp
private val CardStartPadding = 10.dp
private val CardShape = RoundedCornerShape(20.dp)

// How far the card reaches past the text column on each side, so that its node, inside the
// border and the start padding, sits centred on the rail of the steps above it.
private val CardOverhang = CardBorderWidth + CardStartPadding + CardNodeSize / 2 - NodeColumnWidth / 2
private const val FADE_MILLIS = 150

/**
 * The "How you'll practice" page. In a session it covers the whole screen and leaves through its
 * one button, so the card underneath stays exactly as the learner left it.
 *
 * The formats are one ordered path: a node per step joined by a rail. The first five steps only
 * explain and never change. The last one, the source-only format, is the page's single setting
 * and is drawn as a card that is itself the switch: tinted and lifted when on, a plain outline
 * when off, with the rail into it turning dotted. Text changes colour instead of fading, so it
 * keeps its contrast in both states.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StudyFormatsContent(
    state: StudyFormatsUiState,
    scrollState: ScrollState,
    onToggle: (StudyFormat) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The page covers the session, so the system back gesture must close the page, not the
    // session behind it.
    BackHandler(onBack = onDismiss)
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PageSidePadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(AppSpacing.smPlus))
                    // Larger than the handoff's 56dp: at that size the otter read as an icon
                    // rather than an illustration.
                    Image(
                        imageVector = SlovyIcons.ThinkingOtter,
                        contentDescription = null,
                        modifier = Modifier.size(96.dp),
                    )
                    Spacer(Modifier.height(AppSpacing.xs))
                    Text(
                        text = stringResource(Res.string.study_explainer_title),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MaterialTheme.serifFontFamily,
                            fontSize = 24.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(AppSpacing.xsPlus))
                    Text(
                        text = state.intro.resolve(),
                        // The handoff's reading font is the serif, as under the onboarding headers.
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MaterialTheme.serifFontFamily,
                            fontStyle = MaterialTheme.uiItalic,
                            fontSize = 13.5.sp,
                            lineHeight = 19.5.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = AppSpacing.sm),
                    )
                    Spacer(Modifier.height(AppSpacing.smPlus))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PageSidePadding)
                        .semantics { collectionInfo = CollectionInfo(rowCount = state.steps.size, columnCount = 1) },
                ) {
                    state.steps.forEachIndexed { index, step ->
                        StudyFormatStepItem(
                            step = step,
                            index = index,
                            railAbove = if (index == 0) RailStyle.NONE else RailStyle.SOLID,
                            // The rail out of the last step leads to the card and follows its switch.
                            railBelow = if (index == state.steps.lastIndex) {
                                RailStyle.into(state.sourceOnly)
                            } else {
                                RailStyle.SOLID
                            },
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(start = PageSidePadding)
                        .width(NodeColumnWidth)
                        .height(ConnectorHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Rail(
                        style = RailStyle.into(state.sourceOnly),
                        color = railColor(),
                        modifier = Modifier.fillMaxHeight(),
                    )
                }
                SourceOnlyCard(
                    option = state.sourceOnly,
                    languageCode = state.languageCode,
                    onToggle = onToggle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PageSidePadding - CardOverhang),
                )
                // Room for the card's shadow above the button's edge.
                Spacer(Modifier.height(AppSpacing.lg))
            }
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = PageSidePadding, end = PageSidePadding, top = AppSpacing.sm, bottom = AppSpacing.lg)
                    .height(52.dp),
            ) {
                Text(
                    text = stringResource(Res.string.study_explainer_done),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** A read-only step of the path: plain text for a screen reader, with a decorative node and rail. */
@Composable
private fun StudyFormatStepItem(
    step: StudyFormatStepUiState,
    index: Int,
    railAbove: RailStyle,
    railBelow: RailStyle,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    // The row takes the height of its text and the node column stretches to match it, so the
    // rail spans the whole row however far the text wraps.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { collectionItemInfo = CollectionItemInfo(index, 1, 0, 1) }
            .heightIn(min = StepMinHeight),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart)
                .padding(start = NodeColumnWidth + AppSpacing.smPlus, top = AppSpacing.sm, bottom = AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            Text(
                text = step.title.resolve(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                ),
                color = onSurface,
            )
            Text(
                text = step.description.resolve(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.CenterStart) {
            Column(
                modifier = Modifier
                    .width(NodeColumnWidth)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Rail(style = railAbove, color = railColor(), modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(StepNodeSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.5.dp, onSurface.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = step.step.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(StepGlyphSize),
                    )
                }
                Rail(style = railBelow, color = railColor(), modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * The last step and the page's only setting. The whole card is the switch: one target for a
 * finger and one node for a screen reader, read as the format's name with its tag and its on/off
 * state; the switch inside only draws the state. No ripple: the card changing is the feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceOnlyCard(
    option: StudyFormatSwitchUiState,
    languageCode: String,
    onToggle: (StudyFormat) -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val on = option.enabled
    // Short cross-fades; a platform that collapses animations shows the end state at once,
    // which is what reduced motion asks for.
    val fade = tween<Color>(FADE_MILLIS)
    val onFill = scheme.primaryContainer.copy(alpha = 0.75f).compositeOver(scheme.surface)
    // Fades to the same colour with no alpha: fading to plain transparent passes through grey.
    val fill by animateColorAsState(if (on) onFill else onFill.copy(alpha = 0f), fade)
    val border by animateColorAsState(
        if (on) scheme.primary.copy(alpha = 0.45f) else scheme.onSurface.copy(alpha = 0.14f),
        fade,
    )
    val nodeFill by animateColorAsState(if (on) scheme.surface else scheme.surface.copy(alpha = 0f), fade)
    val nodeBorder by animateColorAsState(
        if (on) scheme.primary.copy(alpha = 0.55f) else scheme.onSurface.copy(alpha = 0.18f),
        fade,
    )
    val glyphColor by animateColorAsState(
        if (on) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.55f),
        fade,
    )
    val nameColor by animateColorAsState(if (on) scheme.onSurface else scheme.onSurfaceVariant, fade)
    // The lift is for the light theme only: on a dark surface a primary shadow reads as a glow.
    val elevation by animateDpAsState(
        if (on && !LocalIsDarkTheme.current) 8.dp else 0.dp,
        tween(FADE_MILLIS),
    )
    val name = option.title.resolve()
    val label = option.label.resolve()
    Row(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = CardShape,
                clip = false,
                ambientColor = scheme.primary,
                spotColor = scheme.primary,
            )
            .clip(CardShape)
            .background(fill)
            .border(CardBorderWidth, border, CardShape)
            .toggleable(
                value = on,
                interactionSource = null,
                indication = null,
                role = Role.Switch,
                onValueChange = { onToggle(option.format) },
            )
            .semantics { contentDescription = "$name, $label" }
            .padding(
                start = CardBorderWidth + CardStartPadding,
                top = CardBorderWidth + AppSpacing.lg,
                end = CardBorderWidth + AppSpacing.mdPlus,
                bottom = CardBorderWidth + AppSpacing.lg,
            ),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(CardNodeSize)
                .clip(CircleShape)
                .background(nodeFill)
                .border(2.dp, nodeBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = languageCode.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 10.sp,
                    letterSpacing = 0.4.sp,
                ),
                fontWeight = FontWeight.Bold,
                color = glyphColor,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // Name and tag flow: the tag sits after the name and drops under it when the name
            // is long or the font scale is high.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MaterialTheme.serifFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.5.sp,
                        lineHeight = 23.sp,
                    ),
                    color = nameColor,
                )
                DifficultyTag(label)
            }
            Text(
                text = option.description.resolve(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                color = scheme.onSurfaceVariant,
            )
        }
        // The card carries the semantics and the gesture; the switch only draws the state.
        Switch(checked = on, onCheckedChange = null)
    }
}

/**
 * The tag takes the card's own hue, primary mixed into the surface, with the surface's text on
 * it, so it stays above 4.5:1 in both themes and looks the same whether the card is on or off.
 */
@Composable
private fun DifficultyTag(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f).compositeOver(MaterialTheme.colorScheme.surface))
            .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.xxs),
    )
}

private enum class RailStyle {
    NONE,
    SOLID,
    DOTTED;

    companion object {
        /** The rail leading into the card: solid while its format is on, dotted while it is off. */
        fun into(option: StudyFormatSwitchUiState): RailStyle = if (option.enabled) SOLID else DOTTED
    }
}

@Composable
private fun railColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)

/** A stretch of the path's rail. Decorative. */
@Composable
private fun Rail(style: RailStyle, color: Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .width(RailWidth)
            .drawBehind {
                if (style == RailStyle.NONE) return@drawBehind
                val solid = style == RailStyle.SOLID
                val dotted = PathEffect.dashPathEffect(floatArrayOf(size.width, size.width * 2))
                drawLine(
                    color = color,
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, size.height),
                    strokeWidth = size.width,
                    // Flat ends let the solid stretches of neighbouring rows meet seamlessly;
                    // the dots are round.
                    cap = if (solid) StrokeCap.Butt else StrokeCap.Round,
                    pathEffect = if (solid) null else dotted,
                )
            },
    )
}

// Strokes of one weight, so the glyphs sit as a set.
private fun StudyFormatStep.icon(): ImageVector = when (this) {
    StudyFormatStep.WORD_TO_TRANSLATION -> SlovyIcons.StudyFormatWordToTranslation
    StudyFormatStep.TRANSLATION_TO_WORD -> SlovyIcons.StudyFormatTranslationToWord
    StudyFormatStep.FILL_THE_GAP -> SlovyIcons.StudyFormatFillTheGap
    StudyFormatStep.SPELLING -> SlovyIcons.StudyFormatSpelling
    StudyFormatStep.LISTEN -> SlovyIcons.StudyFormatListen
}

private fun previewFormats(sourceOnlyEnabled: Boolean): StudyFormatsUiState =
    StudyFormatsUiState(
        intro = UiText.Plain("Formats get harder as each word sticks. Skip the last step if you like."),
        languageCode = "nl",
        steps = listOf(
            StudyFormatStepUiState(
                step = StudyFormatStep.WORD_TO_TRANSLATION,
                title = UiText.Plain("Word → translation"),
                description = UiText.Plain("See the word, recall the translation."),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.TRANSLATION_TO_WORD,
                title = UiText.Plain("Translation → word"),
                description = UiText.Plain("See the translation, recall the word."),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.FILL_THE_GAP,
                title = UiText.Plain("Fill the gap"),
                description = UiText.Plain("Complete the sentence."),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.SPELLING,
                title = UiText.Plain("Spelling"),
                description = UiText.Plain("Type the word from its translation."),
            ),
            StudyFormatStepUiState(
                step = StudyFormatStep.LISTEN,
                title = UiText.Plain("Listen"),
                description = UiText.Plain("Hear it, no text shown."),
            ),
        ),
        sourceOnly = StudyFormatSwitchUiState(
            format = StudyFormat.SOURCE_ONLY,
            title = UiText.Plain("Nederlands only"),
            description = UiText.Plain("Explained with no translation."),
            label = UiText.Plain("Hardest"),
            enabled = sourceOnlyEnabled,
        ),
    )

@Preview
@Composable
private fun StudyFormatsPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudyFormatsContent(
            state = previewFormats(sourceOnlyEnabled = true),
            scrollState = ScrollState(0),
            onToggle = {},
            onDismiss = {},
        )
    }
}

@Preview
@Composable
private fun StudyFormatsSourceOnlyOffPreview(
    @PreviewParameter(ThemePreviewProvider::class) isDark: Boolean,
) {
    ThemedPreview(darkTheme = isDark) {
        StudyFormatsContent(
            state = previewFormats(sourceOnlyEnabled = false),
            scrollState = ScrollState(0),
            onToggle = {},
            onDismiss = {},
        )
    }
}
