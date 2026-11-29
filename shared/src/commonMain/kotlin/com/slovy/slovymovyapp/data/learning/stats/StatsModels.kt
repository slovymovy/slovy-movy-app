package com.slovy.slovymovyapp.data.learning.stats

import kotlinx.datetime.LocalDate

data class GlobalStats(
    val totalCards: Int,
    val dueToday: Int,
    val reviewedLast7d: Int,
    val rollingRetention7d: Double?,
    val matureCount: Int,
)

data class ReviewQueueStats(
    val activeCardCount: Int,
    val dueToday: Int,
    val delayedDueLemmaCount: Int,
    val delayedDueCardCount: Int,
    val pendingFavoriteLemmaCount: Int,
    val nextReviewAtEpochMs: Long?,
)

enum class StatsPipelineStageId {
    QUEUE,
    NEW,
    FRESH,
    MIDDLE,
    STRONG,
    LEARNED,
}

data class StatsPipelineStage(
    val id: StatsPipelineStageId,
    val count: Int,
)

data class StatsRewardSnapshot(
    val streakDays: Int,
    val pipeline: List<StatsPipelineStage>,
)

data class StatsYearMonth(
    val year: Int,
    val monthZeroBased: Int,
)

data class StatsPracticeDay(
    val year: Int,
    val monthZeroBased: Int,
    val day: Int,
)

/** What happened in one Monday-to-Sunday week, for one learning language. */
data class StatsWeekActivity(
    val meaningsSaved: Int,
    val reviews: Int,
    /** Distinct meanings among [reviews]; a meaning reviewed on several days counts once. */
    val meaningsReviewed: Int,
    val minutes: Int,
)

data class StatsScreenData(
    val streakDays: Int,
    val activeDaysTotal: Int,
    val practiceLog: Set<StatsPracticeDay>,
    val reviewsToday: Int,
    val reviewsWeek: Int,
    val minutesToday: Int,
    val minutesWeek: Int,
    val wordsTotal: Int,
    val pipeline: List<StatsPipelineStage>,
    val delayedDueLemmaCount: Int,
    val delayedDueCardCount: Int,
    /** Day of the first review or the first saved meaning, whichever is earlier; null when there is neither. */
    val firstActivityDate: LocalDate?,
)
