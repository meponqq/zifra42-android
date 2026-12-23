package ru.zifra42.app.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.auth.AuthRepository
import ru.zifra42.app.core.data.DemoScheduleRepository
import ru.zifra42.app.core.data.LoadFailureKind
import ru.zifra42.app.core.data.LoadResult
import ru.zifra42.app.core.data.RemoteScheduleRepository
import ru.zifra42.app.core.data.ScheduleRepository
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class ScheduleViewMode { DAY, WEEK }

data class ScheduleUiState(
    val selectedDate: LocalDate,
    val viewMode: ScheduleViewMode = ScheduleViewMode.DAY,
    val group: String = "",
    val subgroup: Int = 0,
    val groups: List<String> = emptyList(),
    val isDemo: Boolean = false,
    val day: ScheduleDay? = null,
    val dayLoading: Boolean = true,
    val dayRefreshing: Boolean = false,
    val dayError: LoadFailureKind? = null,
    val dayUpdatedAt: String? = null,
    val week: ScheduleWeek? = null,
    val weekLoading: Boolean = false,
    val weekRefreshing: Boolean = false,
    val weekError: LoadFailureKind? = null,
    val weekUpdatedAt: String? = null,
)

private data class Selection(
    val demo: Boolean,
    val group: String,
    val subgroup: Int,
    val authenticated: Boolean,
    val tokenKey: String?,
)

/**
 * Экранная логика расписания. ViewModel владеет выбором даты, режимом,
 * загрузкой и ошибками; Compose только отображает состояние и отправляет
 * события. Тяжёлые или сетевые операции идут в viewModelScope.
 */
class ScheduleViewModel(
    private val settingsStore: SettingsStore,
    private val demoRepository: DemoScheduleRepository,
    private val remoteRepository: RemoteScheduleRepository,
    private val demoAllowed: Boolean = BuildConfig.DEBUG,
    private val authRepository: AuthRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(
        ScheduleUiState(selectedDate = CollegeTime.smartDefaultDate(CollegeTime.now())),
    )
    val state: StateFlow<ScheduleUiState> = _state.asStateFlow()

    private var activeRepository: ScheduleRepository? = null
    private var activeSelection: Selection? = null
    private var dayRequest = 0
    private var weekRequest = 0
    private var dayLoadJob: Job? = null
    private var weekLoadJob: Job? = null

    init {
        viewModelScope.launch {
            val authFlow = authRepository?.session
                ?.map { it.isAuthenticated to it.accessToken }
                ?.distinctUntilChanged()
                ?: flowOf(false to null)
            combine(settingsStore.settings, authFlow) { settings, auth ->
                Selection(
                    demo = settings.demoMode && demoAllowed,
                    group = settings.group,
                    subgroup = settings.subgroup,
                    authenticated = auth.first,
                    tokenKey = auth.second,
                )
            }
                .distinctUntilChanged()
                .collectLatest { selection -> activateSelection(selection) }
        }
    }

    private fun activateSelection(selection: Selection) {
        if (selection == activeSelection) return
        val changed = activeSelection != null
        val repository = if (selection.demo) demoRepository else remoteRepository
        activeRepository = repository
        val effectiveGroup = selection.group.ifBlank { if (selection.demo) "ИС-251" else "" }
        val effective = selection.copy(group = effectiveGroup)
        activeSelection = effective
        if (changed) {
            dayRequest += 1
            weekRequest += 1
            dayLoadJob?.cancel()
            weekLoadJob?.cancel()
        }
        _state.update { old ->
            old.copy(
                group = effectiveGroup,
                subgroup = selection.subgroup,
                isDemo = selection.demo,
                day = null,
                week = null,
                dayError = null,
                weekError = null,
                dayUpdatedAt = null,
                weekUpdatedAt = null,
                dayLoading = old.viewMode == ScheduleViewMode.DAY,
                weekLoading = old.viewMode == ScheduleViewMode.WEEK,
                dayRefreshing = false,
                weekRefreshing = false,
            )
        }
        loadGroups(repository, selection.demo)
        if (_state.value.viewMode == ScheduleViewMode.WEEK) {
            loadWeek(force = false)
        } else {
            loadDay(force = false)
        }
    }

    private fun loadGroups(repository: ScheduleRepository, demo: Boolean) {
        viewModelScope.launch {
            val groups = repository.availableGroups()
            if (_state.value.isDemo != demo) return@launch
            _state.update { it.copy(groups = groups.distinct()) }
        }
    }

    fun selectDate(date: LocalDate) {
        if (date == _state.value.selectedDate) return
        _state.update {
            it.copy(
                selectedDate = date,
                day = null,
                week = null,
                dayError = null,
                weekError = null,
                dayUpdatedAt = null,
                weekUpdatedAt = null,
                dayLoading = it.viewMode == ScheduleViewMode.DAY,
                weekLoading = it.viewMode == ScheduleViewMode.WEEK,
                dayRefreshing = false,
                weekRefreshing = false,
            )
        }
        if (_state.value.viewMode == ScheduleViewMode.WEEK) loadWeek(false) else loadDay(false)
    }

    fun previousDay() = selectDate(_state.value.selectedDate.minusDays(1))

    fun nextDay() = selectDate(_state.value.selectedDate.plusDays(1))

    fun today() = selectDate(CollegeTime.now().toLocalDate())

    fun setViewMode(mode: ScheduleViewMode) {
        if (mode == _state.value.viewMode) return
        _state.update { it.copy(viewMode = mode) }
        if (mode == ScheduleViewMode.WEEK) {
            if (_state.value.week == null) {
                _state.update { it.copy(weekLoading = true, weekError = null) }
                loadWeek(false)
            }
        } else if (_state.value.day == null) {
            _state.update { it.copy(dayLoading = true, dayError = null) }
            loadDay(false)
        }
    }

    fun refresh() {
        if (_state.value.viewMode == ScheduleViewMode.WEEK) loadWeek(true) else loadDay(true)
    }

    fun selectGroup(group: String) {
        val clean = group.trim()
        if (clean.isEmpty() || clean == _state.value.group) return
        viewModelScope.launch { settingsStore.selectGroup(clean) }
    }

    fun selectSubgroup(subgroup: Int) {
        val safe = subgroup.coerceIn(0, 2)
        if (safe == _state.value.subgroup) return
        viewModelScope.launch { settingsStore.setSubgroup(safe) }
    }

    fun ensureWeekLoaded() {
        val snapshot = _state.value
        if (snapshot.week == null && !snapshot.weekLoading && snapshot.group.isNotBlank()) {
            loadWeek(force = false)
        }
    }

    fun retry() = refresh()

    private fun loadDay(force: Boolean) {
        val repository = activeRepository ?: return
        val snapshot = _state.value
        if (snapshot.group.isBlank()) {
            _state.update {
                it.copy(
                    dayLoading = false,
                    dayRefreshing = false,
                    dayError = LoadFailureKind.NOT_AUTHENTICATED,
                )
            }
            return
        }
        val request = ++dayRequest
        val hasContent = snapshot.day != null
        _state.update {
            it.copy(
                dayLoading = !hasContent,
                dayRefreshing = hasContent,
                dayError = if (force && hasContent) it.dayError else null,
            )
        }
        dayLoadJob?.cancel()
        dayLoadJob = viewModelScope.launch {
            try {
                when (
                    val result = repository.loadDay(
                        group = snapshot.group,
                        date = snapshot.selectedDate,
                        subgroup = snapshot.subgroup,
                        force = force,
                    )
                ) {
                    is LoadResult.Success -> if (request == dayRequest) {
                        _state.update {
                            it.copy(
                                day = result.value,
                                dayLoading = false,
                                dayRefreshing = false,
                                dayError = null,
                                dayUpdatedAt = timeLabel(),
                            )
                        }
                    }
                    is LoadResult.Failure -> if (request == dayRequest) {
                        _state.update {
                            it.copy(
                                dayLoading = false,
                                dayRefreshing = false,
                                dayError = result.kind,
                                day = result.cached ?: it.day,
                                dayUpdatedAt = result.cached?.cacheTime ?: it.dayUpdatedAt,
                            )
                        }
                    }
                }
            } catch (error: CancellationException) {
                if (request == dayRequest) {
                    _state.update { it.copy(dayLoading = false, dayRefreshing = false) }
                }
                throw error
            }
        }
    }

    private fun loadWeek(force: Boolean) {
        val repository = activeRepository ?: return
        val snapshot = _state.value
        if (snapshot.group.isBlank()) {
            _state.update {
                it.copy(
                    weekLoading = false,
                    weekRefreshing = false,
                    weekError = LoadFailureKind.NOT_AUTHENTICATED,
                )
            }
            return
        }
        val request = ++weekRequest
        val hasContent = snapshot.week != null
        _state.update {
            it.copy(
                weekLoading = !hasContent,
                weekRefreshing = hasContent,
                weekError = if (force && hasContent) it.weekError else null,
            )
        }
        weekLoadJob?.cancel()
        weekLoadJob = viewModelScope.launch {
            try {
                when (
                    val result = repository.loadWeek(
                        group = snapshot.group,
                        date = snapshot.selectedDate,
                        subgroup = snapshot.subgroup,
                        force = force,
                    )
                ) {
                    is LoadResult.Success -> if (request == weekRequest) {
                        _state.update {
                            it.copy(
                                week = result.value,
                                weekLoading = false,
                                weekRefreshing = false,
                                weekError = null,
                                weekUpdatedAt = timeLabel(),
                            )
                        }
                    }
                    is LoadResult.Failure -> if (request == weekRequest) {
                        _state.update {
                            it.copy(
                                weekLoading = false,
                                weekRefreshing = false,
                                weekError = result.kind,
                                week = result.cachedWeek ?: it.week,
                                weekUpdatedAt = result.cachedWeek
                                    ?.days
                                    ?.firstNotNullOfOrNull { it.cacheTime }
                                    ?: it.weekUpdatedAt,
                            )
                        }
                    }
                }
            } catch (error: CancellationException) {
                if (request == weekRequest) {
                    _state.update { it.copy(weekLoading = false, weekRefreshing = false) }
                }
                throw error
            }
        }
    }
}

private fun timeLabel(): String = CollegeTime.now().format(
    DateTimeFormatter.ofPattern("HH:mm"),
)
