package ru.zifra42.app.feature.eios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.auth.AuthRepository
import ru.zifra42.app.core.data.EiosLoadResult
import ru.zifra42.app.core.data.EiosRepository
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.security.AuthSession

data class EiosUiState(
    val snapshot: EiosSnapshot? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val deadlinesLoading: Boolean = false,
    val roomsLoading: Boolean = false,
    val coursesLoading: Boolean = false,
    val chatLoading: Boolean = false,
) {
    val tasksLoading: Boolean get() = deadlinesLoading || roomsLoading
    val anyLoading: Boolean get() = loading || deadlinesLoading || roomsLoading || coursesLoading || chatLoading
}

private data class EiosSessionKey(
    val useRealData: Boolean,
    val tokenKey: String?,
)

/**
 * Owns EIOS loading lifecycle in [viewModelScope] so switching root tabs
 * does not cancel in-flight secondary fetches over the phone tunnel.
 */
class EiosViewModel internal constructor(
    settingsFlow: Flow<UserSettings>,
    authFlow: Flow<AuthSession>,
    private val loadGrades: suspend (Boolean) -> EiosLoadResult,
    private val loadDeadlines: suspend () -> EiosSnapshot?,
    private val loadRooms: suspend () -> EiosSnapshot?,
    private val loadCourses: suspend () -> EiosSnapshot?,
    private val loadChatThreads: suspend (Boolean) -> EiosSnapshot?,
    private val cachedSnapshot: () -> EiosSnapshot?,
    private val demoAllowed: Boolean = BuildConfig.DEBUG,
    private val stageStaggerMs: Long = 200L,
) : ViewModel() {
    constructor(
        settingsStore: SettingsStore,
        authRepository: AuthRepository,
        eiosRepository: EiosRepository,
        demoAllowed: Boolean = BuildConfig.DEBUG,
    ) : this(
        settingsFlow = settingsStore.settings,
        authFlow = authRepository.session,
        loadGrades = { force -> eiosRepository.loadGradesStage(force = force) },
        loadDeadlines = { eiosRepository.loadDeadlinesStage() },
        loadRooms = { eiosRepository.loadRoomsStage() },
        loadCourses = { eiosRepository.loadCoursesStage() },
        loadChatThreads = { sync -> eiosRepository.loadChatThreadsStage(sync = sync) },
        cachedSnapshot = { eiosRepository.cachedSnapshotOrNull() },
        demoAllowed = demoAllowed,
    )

    private val _state = MutableStateFlow(EiosUiState())
    val state: StateFlow<EiosUiState> = _state.asStateFlow()

    private var activeUseRealData: Boolean = false
    private var sessionGeneration: Long = 0L
    private var allJob: Job? = null
    private var deadlinesJob: Job? = null
    private var roomsJob: Job? = null
    private var coursesJob: Job? = null
    private var chatJob: Job? = null

    init {
        viewModelScope.launch {
            combine(settingsFlow, authFlow) { settings, session ->
                val useReal = !(demoAllowed && settings.demoMode) &&
                    session.isAuthenticated &&
                    !session.accessToken.isNullOrBlank()
                EiosSessionKey(
                    useRealData = useReal,
                    tokenKey = if (useReal) session.accessToken else null,
                )
            }
                .distinctUntilChanged()
                .collectLatest { key ->
                    sessionGeneration += 1L
                    cancelAllJobs()
                    activeUseRealData = key.useRealData
                    _state.value = EiosUiState()
                    if (key.useRealData) {
                        startLoadAll(force = false, generation = sessionGeneration)
                    }
                }
        }
    }

    fun refreshAll() {
        if (!activeUseRealData || _state.value.anyLoading) return
        startLoadAll(force = true, generation = sessionGeneration)
    }

    fun retryDeadlines() {
        if (!activeUseRealData || _state.value.deadlinesLoading || _state.value.snapshot?.linked != true) return
        val generation = sessionGeneration
        deadlinesJob?.cancel()
        _state.update { it.copy(deadlinesLoading = true) }
        deadlinesJob = viewModelScope.launch {
            try {
                val updated = loadDeadlines()
                if (generation != sessionGeneration) return@launch
                _state.update { current ->
                    current.copy(
                        snapshot = updated ?: current.snapshot,
                        deadlinesLoading = false,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                if (generation == sessionGeneration) {
                    _state.update { it.copy(deadlinesLoading = false) }
                }
            }
        }
    }

    fun retryRooms() {
        if (!activeUseRealData || _state.value.roomsLoading || _state.value.snapshot?.linked != true) return
        val generation = sessionGeneration
        roomsJob?.cancel()
        _state.update { it.copy(roomsLoading = true) }
        roomsJob = viewModelScope.launch {
            try {
                val updated = loadRooms()
                if (generation != sessionGeneration) return@launch
                _state.update { current ->
                    current.copy(
                        snapshot = updated ?: current.snapshot,
                        roomsLoading = false,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                if (generation == sessionGeneration) {
                    _state.update { it.copy(roomsLoading = false) }
                }
            }
        }
    }

    fun retryCourses() {
        if (!activeUseRealData || _state.value.coursesLoading || _state.value.snapshot?.linked != true) return
        val generation = sessionGeneration
        coursesJob?.cancel()
        _state.update { it.copy(coursesLoading = true) }
        coursesJob = viewModelScope.launch {
            try {
                val updated = loadCourses()
                if (generation != sessionGeneration) return@launch
                _state.update { current ->
                    current.copy(
                        snapshot = updated ?: current.snapshot,
                        coursesLoading = false,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                if (generation == sessionGeneration) {
                    _state.update { it.copy(coursesLoading = false) }
                }
            }
        }
    }

    fun refreshChat(sync: Boolean = true) {
        if (!activeUseRealData || _state.value.chatLoading || _state.value.snapshot?.linked != true) return
        val generation = sessionGeneration
        chatJob?.cancel()
        _state.update { it.copy(chatLoading = true) }
        chatJob = viewModelScope.launch {
            try {
                val updated = loadChatThreads(sync)
                if (generation != sessionGeneration) return@launch
                _state.update { current ->
                    current.copy(
                        snapshot = updated ?: current.snapshot,
                        chatLoading = false,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                if (generation == sessionGeneration) {
                    _state.update { it.copy(chatLoading = false) }
                }
            }
        }
    }

    private fun startLoadAll(force: Boolean, generation: Long) {
        cancelAllJobs()
        val seed = _state.value.snapshot ?: cachedSnapshot()
        _state.value = EiosUiState(
            snapshot = seed,
            loading = seed == null,
            error = null,
            deadlinesLoading = true,
            roomsLoading = true,
            coursesLoading = true,
            chatLoading = true,
        )
        allJob = viewModelScope.launch {
            val result = try {
                loadGrades(force)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                EiosLoadResult.Error("Не удалось обработать данные ЭИОС.")
            }
            if (generation != sessionGeneration) return@launch
            when (result) {
                is EiosLoadResult.Success -> {
                    _state.update {
                        it.copy(
                            snapshot = result.snapshot,
                            loading = false,
                            error = null,
                        )
                    }
                    if (!result.snapshot.linked) {
                        _state.update {
                            it.copy(
                                deadlinesLoading = false,
                                roomsLoading = false,
                                coursesLoading = false,
                                chatLoading = false,
                            )
                        }
                        return@launch
                    }
                }
                EiosLoadResult.NotAuthenticated -> {
                    _state.value = EiosUiState(
                        snapshot = null,
                        loading = false,
                        error = "Сессия истекла. Войдите снова.",
                    )
                    return@launch
                }
                is EiosLoadResult.Error -> {
                    _state.update {
                        it.copy(
                            loading = false,
                            error = result.message,
                            deadlinesLoading = false,
                            roomsLoading = false,
                            coursesLoading = false,
                            chatLoading = false,
                        )
                    }
                    return@launch
                }
            }

            // Launch secondary stages independently so a slow/503 endpoint never blocks sibling tabs.
            deadlinesJob = viewModelScope.launch {
                try {
                    val updated = loadDeadlines()
                    if (generation != sessionGeneration) return@launch
                    _state.update { current ->
                        current.copy(
                            snapshot = updated ?: current.snapshot,
                            deadlinesLoading = false,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Throwable) {
                    if (generation == sessionGeneration) {
                        _state.update { it.copy(deadlinesLoading = false) }
                    }
                }
            }
            roomsJob = viewModelScope.launch {
                try {
                    val updated = loadRooms()
                    if (generation != sessionGeneration) return@launch
                    _state.update { current ->
                        current.copy(
                            snapshot = updated ?: current.snapshot,
                            roomsLoading = false,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Throwable) {
                    if (generation == sessionGeneration) {
                        _state.update { it.copy(roomsLoading = false) }
                    }
                }
            }
            coursesJob = viewModelScope.launch {
                try {
                    if (stageStaggerMs > 0L) delay(stageStaggerMs)
                    if (generation != sessionGeneration) return@launch
                    val updated = loadCourses()
                    if (generation != sessionGeneration) return@launch
                    _state.update { current ->
                        current.copy(
                            snapshot = updated ?: current.snapshot,
                            coursesLoading = false,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Throwable) {
                    if (generation == sessionGeneration) {
                        _state.update { it.copy(coursesLoading = false) }
                    }
                }
            }
            chatJob = viewModelScope.launch {
                try {
                    if (stageStaggerMs > 0L) delay(stageStaggerMs * 2L)
                    if (generation != sessionGeneration) return@launch
                    val updated = loadChatThreads(force)
                    if (generation != sessionGeneration) return@launch
                    _state.update { current ->
                        current.copy(
                            snapshot = updated ?: current.snapshot,
                            chatLoading = false,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Throwable) {
                    if (generation == sessionGeneration) {
                        _state.update { it.copy(chatLoading = false) }
                    }
                }
            }
        }
    }

    private fun cancelAllJobs() {
        allJob?.cancel()
        allJob = null
        deadlinesJob?.cancel()
        deadlinesJob = null
        roomsJob?.cancel()
        roomsJob = null
        coursesJob?.cancel()
        coursesJob = null
        chatJob?.cancel()
        chatJob = null
    }
}
