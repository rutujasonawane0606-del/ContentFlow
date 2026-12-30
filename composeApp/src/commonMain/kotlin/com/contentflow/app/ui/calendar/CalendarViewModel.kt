package com.contentflow.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contentflow.app.data.repository.CreatorRepository
import com.contentflow.app.domain.model.PlatformType
import com.contentflow.app.domain.model.Script
import com.contentflow.app.domain.model.ScriptStatus
import com.contentflow.app.platform.PlatformTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlatformTrackStat(
    val platform: PlatformType,
    val totalCount: Int,
    val sentCount: Int,
    val scheduledPendingCount: Int,
    val readyOrDraftCount: Int
)

data class TrackSummary(
    val totalScripts: Int = 0,
    val sentCount: Int = 0,
    val scheduledPendingCount: Int = 0,
    val readyOrDraftCount: Int = 0,
    val topCategoryLabel: String? = null,
    val topCategoryCount: Int = 0,
    val readyToScheduleCount: Int = 0,
    val platformBreakdown: List<PlatformTrackStat> = emptyList()
)

data class CalendarUiState(
    val displayYear: Int,
    val displayMonth: Int,
    val selectedDay: Int,
    val selectedPlatform: PlatformType? = null,
    val availablePlatforms: List<PlatformType> = listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE),
    val activeTab: Int = 0, // 0 = Today / Selected Day Plan, 1 = Upcoming Schedule, 2 = Missed Content
    val isTodaySelected: Boolean = true,
    val scriptsByDayKey: Map<Int, List<Script>> = emptyMap(),
    val selectedDayScripts: List<Script> = emptyList(),
    val upcomingScripts: List<Script> = emptyList(),
    val missedScripts: List<Script> = emptyList(),
    val overdueCheckInScripts: List<Script> = emptyList(),
    val monthTrackSummary: TrackSummary = TrackSummary(),
    val allTimeTrackSummary: TrackSummary = TrackSummary(),
    val unscheduledReadyScripts: List<Script> = emptyList()
) {
    val selectedDateMillis: Long
        get() = PlatformTime.toEpochMillis(displayYear, displayMonth, selectedDay, 9, 0)
}

class CalendarViewModel(
    private val repository: CreatorRepository
) : ViewModel() {

    private val todayParts = PlatformTime.toDateParts(PlatformTime.currentTimeMillis())

    private val displayYear = MutableStateFlow(todayParts.year)
    private val displayMonth = MutableStateFlow(todayParts.month)
    private val selectedDay = MutableStateFlow(todayParts.day)
    private val selectedPlatform = MutableStateFlow<PlatformType?>(null)
    private val activeTab = MutableStateFlow(0)

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.observeAllScripts(),
        combine(displayYear, displayMonth, selectedDay) { y, m, d -> Triple(y, m, d) },
        selectedPlatform,
        activeTab
    ) { allScripts, (year, month, day), platformFilter, tab ->
        val filtered = allScripts.filter { script ->
            platformFilter == null || script.platform == platformFilter || script.platform == PlatformType.BOTH
        }
        val now = PlatformTime.currentTimeMillis()
        val currentTodayKey = PlatformTime.toDateParts(now).dayKey

        val scheduledOnly = filtered.filter { it.publishingDateMillis != null }
        val byDayKey = scheduledOnly.groupBy { script ->
            PlatformTime.toDateParts(script.publishingDateMillis!!).dayKey
        }

        val currentDayKey = year * 10000 + month * 100 + day
        val dayScripts = byDayKey[currentDayKey].orEmpty()

        // Today's scheduled items belong to Today's view; Upcoming strictly starts from Tomorrow
        val upcoming = scheduledOnly
            .filter { script ->
                val dayKey = PlatformTime.toDateParts(script.publishingDateMillis!!).dayKey
                dayKey > currentTodayKey && !script.isSentOrUsed
            }
            .sortedBy { it.publishingDateMillis }

        val missed = scheduledOnly
            .filter { script ->
                val dayKey = PlatformTime.toDateParts(script.publishingDateMillis!!).dayKey
                dayKey < currentTodayKey && !script.isSentOrUsed
            }
            .sortedByDescending { it.publishingDateMillis }

        val overdueCheckIns = scheduledOnly
            .filter { script ->
                script.publishingDateMillis!! < now && !script.isSentOrUsed
            }
            .sortedByDescending { it.publishingDateMillis }

        val platforms = (listOf(PlatformType.INSTAGRAM, PlatformType.YOUTUBE) + allScripts.map { it.platform }).distinct()

        val monthScripts = filtered.filter { script ->
            val relevantMillis = script.publishingDateMillis ?: script.sentAtMillis ?: script.createdAtMillis
            val parts = PlatformTime.toDateParts(relevantMillis)
            parts.year == year && parts.month == month
        }
        val monthSummary = computeTrackSummary(monthScripts)
        val allTimeSummary = computeTrackSummary(filtered)
        val unscheduledReady = filtered.filter { script ->
            script.status == ScriptStatus.READY_TO_RECORD &&
                script.publishingDateMillis == null &&
                !script.isSentOrUsed
        }

        CalendarUiState(
            displayYear = year,
            displayMonth = month,
            selectedDay = day,
            selectedPlatform = platformFilter,
            availablePlatforms = platforms,
            activeTab = tab,
            isTodaySelected = currentDayKey == currentTodayKey,
            scriptsByDayKey = byDayKey,
            selectedDayScripts = dayScripts,
            upcomingScripts = upcoming,
            missedScripts = missed,
            overdueCheckInScripts = overdueCheckIns,
            monthTrackSummary = monthSummary,
            allTimeTrackSummary = allTimeSummary,
            unscheduledReadyScripts = unscheduledReady
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(
            displayYear = todayParts.year,
            displayMonth = todayParts.month,
            selectedDay = todayParts.day
        )
    )

    fun previousMonth() {
        val currentMonth = displayMonth.value
        val currentYear = displayYear.value
        val newMonth = if (currentMonth == 1) 12 else currentMonth - 1
        val newYear = if (currentMonth == 1) currentYear - 1 else currentYear
        displayYear.value = newYear
        displayMonth.value = newMonth
        selectedDay.value = selectedDay.value.coerceAtMost(PlatformTime.daysInMonth(newYear, newMonth))
    }

    fun nextMonth() {
        val currentMonth = displayMonth.value
        val currentYear = displayYear.value
        val newMonth = if (currentMonth == 12) 1 else currentMonth + 1
        val newYear = if (currentMonth == 12) currentYear + 1 else currentYear
        displayYear.value = newYear
        displayMonth.value = newMonth
        selectedDay.value = selectedDay.value.coerceAtMost(PlatformTime.daysInMonth(newYear, newMonth))
    }

    fun selectDay(day: Int) {
        selectedDay.value = day
        activeTab.value = 0
    }

    fun selectPlatform(platform: PlatformType?) {
        selectedPlatform.value = platform
    }

    fun selectTab(tab: Int) {
        activeTab.value = tab
    }

    fun toggleReminder(script: Script) {
        viewModelScope.launch {
            repository.saveScript(
                script.copy(
                    reminderEnabled = !script.reminderEnabled,
                    reminderSentAtMillis = null
                )
            )
        }
    }

    fun toggleSentUsed(script: Script) {
        viewModelScope.launch {
            if (script.sentAtMillis != null) {
                repository.unmarkScriptSent(script.id)
            } else {
                repository.markScriptSent(script.id)
            }
        }
    }

    fun rescheduleScript(script: Script, newDateMillis: Long?) {
        viewModelScope.launch {
            repository.saveScript(
                script.copy(
                    publishingDateMillis = newDateMillis,
                    reminderEnabled = if (newDateMillis != null) true else false,
                    reminderSentAtMillis = null
                )
            )
        }
    }

    fun markAllMissedAsSent(missedScripts: List<Script>) {
        if (missedScripts.isEmpty()) return
        viewModelScope.launch {
            missedScripts.forEach { script ->
                repository.markScriptSent(script.id)
            }
        }
    }

    private fun computeTrackSummary(scripts: List<Script>): TrackSummary {
        if (scripts.isEmpty()) return TrackSummary()
        val sentCount = scripts.count { it.isSentOrUsed }
        val scheduledPendingCount = scripts.count {
            (it.publishingDateMillis != null || it.status == ScriptStatus.SCHEDULED) && !it.isSentOrUsed
        }
        val readyOrDraftCount = (scripts.size - sentCount - scheduledPendingCount).coerceAtLeast(0)
        val readyToScheduleCount = scripts.count {
            it.status == ScriptStatus.READY_TO_RECORD && it.publishingDateMillis == null && !it.isSentOrUsed
        }
        val topCatEntry = scripts.groupingBy { it.category.label }
            .eachCount()
            .maxByOrNull { it.value }
        val breakdown = scripts.groupBy { it.platform }
            .map { (platform, list) ->
                val pSent = list.count { it.isSentOrUsed }
                val pSched = list.count {
                    (it.publishingDateMillis != null || it.status == ScriptStatus.SCHEDULED) && !it.isSentOrUsed
                }
                val pDraftReady = (list.size - pSent - pSched).coerceAtLeast(0)
                PlatformTrackStat(
                    platform = platform,
                    totalCount = list.size,
                    sentCount = pSent,
                    scheduledPendingCount = pSched,
                    readyOrDraftCount = pDraftReady
                )
            }
            .sortedByDescending { it.totalCount }

        return TrackSummary(
            totalScripts = scripts.size,
            sentCount = sentCount,
            scheduledPendingCount = scheduledPendingCount,
            readyOrDraftCount = readyOrDraftCount,
            topCategoryLabel = topCatEntry?.key,
            topCategoryCount = topCatEntry?.value ?: 0,
            readyToScheduleCount = readyToScheduleCount,
            platformBreakdown = breakdown
        )
    }
}
