package com.slovy.slovymovyapp.ui.stats

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slovy.slovymovyapp.data.learning.stats.StatsPipelineStage
import com.slovy.slovymovyapp.data.remote.LearnerLevel
import com.slovy.slovymovyapp.ui.theme.AppSpacing
import com.slovy.slovymovyapp.ui.theme.serifFontFamily
import com.slovy.slovymovyapp.ui.theme.uiItalic
import com.slovy.slovymovyapp.ui.word.MetaBadge
import com.slovy.slovymovyapp.ui.word.colorsForLevel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import slovymovyapp.composeapp.generated.resources.*

@Composable
internal fun VocabularyCard(state: StatsUiState) {
    StatsCard(
        shape = RoundedCornerShape(16.dp),
        padding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.mdPlus),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.mdPlus)) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.mdPlus)) {
                LibraryMetric(
                    value = state.wordsTotal,
                    label = pluralStringResource(Res.plurals.stats_words_label, state.wordsTotal),
                    isLoading = state.isLoading,
                    modifier = Modifier.weight(1f),
                )
                LibraryMetric(
                    value = state.sensesTotal,
                    label = pluralStringResource(Res.plurals.stats_senses_label, state.sensesTotal),
                    isLoading = state.isLoading,
                    modifier = Modifier.weight(1f),
                )
            }
            CardDivider()
            LevelBreakdown(levelCounts = state.levelCounts, isLoading = state.isLoading)
            CardDivider()
            PipelineBars(pipeline = state.pipeline, isLoading = state.isLoading)
            PipelineCaption()
        }
    }
}

@Composable
private fun CardDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/** Saved meanings per learner level, read as a path: A1 above A2, B1 above B2, C1 above C2. */
@Composable
private fun LevelBreakdown(levelCounts: Map<LearnerLevel, Int>?, isLoading: Boolean) {
    val countLanguage = LocalLocale.current.language
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
        LearnerLevel.entries.chunked(2).forEach { band ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.smPlus),
            ) {
                band.forEach { level ->
                    val [container, content] = colorsForLevel(level)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.smPlus),
                    ) {
                        // A shared minimum width keeps the counts in one column whatever the badge text.
                        Box(modifier = Modifier.widthIn(min = 30.dp), contentAlignment = Alignment.Center) {
                            MetaBadge(text = level.name, containerColor = container, contentColor = content)
                        }
                        CountText(
                            // No counts at all means the levels are unknown, which a row of zeros would misstate.
                            text = if (levelCounts == null && !isLoading) {
                                UNKNOWN_COUNT
                            } else {
                                formatCount(levelCounts?.get(level) ?: 0, isLoading, countLanguage)
                            },
                            style = statsCountTextStyle(),
                            color = if (levelCounts == null) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                loadingAwareContentColor(isLoading)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryMetric(
    value: Int,
    label: String,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)) {
        CountText(
            text = formatCount(value, isLoading),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = MaterialTheme.serifFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 30.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.5).sp,
            ),
            color = loadingAwareContentColor(isLoading),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = MaterialTheme.serifFontFamily,
                fontStyle = MaterialTheme.uiItalic,
                fontSize = 13.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PipelineBars(pipeline: List<StatsPipelineStage>, isLoading: Boolean) {
    val maxCount = pipeline.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val countLanguage = LocalLocale.current.language
    val countColumnWidth = if (pipeline.any { formatCountForLanguage(it.count, countLanguage).length > 3 }) {
        52.dp
    } else {
        36.dp
    }
    val rows = pipeline.map { stage -> stage to stageLabel(stage.id).uppercase() }
    val labelLayout = rememberPipelineLabelLayout(rows.map { [_, label] -> label })
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        rows.forEach { [stage, label] ->
            val pct = if (isLoading) {
                loadingPipelineWidth(stage.id)
            } else {
                stage.count.toFloat() / maxCount.toFloat()
            }
            val animatedPct by animateFloatAsState(
                targetValue = pct,
                animationSpec = tween(durationMillis = STATS_REVEAL_ANIMATION_MS),
                label = "statsPipelineWidth",
            )
            val targetColor = if (isLoading) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                stageColor(stage.id)
            }
            val animatedColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(durationMillis = STATS_REVEAL_ANIMATION_MS),
                label = "statsPipelineColor",
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.smPlus),
            ) {
                PipelineStageLabel(label = label, layout = labelLayout)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedPct)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(animatedColor),
                    )
                }
                CountText(
                    text = formatCount(stage.count, isLoading, countLanguage),
                    style = statsCountTextStyle(),
                    color = loadingAwareContentColor(isLoading),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(countColumnWidth),
                )
            }
        }
    }
}

/** The small serif number beside a stage bar or a level badge. */
@Composable
internal fun statsCountTextStyle(): TextStyle =
    MaterialTheme.typography.bodyMedium.copy(
        fontFamily = MaterialTheme.serifFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 15.sp,
        letterSpacing = (-0.1).sp,
    )

@Composable
internal fun PipelineStageLabel(label: String, layout: PipelineLabelLayout) {
    Text(
        text = label,
        style = layout.style,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.width(layout.width),
    )
}

internal data class PipelineLabelLayout(
    val style: TextStyle,
    val width: Dp,
)

@Composable
internal fun rememberPipelineLabelLayout(labels: List<String>): PipelineLabelLayout {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val baseLabelStyle = pipelineLabelTextStyle(11.sp)
    val compactLabelStyle = pipelineLabelTextStyle(10.sp)
    val minLabelWidth = 72.dp
    val maxLabelWidth = 104.dp
    val labelPadding = 2.dp
    return remember(
        labels,
        baseLabelStyle,
        compactLabelStyle,
        density.density,
        density.fontScale,
        textMeasurer,
    ) {
        val baseRequiredWidth = measuredLabelWidth(
            labels = labels,
            style = baseLabelStyle,
            textMeasurer = textMeasurer,
            density = density,
        ) + labelPadding
        val labelStyle = if (baseRequiredWidth > maxLabelWidth) compactLabelStyle else baseLabelStyle
        val measuredWidth = if (labelStyle == baseLabelStyle) {
            baseRequiredWidth
        } else {
            measuredLabelWidth(
                labels = labels,
                style = labelStyle,
                textMeasurer = textMeasurer,
                density = density,
            ) + labelPadding
        }
        PipelineLabelLayout(
            style = labelStyle,
            width = measuredWidth.coerceIn(minLabelWidth, maxLabelWidth),
        )
    }
}

@Composable
private fun pipelineLabelTextStyle(fontSize: TextUnit): TextStyle =
    MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = 13.sp,
        letterSpacing = 0.4.sp,
    )

internal fun measuredLabelWidth(
    labels: List<String>,
    style: TextStyle,
    textMeasurer: TextMeasurer,
    density: Density,
): Dp {
    val maxWidthPx = labels.maxOfOrNull { label ->
        textMeasurer.measure(
            text = label,
            style = style,
            maxLines = 1,
            softWrap = false,
        ).size.width
    } ?: 0
    return with(density) { maxWidthPx.toDp() }
}

@Composable
private fun PipelineCaption() {
    val learned = stringResource(Res.string.stats_stage_learned)
    val captionText = stringResource(Res.string.stats_caption_learned, learned)
    val learnedStart = captionText.indexOf(learned)
    val caption = buildAnnotatedString {
        if (learnedStart == -1) {
            append(captionText)
            return@buildAnnotatedString
        }
        append(captionText.substring(0, learnedStart))
        withStyle(
            SpanStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontStyle = FontStyle.Normal,
                fontWeight = FontWeight.Medium,
            )
        ) {
            append(learned)
        }
        append(captionText.substring(learnedStart + learned.length))
    }
    Text(
        text = caption,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = MaterialTheme.serifFontFamily,
            fontStyle = MaterialTheme.uiItalic,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = AppSpacing.xxs),
    )
}

@Composable
internal fun CountText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    Crossfade(
        targetState = CountTextTarget(text, color),
        animationSpec = tween(durationMillis = STATS_REVEAL_ANIMATION_MS),
        modifier = modifier,
        label = "statsCountText",
    ) { target ->
        Text(
            text = target.text,
            style = style,
            color = target.color,
            maxLines = 1,
            softWrap = false,
            textAlign = textAlign,
            modifier = if (textAlign == null) Modifier else Modifier.fillMaxWidth(),
        )
    }
}

private data class CountTextTarget(
    val text: String,
    val color: Color,
)

@Composable
internal fun StatsCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    padding: PaddingValues,
    content: @Composable () -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}

private const val UNKNOWN_COUNT = "–"
