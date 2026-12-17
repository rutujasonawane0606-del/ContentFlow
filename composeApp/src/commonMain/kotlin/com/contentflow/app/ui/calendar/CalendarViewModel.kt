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

data class CalendarUiState(
    val displayYear: Int,
    val displayMonth: Int,
    val selectedDay: Int,
    val selectedPlatform: PlatformType? = null,
    val activeTab: Int = 0, // 0 = Daily Plan, 1 = Upcoming Schedule, 2 = Missed Content
    val scriptsByDayKey: Map<Int, List<Script>> = emptyMap(),
    val selectedDayScripts: List<Script> = emptyList(),
    val upcomingScripts: List<Script> = emptyList(),
    val missedScripts: List<Script> = emptyList()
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
        val todayStart = PlatformTime.startOfTodayMillis()

        val scheduledOnly = filtered.filter { it.publishingDateMillis != null }
        val byDayKey = scheduledOnly.groupBy { script ->
            PlatformTime.toDateParts(script.publishingDateMillis!!).dayKey
        }

        val currentDayKey = year * 10000 + month * 100 + day
        val dayScripts = byDayKey[currentDayKey].orEmpty()

        val upcoming = scheduledOnly
            .filter { it.publishingDateMillis!! >= todayStart && it.status != ScriptStatus.PUBLISHED }
            .sortedBy { it.publishingDateMillis }

        val missed = scheduledOnly
            .filter { it.publishingDateMillis!! < todayStart && it.status != ScriptStatus.PUBLISHED }
            .sortedByDescending { it.publishingDateMillis }

        CalendarUiState(
            displayYear = year,
            displayMonth = month,
            selectedDay = day,
            selectedPlatform = platformFilter,
            activeTab = tab,
            scriptsByDayKey = byDayKey,
            selectedDayScripts = dayScripts,
            upcomingScripts = upcoming,
            missedScripts = missed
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
    }

    fun selectPlatform(platform: PlatformType?) {
        selectedPlatform.value = platform
    }

    fun selectTab(tab: Int) {
        activeTab.value = tab
    }

    fun toggleReminder(script: Script) {
        viewModelScope.launch {
            repository.saveScript(script.copy(reminderEnabled = !script.reminderEnabled))
        }
    }
}
