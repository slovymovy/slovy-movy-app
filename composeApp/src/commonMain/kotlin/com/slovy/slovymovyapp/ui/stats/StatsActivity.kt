package com.slovy.slovymovyapp.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slovy.slovymovyapp.data.learning.stats.StatsService
import com.slovy.slovymovyapp.data.remote.LearnerLevel
import com.slovy.slovymovyapp.i18n.DayMonthFormatter
import com.slovy.slovymovyapp.i18n.ShortDuration
import com.slovy.slovymovyapp.ui.theme.AppSpacing
import com.slovy.slovymovyapp.ui.theme.serifFontFamily
import com.slovy.slovymovyapp.ui.theme.uiItalic
import com.slovy.slovymovyapp.ui.word.FavoriteAccentColor
import com.slovy.slovymovyapp.ui.word.colorsForLevel
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import slovymovyapp.composeapp.generated.resources.*
import kotlin.math.abs

/** One week of activity, each measure compared with the week before; ‹ › browse the weeks. */
@Composable
internal fun ActivityCard(
    state: StatsUiState,
    onStepWeek: (Int) -> Unit,
) {
    val week = state.weekActivity
    val previous = state.previousWeekActivity
    val countLanguage = LocalLocale.current.language
    val unitStyle = SpanStyle(
        fontFamily = MaterialTheme.serifFontFamily,
        fontStyle = MaterialTheme.uiItalic,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        letterSpacing = 0.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val measures = listOf(
        ActivityMeasure(
            icon = Icons.Outlined.FavoriteBorder,
            tint = FavoriteAccentColor,
            value = activityCountValue(week.meaningsSaved, state.isLoading, countLanguage),
            isZero = week.meaningsSaved == 0,
            phrase = pluralStringResource(Res.plurals.stats_meanings_saved, week.meaningsSaved),
            change = week.meaningsSaved - previous.meaningsSaved,
            changeAmount = formatCountForLanguage(abs(week.meaningsSaved - previous.meaningsSaved), countLanguage),
        ),
        ActivityMeasure(
            icon = Icons.Outlined.Style,
            tint = MaterialTheme.colorScheme.primary,
            value = activityCountValue(week.reviews, state.isLoading, countLanguage),
            isZero = week.reviews == 0,
            phrase = pluralStringResource(Res.plurals.stats_cards_reviewed, week.reviews),
            change = week.reviews - previous.reviews,
            changeAmount = formatCountForLanguage(abs(week.reviews - previous.reviews), countLanguage),
        ),
        ActivityMeasure(
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            tint = MaterialTheme.colorScheme.tertiary,
            value = activityCountValue(week.meaningsReviewed, state.isLoading, countLanguage),
            isZero = week.meaningsReviewed == 0,
            phrase = pluralStringResource(Res.plurals.stats_meanings_reviewed, week.meaningsReviewed),
            change = week.meaningsReviewed - previous.meaningsReviewed,
            changeAmount = formatCountForLanguage(
                abs(week.meaningsReviewed - previous.meaningsReviewed),
                countLanguage,
            ),
        ),
        ActivityMeasure(
            icon = Icons.Outlined.Schedule,
            tint = StudyTimeAccentColor,
            value = activityDurationValue(week.minutes, state.isLoading, unitStyle),
            isZero = week.minutes == 0,
            phrase = stringResource(Res.string.stats_time_studied),
            change = week.minutes - previous.minutes,
            changeAmount = durationPlainText(abs(week.minutes - previous.minutes)),
        ),
    )
    StatsCard(
        shape = RoundedCornerShape(16.dp),
        padding = PaddingValues(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
    ) {
        Column {
            WeekSwitcher(state = state, onStepWeek = onStepWeek)
            measures.forEachIndexed { index, measure ->
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                    )
                }
                ActivityMeasureRow(measure = measure, isLoading = state.isLoading)
            }
        }
    }
}

private class ActivityMeasure(
    val icon: ImageVector,
    val tint: Color,
    val value: AnnotatedString,
    val isZero: Boolean,
    val phrase: String,
    /** This week minus the week before. */
    val change: Int,
    /** The size of [change], formatted for display. */
    val changeAmount: String,
)

@Composable
private fun WeekSwitcher(
    state: StatsUiState,
    onStepWeek: (Int) -> Unit,
) {
    val languageTag = LocalLocale.current.toLanguageTag()
    val weekEnd = state.weekStart.plus(StatsService.DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
    val range = stringResource(
        Res.string.stats_week_range,
        DayMonthFormatter.format(state.weekStart, languageTag),
        DayMonthFormatter.format(weekEnd, languageTag),
    )
    val title = when (val weeksAgo = state.weeksAgo) {
        0 -> stringResource(Res.string.stats_week_this)
        1 -> stringResource(Res.string.stats_week_last)
        else -> pluralStringResource(Res.plurals.stats_weeks_ago, weeksAgo, weeksAgo)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeekStepButton(
            glyph = "‹",
            description = stringResource(Res.string.stats_previous_week),
            enabled = state.canStepWeekBack,
            onClick = { onStepWeek(-1) },
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = range,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                    fontStyle = MaterialTheme.uiItalic,
                    fontSize = 12.5.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        WeekStepButton(
            glyph = "›",
            description = stringResource(Res.string.stats_next_week),
            enabled = state.canStepWeekForward,
            onClick = { onStepWeek(1) },
        )
    }
}

@Composable
private fun WeekStepButton(
    glyph: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(40.dp)
            .semantics { contentDescription = description },
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.3f),
            // Only the glyph is hidden: the button keeps its click action, role and disabled state.
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityMeasureRow(measure: ActivityMeasure, isLoading: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(measure.tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = measure.icon,
                contentDescription = null,
                tint = measure.tint,
                modifier = Modifier.size(20.dp),
            )
        }
        // The phrase drops under the number when a long translation or a large font leaves no room beside it.
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Text(
                text = measure.value,
                style = activityValueTextStyle(),
                color = when {
                    isLoading -> loadingAwareContentColor(isLoading = true)
                    measure.isZero -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = measure.phrase,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = MaterialTheme.serifFontFamily,
                    fontStyle = MaterialTheme.uiItalic,
                    fontSize = 13.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        // A week equal to the one before shows no comparison at all.
        if (!isLoading && measure.change != 0) {
            WeekChange(change = measure.change, amount = measure.changeAmount)
        }
    }
}

/** The difference against the week before. A drop is muted rather than red: a quiet week is not a failure. */
@Composable
private fun WeekChange(change: Int, amount: String) {
    val text = if (change > 0) {
        stringResource(Res.string.stats_week_change_up_short, amount)
    } else {
        stringResource(Res.string.stats_week_change_down_short, amount)
    }
    val description = if (change > 0) {
        stringResource(Res.string.stats_week_change_up, amount)
    } else {
        stringResource(Res.string.stats_week_change_down, amount)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        ),
        color = if (change > 0) colorsForLevel(LearnerLevel.A1).second else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
        // The arrow is read out as "upwards arrow"; say what it means instead.
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    )
}

@Composable
private fun activityValueTextStyle(): TextStyle =
    MaterialTheme.typography.headlineMedium.copy(
        fontFamily = MaterialTheme.serifFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
    )

private fun activityCountValue(value: Int, isLoading: Boolean, language: String): AnnotatedString =
    AnnotatedString(
        when {
            isLoading -> LOADING_VALUE
            value == 0 -> EMPTY_VALUE
            else -> formatCountForLanguage(value, language)
        }
    )

/** "1 h 10 min" with the units set small; a week with no study time keeps its unit: "– min". */
@Composable
private fun activityDurationValue(minutes: Int, isLoading: Boolean, unitStyle: SpanStyle): AnnotatedString {
    if (isLoading) return AnnotatedString(LOADING_VALUE)
    val parts = ShortDuration.parts(minutes).map { part -> part.value to stringResource(part.unit) }
    return buildAnnotatedString {
        parts.forEachIndexed { index, [value, unit] ->
            if (index > 0) append(" ")
            append(if (minutes == 0) EMPTY_VALUE else value.toString())
            append(" ")
            withStyle(unitStyle) { append(unit) }
        }
    }
}

@Composable
private fun durationPlainText(minutes: Int): String =
    ShortDuration.parts(minutes)
        .map { part -> "${part.value} ${stringResource(part.unit)}" }
        .joinToString(" ")

private val StudyTimeAccentColor = Color(0xFFB8892E)
private const val LOADING_VALUE = "--"
private const val EMPTY_VALUE = "–"
