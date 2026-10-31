package com.slovy.slovymovyapp.ui.stats

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slovy.slovymovyapp.analytics.Analytics
import com.slovy.slovymovyapp.analytics.AnalyticsEvent
import com.slovy.slovymovyapp.data.Language
import com.slovy.slovymovyapp.data.learning.StudyFormatsRepository
import com.slovy.slovymovyapp.data.learning.stats.StatsPipelineStage
import com.slovy.slovymovyapp.data.learning.stats.StatsPracticeDay
import com.slovy.slovymovyapp.data.learning.stats.StatsScreenData
import com.slovy.slovymovyapp.data.learning.stats.StatsService
import com.slovy.slovymovyapp.data.learning.stats.StatsWeekActivity
import com.slovy.slovymovyapp.data.remote.DictionaryRepository
import com.slovy.slovymovyapp.data.remote.LearnerLevel
import com.slovy.slovymovyapp.data.learning.stats.StatsYearMonth
import com.slovy.slovymovyapp.logging.AppLogger
import com.slovy.slovymovyapp.data.settings.Setting
import com.slovy.slovymovyapp.data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import slovymovyapp.composeapp.generated.resources.*
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

data class StatsUiState(
    val learningLanguages: List<Language>,
    val selectedLanguage: Language,
    val languageDropdownExpanded: Boolean = false,
    val today: LocalDate,
    val viewMonth: StatsYearMonth,
    val isLoading: Boolean,
    val streakDays: Int,
    val activeDaysTotal: Int,
    val practiceLog: Set<StatsPracticeDay>,
    val reviewsToday: Int,
    val reviewsWeek: Int,
    val minutesToday: Int,
    val minutesWeek: Int,
    val wordsTotal: Int,
    val pipeline: List<StatsPipelineStage>,
    val delayedDueLemmaCount: Int = 0,
    val delayedDueCardCount: Int = 0,
    /** Saved meanings per learner level; a level with none is absent. Null while the levels are unknown. */
    val levelCounts: Map<LearnerLevel, Int>?,
    /** Which week the Activity card shows: 0 is the week of [today], 1 the week before it. */
    val weeksAgo: Int,
    val weekActivity: StatsWeekActivity,
    val previousWeekActivity: StatsWeekActivity,
    val firstActivityDate: LocalDate?,
) {
    val sensesTotal: Int get() = pipeline.sumOf { it.count }
    val showLanguagePicker: Boolean get() = learningLanguages.size > 1
    /** Monday of the week the Activity card shows. */
    val weekStart: LocalDate
        get() = StatsService.weekStart(today).minus(weeksAgo * StatsService.DAYS_IN_WEEK, DateTimeUnit.DAY)
    val canStepWeekForward: Boolean get() = weeksAgo > 0
    val canStepWeekBack: Boolean
        get() = firstActivityDate != null && weekStart > StatsService.weekStart(firstActivityDate)
}

@OptIn(ExperimentalTime::class)
class StatsViewModel(
    initialLearningLanguages: List<Language>,
    private val statsService: StatsService,
    private val dictionaryRepository: DictionaryRepository,
    private val settingsRepository: SettingsRepository,
    private val studyFormatsRepository: StudyFormatsRepository,
    private val clock: Clock,
) : ViewModel() {
    val scrollState = ScrollState(0)

    var state by mutableStateOf(initialStatsState(initialLearningLanguages, clock))
        private set

    private var savedStatsLanguage: Language? = null
    private var savedStatsLanguageLoaded = false
    private var languageSelectedDuringRestore = false
    private var reloadRequestId = 0
    private var weekRequestId = 0

    /** The week whose numbers are in [state]; a load that fails puts the title back on it. */
    private var shownWeeksAgo = 0

    init {
        viewModelScope.launch {
            val savedCode = settingsRepository.getById(Setting.Name.STATS_LANGUAGE)
                ?.value?.jsonPrimitive?.contentOrNull
            if (!languageSelectedDuringRestore) {
                savedStatsLanguage = savedCode?.let { Language.fromCodeOrNull(it) }
            }
            savedStatsLanguageLoaded = true
            val selected = selectedLanguageFor(state.learningLanguages)
            if (selected != state.selectedLanguage) {
                state = state.copy(selectedLanguage = selected)
            }
            scheduleReload()
        }
    }

    fun updateLearningLanguages(languages: List<Language>) {
        val normalized = languages.ifEmpty { listOf(Language.ENGLISH) }.distinct().sortedBy { it.ordinal }
        val selected = selectedLanguageFor(normalized)
        if (normalized == state.learningLanguages && selected == state.selectedLanguage) return
        val languageChanged = selected != state.selectedLanguage
        state = state.copy(learningLanguages = normalized, selectedLanguage = selected)
        if (languageChanged) resetForLanguageChange()
        scheduleReload()
    }

    fun setSelectedLanguage(language: Language) {
        if (state.selectedLanguage == language) return
        state = state.copy(selectedLanguage = language, languageDropdownExpanded = false)
        resetForLanguageChange()
        savedStatsLanguage = language
        if (!savedStatsLanguageLoaded) {
            languageSelectedDuringRestore = true
        }
        viewModelScope.launch {
            settingsRepository.insert(Setting(Setting.Name.STATS_LANGUAGE, JsonPrimitive(language.code)))
            // Stats offers only learning languages, so the pick is one by construction.
            settingsRepository.setLastPickedLanguage(language)
            Analytics.logEvent(
                AnalyticsEvent.SETTING_CHANGED,
                mapOf("setting" to "stats_language", "value" to language.code),
            )
        }
        scheduleReload()
    }

    fun setLanguageDropdownExpanded(expanded: Boolean) {
        state = state.copy(languageDropdownExpanded = expanded)
    }

    fun stepMonth(delta: Int) {
        val current = state.viewMonth
        val next = when (current.monthZeroBased + delta) {
            -1 -> StatsYearMonth(current.year - 1, 11)
            12 -> StatsYearMonth(current.year + 1, 0)
            else -> current.copy(monthZeroBased = current.monthZeroBased + delta)
        }
        val todayMonth = StatsYearMonth(state.today.year, state.today.month.ordinal)
        if (next.year > todayMonth.year || (next.year == todayMonth.year && next.monthZeroBased > todayMonth.monthZeroBased)) return
        state = state.copy(viewMonth = next)
    }

    fun stepWeek(delta: Int) {
        val allowed = when {
            delta < 0 -> state.canStepWeekBack
            delta > 0 -> state.canStepWeekForward
            else -> false
        }
        if (!allowed) return
        val weeksAgo = state.weeksAgo - delta
        val langCode = state.selectedLanguage.code
        val requestId = ++weekRequestId
        // The title moves at once; the numbers follow when the two weeks are read.
        state = state.copy(weeksAgo = weeksAgo)
        val weekStart = state.weekStart
        viewModelScope.launch {
            val weeks = try {
                withContext(Dispatchers.Default) { loadWeeks(langCode, weekStart) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.warn(TAG, "Week activity failed to load", e)
                // Back to the week whose numbers are still on screen, rather than a new title over old numbers.
                if (weekRequestId == requestId) state = state.copy(weeksAgo = shownWeeksAgo)
                return@launch
            }
            if (weekRequestId != requestId) return@launch
            shownWeeksAgo = weeksAgo
            state = state.copy(weekActivity = weeks.first, previousWeekActivity = weeks.second)
        }
    }

    fun refresh() {
        scheduleReload()
    }

    /** The viewed week and the one before it, which it is compared with. */
    private fun loadWeeks(langCode: String, weekStart: LocalDate): Pair<StatsWeekActivity, StatsWeekActivity> =
        statsService.weekActivity(langCode, weekStart) to
            statsService.weekActivity(langCode, weekStart.minus(StatsService.DAYS_IN_WEEK, DateTimeUnit.DAY))

    /**
     * Another language's numbers must not stay up under the new one, and its history must not
     * decide how far back the weeks go, so everything language-bound is cleared until the reload.
     */
    private fun resetForLanguageChange() {
        shownWeeksAgo = 0
        state = state.copy(
            weeksAgo = 0,
            weekActivity = EMPTY_WEEK,
            previousWeekActivity = EMPTY_WEEK,
            firstActivityDate = null,
            levelCounts = null,
        )
    }

    /**
     * Level counts come from the dictionary databases, which can be missing, mid-replacement or
     * damaged, and reading them waits on their leases. They load on their own so the rest of the
     * screen, which is read from the app database alone, neither waits for them nor fails with them.
     */
    private fun launchLevelCountsLoad(language: Language, requestId: Int) {
        viewModelScope.launch {
            val levelCounts = try {
                withContext(Dispatchers.Default) {
                    dictionaryRepository.getSenseLevelCounts(
                        language = language,
                        senseIds = statsService.savedSenseIds(language.code),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.warn(TAG, "Level counts failed to load", e)
                null
            }
            if (isCurrentReload(requestId)) state = state.copy(levelCounts = levelCounts)
        }
    }

    private fun scheduleReload() {
        if (!savedStatsLanguageLoaded) return
        val today = currentLocalDate(clock)
        val language = state.selectedLanguage
        val langCode = language.code
        val requestId = ++reloadRequestId
        // Supersedes a week step still in flight, whose result would be for the old day or language.
        weekRequestId++
        state = state.copy(today = today, isLoading = true)
        val weeksAgo = state.weeksAgo
        val weekStart = state.weekStart
        launchLevelCountsLoad(language, requestId)
        viewModelScope.launch {
            val load = try {
                withContext(Dispatchers.Default) {
                    StatsLoad(
                        data = statsService.statsScreenData(langCode, today, studyFormatsRepository.get(langCode).families),
                        weeks = loadWeeks(langCode, weekStart),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.warn(TAG, "Stats failed to load", e)
                if (isCurrentReload(requestId)) {
                    // A week step this reload superseded never got its numbers; go back to the week that has them.
                    val keepWeek = state.weeksAgo != weeksAgo
                    state = state.copy(
                        isLoading = false,
                        weeksAgo = if (keepWeek) state.weeksAgo else shownWeeksAgo,
                    )
                }
                return@launch
            }
            if (!isCurrentReload(requestId)) return@launch
            val data = load.data
            state = state.copy(
                today = today,
                isLoading = false,
                firstActivityDate = data.firstActivityDate,
                streakDays = data.streakDays,
                activeDaysTotal = data.activeDaysTotal,
                practiceLog = data.practiceLog,
                reviewsToday = data.reviewsToday,
                reviewsWeek = data.reviewsWeek,
                minutesToday = data.minutesToday,
                minutesWeek = data.minutesWeek,
                wordsTotal = data.wordsTotal,
                pipeline = data.pipeline,
                delayedDueLemmaCount = data.delayedDueLemmaCount,
                delayedDueCardCount = data.delayedDueCardCount,
            )
            // A week step taken while this was loading has its own load for the week now shown.
            if (state.weeksAgo == weeksAgo) {
                shownWeeksAgo = weeksAgo
                state = state.copy(weekActivity = load.weeks.first, previousWeekActivity = load.weeks.second)
            }
        }
    }

    private fun isCurrentReload(requestId: Int): Boolean =
        reloadRequestId == requestId

    private fun selectedLanguageFor(languages: List<Language>): Language {
        val saved = savedStatsLanguage
        return when {
            saved != null && saved in languages -> saved
            state.selectedLanguage in languages -> state.selectedLanguage
            else -> languages.first()
        }
    }

    private class StatsLoad(
        val data: StatsScreenData,
        val weeks: Pair<StatsWeekActivity, StatsWeekActivity>,
    )

    private companion object {
        const val TAG = "StatsViewModel"
        val EMPTY_WEEK = StatsWeekActivity(meaningsSaved = 0, reviews = 0, meaningsReviewed = 0, minutes = 0)
    }
}
