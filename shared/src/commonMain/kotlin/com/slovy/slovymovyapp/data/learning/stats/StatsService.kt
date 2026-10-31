package com.slovy.slovymovyapp.data.learning.stats

import com.slovy.slovymovyapp.analytics.PerformanceMonitoring
import com.slovy.slovymovyapp.analytics.putAttributes
import com.slovy.slovymovyapp.analytics.use
import com.slovy.slovymovyapp.data.learning.CardFamily
import com.slovy.slovymovyapp.data.learning.CardState
import com.slovy.slovymovyapp.data.learning.fsrs.DAY
import com.slovy.slovymovyapp.data.learning.fsrs.FsrsDefaults
import com.slovy.slovymovyapp.db.FavoritesQueries
import com.slovy.slovymovyapp.db.SelectCardSchedulingByLang
import com.slovy.slovymovyapp.ingestion.JsonIngestionBuilder
import com.slovy.slovymovyapp.util.roundUpToWholeMinutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.*
import kotlin.math.pow
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

class StatsService(
    private val learning: FavoritesQueries,
    private val clock: Clock,
) {

    /**
     * [studiedFamilies] are the task families the learner studies this language in. A word's
     * stage is judged on its cards in those families only, so a learner on a limited selection of
     * formats can still bring a word to learned; cards of switched-off families keep their
     * scheduling but are not counted.
     */
    @OptIn(ExperimentalTime::class)
    fun rewardSnapshot(
        langCode: String,
        studiedFamilies: Collection<CardFamily>,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        today: LocalDate = clock.now().toLocalDateTime(timeZone).date,
    ): StatsRewardSnapshot {
        val practicedDays = practicedDays(langCode = langCode, timeZone = timeZone)
        return StatsRewardSnapshot(
            streakDays = computeStreak(today = today, practicedDays = practicedDays),
            pipeline = pipelineSnapshot(langCode, studiedFamilies),
        )
    }

    fun pipelineSnapshot(langCode: String, studiedFamilies: Collection<CardFamily>): List<StatsPipelineStage> =
        computePipeline(
            cardRows = learning.selectCardSchedulingByLang(langCode).executeAsList(),
            queuedCount = learning.countPendingFavoritesByLang(langCode).executeAsOne().toInt(),
            studiedFamilies = studiedFamilies,
        )

    @OptIn(ExperimentalTime::class)
    fun statsScreenData(
        langCode: String,
        today: LocalDate,
        studiedFamilies: Collection<CardFamily>,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): StatsScreenData = PerformanceMonitoring.startTrace("stats_screen_data").use { trace ->
        trace.putAttributes(mapOf("lang" to langCode))
        val todayStartMs = today.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val tomorrowStartMs = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()
        val weekStartDate = weekStart(today)
        val weekStartMs = weekStartDate.atStartOfDayIn(timeZone).toEpochMilliseconds()

        val reviewsToday = learning.countReviewsBetween(
            lang_code = langCode,
            start_inclusive = todayStartMs,
            end_exclusive = tomorrowStartMs,
        ).executeAsOne().toInt()
        val reviewsWeek = learning.countReviewsBetween(
            lang_code = langCode,
            start_inclusive = weekStartMs,
            end_exclusive = tomorrowStartMs,
        ).executeAsOne().toInt()
        val minutesToday = durationMsToDisplayMinutes(
            learning.sumReviewDurationBetween(
                lang_code = langCode,
                start_inclusive = todayStartMs,
                end_exclusive = tomorrowStartMs,
            ).executeAsOne(),
        )
        val minutesWeek = durationMsToDisplayMinutes(
            learning.sumReviewDurationBetween(
                lang_code = langCode,
                start_inclusive = weekStartMs,
                end_exclusive = tomorrowStartMs,
            ).executeAsOne(),
        )

        val practicedDays = practicedDays(langCode = langCode, timeZone = timeZone)
        val streakDays = computeStreak(today = today, practicedDays = practicedDays)
        val activeDaysTotal = practicedDays.size
        val firstFavoriteDate = learning.selectFirstFavoriteCreatedAtByLang(langCode)
            .executeAsOne()
            .first_created_at
            ?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(timeZone).date }
        val firstActivityDate = listOfNotNull(practicedDays.minOrNull(), firstFavoriteDate).minOrNull()

        val practiceLog = practicedDays
            .asSequence()
            .map { StatsPracticeDay(it.year, it.month.number - 1, it.day) }
            .toSet()

        val cardRows = learning.selectCardSchedulingByLang(langCode).executeAsList()
        val queuedLemmas = learning.selectPendingFavoriteLemmasByLang(langCode).executeAsList()
        val wordsTotal = cardRows.asSequence()
            .map { it.lemma_id }
            .plus(queuedLemmas.asSequence().map { JsonIngestionBuilder.generateLemmaId(it) })
            .toSet()
            .size
        val pipeline = computePipeline(
            cardRows = cardRows,
            queuedCount = learning.countPendingFavoritesByLang(langCode).executeAsOne().toInt(),
            studiedFamilies = studiedFamilies,
        )

        val nowMs = clock.now().toEpochMilliseconds()
        val delayedDueLemmaCount = learning.countDelayedDueLemmasByLang(langCode, nowMs, studiedFamilies).executeAsOne().toInt()
        val delayedDueCardCount = learning.countDelayedDueCardsByLang(langCode, nowMs, studiedFamilies).executeAsOne().toInt()

        trace.putMetric("card_rows", cardRows.size.toLong())
        trace.putMetric("queued_lemmas", queuedLemmas.size.toLong())
        trace.putMetric("words_total", wordsTotal.toLong())
        trace.putMetric("reviews_today", reviewsToday.toLong())
        trace.putMetric("delayed_due_lemmas", delayedDueLemmaCount.toLong())
        StatsScreenData(
            streakDays = streakDays,
            activeDaysTotal = activeDaysTotal,
            practiceLog = practiceLog,
            reviewsToday = reviewsToday,
            reviewsWeek = reviewsWeek,
            minutesToday = minutesToday,
            minutesWeek = minutesWeek,
            wordsTotal = wordsTotal,
            pipeline = pipeline,
            delayedDueLemmaCount = delayedDueLemmaCount,
            delayedDueCardCount = delayedDueCardCount,
            firstActivityDate = firstActivityDate,
        )
    }

    /** Totals for the week that starts on [weekStart], which must be a week start as [weekStart] returns it. */
    @OptIn(ExperimentalTime::class)
    fun weekActivity(
        langCode: String,
        weekStart: LocalDate,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): StatsWeekActivity {
        val startMs = weekStart.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val endMs = weekStart.plus(DAYS_IN_WEEK, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()
        return StatsWeekActivity(
            meaningsSaved = learning.countFavoritesCreatedBetween(
                lang_code = langCode,
                start_inclusive = startMs,
                end_exclusive = endMs,
            ).executeAsOne().toInt(),
            reviews = learning.countReviewsBetween(
                lang_code = langCode,
                start_inclusive = startMs,
                end_exclusive = endMs,
            ).executeAsOne().toInt(),
            meaningsReviewed = learning.countReviewedSensesBetween(
                lang_code = langCode,
                start_inclusive = startMs,
                end_exclusive = endMs,
            ).executeAsOne().toInt(),
            minutes = durationMsToDisplayMinutes(
                learning.sumReviewDurationBetween(
                    lang_code = langCode,
                    start_inclusive = startMs,
                    end_exclusive = endMs,
                ).executeAsOne(),
            ),
        )
    }

    /**
     * Sense ids of the meanings the pipeline counts for [langCode]: those still queued and those
     * with a card in rotation. It is the same population as the meanings total, so a breakdown of
     * it cannot add up to more than that total.
     */
    fun savedSenseIds(langCode: String): List<String> {
        val queued = learning.selectPendingFavoriteSenseIdsByLang(langCode).executeAsList()
        val inRotation = learning.selectCardSchedulingByLang(langCode).executeAsList().map { it.sense_id.toString() }
        return (queued + inRotation).distinct()
    }

    private fun computeStreak(today: LocalDate, practicedDays: Set<LocalDate>): Int {
        if (practicedDays.isEmpty()) return 0
        var streak = 0
        var cursor = today
        // Allow today's "no reviews yet" to not break the streak.
        if (today !in practicedDays) {
            cursor = today.minus(1, DateTimeUnit.DAY)
        }
        while (cursor in practicedDays) {
            streak++
            cursor = cursor.minus(1, DateTimeUnit.DAY)
        }
        return streak
    }

    private fun practicedDays(
        langCode: String,
        timeZone: TimeZone,
    ): Set<LocalDate> = learning
        .selectReviewTimestampsSince(langCode, since = 0L)
        .executeAsList()
        .asSequence()
        .map { Instant.fromEpochMilliseconds(it).toLocalDateTime(timeZone).date }
        .toSet()

    private fun computePipeline(
        cardRows: List<SelectCardSchedulingByLang>,
        queuedCount: Int,
        studiedFamilies: Collection<CardFamily>,
    ): List<StatsPipelineStage> {
        val counts = StatsPipelineStageId.entries.associateWith { 0 }.toMutableMap()
        counts[StatsPipelineStageId.QUEUE] = queuedCount
        val studied = studiedFamilies.toSet()
        cardRows
            .groupBy { it.sense_id }
            .values
            .forEach { senseCards ->
                val studiedCards = senseCards.filter { it.family in studied }
                // A sense with cards only in switched-off families is waiting for intake to
                // re-enter it in a studied one, which is what the queue stage means.
                val stage = if (studiedCards.isEmpty()) StatsPipelineStageId.QUEUE else classifySense(studiedCards)
                counts[stage] = counts.getValue(stage) + 1
            }
        return StatsPipelineStageId.entries.map { id ->
            StatsPipelineStage(id = id, count = counts.getValue(id))
        }
    }

    private fun classifySense(
        senseCards: List<SelectCardSchedulingByLang>
    ): StatsPipelineStageId {
        if (senseCards.any { it.state == CardState.NEW }) return StatsPipelineStageId.NEW
        val minStability = senseCards.minOf { it.stability }
        return when {
            minStability >= MATURITY_STABILITY_DAYS -> StatsPipelineStageId.LEARNED
            minStability < WEAK_MAX_DAYS -> StatsPipelineStageId.FRESH
            minStability < MIDDLE_MAX_DAYS -> StatsPipelineStageId.MIDDLE
            else -> StatsPipelineStageId.STRONG
        }
    }

    @OptIn(ExperimentalTime::class)
    fun globalStats(langCode: String): GlobalStats {
        val now = clock.now().toEpochMilliseconds()
        val since = now - 7 * DAY.inWholeMilliseconds
        val totalReviews = learning.countReviewsSince(langCode, since).executeAsOne()
        val successfulReviews = learning.countSuccessfulReviewsSince(langCode, since).executeAsOne()
        return GlobalStats(
            totalCards = learning.countCardsByLang(langCode).executeAsOne().toInt(),
            dueToday = learning.countDueCardsByLangDistinctByLemma(
                lang_code = langCode,
                now = now,
                allowed_families = CardFamily.entries,
            ).executeAsOne().toInt(),
            reviewedLast7d = totalReviews.toInt(),
            rollingRetention7d = if (totalReviews == 0L) null else successfulReviews.toDouble() / totalReviews,
            matureCount = learning.countMatureCardsByLang(langCode, MATURITY_STABILITY_DAYS).executeAsOne().toInt(),
        )
    }

    /** Lemmas with a card due now in one of [allowedFamilies]: what a session would serve. */
    @OptIn(ExperimentalTime::class)
    suspend fun dueNow(langCode: String, allowedFamilies: Collection<CardFamily>): Int = withContext(Dispatchers.IO) {
        val now = clock.now().toEpochMilliseconds()
        learning.countDueCardsByLangDistinctByLemma(
            lang_code = langCode,
            now = now,
            allowed_families = allowedFamilies,
        ).executeAsOne().toInt()
    }

    @OptIn(ExperimentalTime::class)
    fun reviewQueueStats(langCode: String, studiedFamilies: Collection<CardFamily>): ReviewQueueStats {
        val now = clock.now().toEpochMilliseconds()
        return ReviewQueueStats(
            activeCardCount = learning.countCardsByLang(langCode).executeAsOne().toInt(),
            dueToday = learning.countDueCardsByLangDistinctByLemma(
                lang_code = langCode,
                now = now,
                allowed_families = studiedFamilies,
            ).executeAsOne().toInt(),
            delayedDueLemmaCount = learning.countDelayedDueLemmasByLang(langCode, now, studiedFamilies).executeAsOne().toInt(),
            delayedDueCardCount = learning.countDelayedDueCardsByLang(langCode, now, studiedFamilies).executeAsOne().toInt(),
            pendingFavoriteLemmaCount = learning.countPendingFavoriteLemmasByLang(langCode).executeAsOne().toInt(),
            // Over the studied families only: a hidden card due now must not read as "next
            // review: now" and hide the study-done card behind an empty study card.
            nextReviewAtEpochMs = learning.selectNextReviewAtByLang(langCode, studiedFamilies).executeAsOne().next_review_at,
        )
    }

    companion object {
        const val DAYS_IN_WEEK = 7

        /** The Monday of the week [date] falls in. */
        fun weekStart(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.ordinal, DateTimeUnit.DAY)
    }
}

private fun durationMsToDisplayMinutes(durationMs: Long): Int = durationMs
    .milliseconds
    .roundUpToWholeMinutes()
    .coerceAtMost(Int.MAX_VALUE.toLong())
    .toInt()

fun retrievability(
    stabilityDays: Double,
    elapsedDays: Double,
    decay: Double = -FsrsDefaults.WEIGHTS[20],
): Double {
    if (stabilityDays <= 0.0) return 0.0
    val factor = 0.9.pow(1.0 / decay) - 1
    return (1.0 + factor * elapsedDays / stabilityDays).pow(decay)
}

private const val WEAK_MAX_DAYS = 3.0
private const val MIDDLE_MAX_DAYS = 14.0
const val MATURITY_STABILITY_DAYS = 90.0
