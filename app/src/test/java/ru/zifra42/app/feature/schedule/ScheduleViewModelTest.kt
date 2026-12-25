package ru.zifra42.app.feature.schedule

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.data.LoadFailureKind
import ru.zifra42.app.core.data.LoadResult
import ru.zifra42.app.core.data.ScheduleRepository
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleWeek
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.security.AuthSession
import java.time.LocalDate
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModelTest {
    // These artificial requests may deliver a response after cancellation. That
    // makes the generation checks exercise the stale-result race deterministically.
    private class DeferredRepository : ScheduleRepository {
        data class DayRequest(
            val group: String, val date: LocalDate, val subgroup: Int,
            val continuation: Continuation<LoadResult<ScheduleDay>>,
        ) {
            fun complete() = continuation.resume(LoadResult.Success(DemoData.day(group, date, subgroup)))
            fun fail(kind: LoadFailureKind) = continuation.resume(LoadResult.Failure(kind))
        }

        data class WeekRequest(
            val group: String, val date: LocalDate, val subgroup: Int,
            val continuation: Continuation<LoadResult<ScheduleWeek>>,
        ) {
            fun complete() = continuation.resume(LoadResult.Success(DemoData.week(group, date, subgroup)))
            fun fail(kind: LoadFailureKind) = continuation.resume(LoadResult.Failure(kind))
        }

        val days = mutableListOf<DayRequest>()
        val weeks = mutableListOf<WeekRequest>()
        val groups = mutableListOf<Continuation<List<String>>>()

        override suspend fun availableGroups(): List<String> = suspendCoroutine { groups += it }

        override suspend fun loadDay(group: String, date: LocalDate, subgroup: Int, force: Boolean): LoadResult<ScheduleDay> =
            suspendCoroutine { days += DayRequest(group, date, subgroup, it) }

        override suspend fun loadWeek(group: String, date: LocalDate, subgroup: Int, force: Boolean): LoadResult<ScheduleWeek> =
            suspendCoroutine { weeks += WeekRequest(group, date, subgroup, it) }
    }

    private fun create(
        repository: DeferredRepository,
        settings: MutableStateFlow<UserSettings> = MutableStateFlow(UserSettings(group = "ИС-251")),
        auth: MutableStateFlow<AuthSession> = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "fixture-A")),
    ): ScheduleViewModel = ScheduleViewModel(
        settingsFlow = settings,
        authFlow = auth,
        demoRepository = repository,
        remoteRepository = repository,
        writeGroup = { settings.value = settings.value.copy(group = it) },
        writeSubgroup = { settings.value = settings.value.copy(subgroup = it) },
    )

    @Test
    fun `old week cannot populate a new date selected in day mode`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = DeferredRepository()
        val model = create(repository)
        try {
            runCurrent()
            repository.days.single().complete()
            repository.groups.single().resume(listOf("ИС-251"))
            runCurrent()

            model.setViewMode(ScheduleViewMode.WEEK)
            runCurrent()
            val oldWeek = repository.weeks.single()
            model.setViewMode(ScheduleViewMode.DAY)
            val newDate = oldWeek.date.plusWeeks(1)
            model.selectDate(newDate)
            runCurrent()
            repository.days.last().complete()
            oldWeek.complete()
            runCurrent()

            assertNull(model.state.value.week)
            model.setViewMode(ScheduleViewMode.WEEK)
            runCurrent()
            assertEquals(2, repository.weeks.size)
            repository.weeks.last().complete()
            runCurrent()
            assertEquals(CollegeTime.weekStart(newDate), model.state.value.week?.monday)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `old day cannot populate a new week selected in week mode`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = DeferredRepository()
        val model = create(repository)
        try {
            runCurrent()
            repository.groups.single().resume(listOf("ИС-251"))
            val oldDay = repository.days.single()
            model.setViewMode(ScheduleViewMode.WEEK)
            runCurrent()
            repository.weeks.single().complete()
            runCurrent()

            val newDate = oldDay.date.plusWeeks(1)
            model.selectDate(newDate)
            runCurrent()
            repository.weeks.last().complete()
            oldDay.complete()
            runCurrent()
            assertNull(model.state.value.day)

            model.setViewMode(ScheduleViewMode.DAY)
            runCurrent()
            assertEquals(2, repository.days.size)
            repository.days.last().complete()
            runCurrent()
            assertEquals(newDate, model.state.value.day?.date)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `switching accounts discards delayed group catalogue and honours locked group immediately`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = DeferredRepository()
        val settings = MutableStateFlow(UserSettings(group = "ИС-251"))
        val auth = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "fixture-A"))
        val model = create(repository, settings, auth)
        try {
            runCurrent()
            val firstGroups = repository.groups.single()
            val firstDay = repository.days.single()
            auth.value = AuthSession(isAuthenticated = true, accessToken = "fixture-B")
            runCurrent()
            repository.groups.last().resume(listOf("ИС-251"))
            repository.days.last().complete()
            runCurrent()
            assertEquals(listOf("ИС-251"), model.state.value.groups)

            // DataStore still contains A's group while C's session becomes active.
            auth.value = AuthSession(isAuthenticated = true, accessToken = "fixture-C", group = "ПИ-241", groupLocked = true)
            runCurrent()
            assertEquals("ПИ-241", model.state.value.group)
            assertEquals(emptyList<String>(), model.state.value.groups)
            assertNull(model.state.value.day)
            assertEquals("ПИ-241", repository.days.last().group)
            repository.groups.last().resume(listOf("ПИ-241"))
            repository.days.last().complete()
            firstGroups.resume(listOf("ЭК-251"))
            firstDay.complete()
            runCurrent()
            assertEquals(listOf("ПИ-241"), model.state.value.groups)
            assertEquals("ПИ-241", model.state.value.day?.group)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `explicit access failures remove visible day and week while transient errors preserve content`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = DeferredRepository()
        val model = create(repository)
        try {
            runCurrent()
            repository.groups.single().resume(listOf("ИС-251"))
            repository.days.last().complete()
            runCurrent()

            val failures = listOf(
                LoadFailureKind.NOT_AUTHENTICATED,
                LoadFailureKind.EIOS_REQUIRED,
                LoadFailureKind.GROUP_FORBIDDEN,
                LoadFailureKind.ACCESS_DENIED,
            )
            for (kind in failures) {
                model.refresh()
                runCurrent()
                repository.days.last().fail(kind)
                runCurrent()
                assertNull("day $kind", model.state.value.day)
                assertNull(model.state.value.dayUpdatedAt)
                model.refresh()
                runCurrent()
                repository.days.last().complete()
                runCurrent()
            }
            model.refresh()
            runCurrent()
            repository.days.last().fail(LoadFailureKind.EDGE_CHECK_REQUIRED)
            runCurrent()
            assertNotNull(model.state.value.day)

            model.setViewMode(ScheduleViewMode.WEEK)
            runCurrent()
            repository.weeks.last().complete()
            runCurrent()
            for (kind in failures) {
                model.refresh()
                runCurrent()
                repository.weeks.last().fail(kind)
                runCurrent()
                assertNull("week $kind", model.state.value.week)
                assertNull(model.state.value.weekUpdatedAt)
                assertNull(model.state.value.day)
                assertNull(model.state.value.dayUpdatedAt)
                model.refresh()
                runCurrent()
                repository.weeks.last().complete()
                runCurrent()
            }
            model.refresh()
            runCurrent()
            repository.weeks.last().fail(LoadFailureKind.NETWORK)
            runCurrent()
            assertNotNull(model.state.value.week)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `authenticated user cannot change group and hasSubgroups detects split lessons`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = DeferredRepository()
        val settings = MutableStateFlow(UserSettings(group = "ИИ-251"))
        val auth = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "fixture-A", group = "ИИ-251"))
        val model = create(repository, settings, auth)
        try {
            runCurrent()
            repository.selectGroupCheck(model, "ПИ-241")
            runCurrent()
            assertEquals("ИИ-251", settings.value.group)
            assertEquals("ИИ-251", model.state.value.group)
            repository.groups.single().resume(listOf("ИИ-251"))
            val dayReq = repository.days.single()
            dayReq.continuation.resume(
                LoadResult.Success(
                    DemoData.day("ИИ-251", dayReq.date, 0).copy(
                        lessons = listOf(
                            DemoData.day("ИИ-251", dayReq.date, 0).lessons.first().copy(subgroup = 0),
                        ),
                    ),
                ),
            )
            runCurrent()
            assertEquals(false, model.state.value.hasSubgroups)

            model.setViewMode(ScheduleViewMode.WEEK)
            runCurrent()
            val weekReq = repository.weeks.single()
            val baseWeek = DemoData.week("ИИ-251", weekReq.date, 0)
            val splitLesson = baseWeek.days.first().lessons.first().copy(subgroup = 1)
            val updatedDays = baseWeek.days.mapIndexed { idx, d ->
                if (idx == 0) d.copy(lessons = listOf(splitLesson)) else d.copy(lessons = emptyList())
            }
            weekReq.continuation.resume(LoadResult.Success(baseWeek.copy(days = updatedDays)))
            runCurrent()
            assertEquals(true, model.state.value.hasSubgroups)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    private fun DeferredRepository.selectGroupCheck(model: ScheduleViewModel, next: String) {
        model.selectGroup(next)
    }
}
