package ru.zifra42.app.feature.eios

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.EiosLoadResult
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.security.AuthSession

@OptIn(ExperimentalCoroutinesApi::class)
class EiosViewModelTest {
    private fun linkedSnapshot(
        gpa: String = "4.50",
        tasksAvailable: Boolean = true,
        roomsAvailable: Boolean = true,
        coursesAvailable: Boolean = true,
        chatAvailable: Boolean = true,
    ) = EiosSnapshot(
        linked = true,
        gpa = gpa,
        tasksAvailable = tasksAvailable,
        roomsAvailable = roomsAvailable,
        coursesAvailable = coursesAvailable,
        chatAvailable = chatAvailable,
    )

    @Test
    fun gradesRenderImmediatelyWhileSecondaryStagesCompleteIndependently() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val deadlines = CompletableDeferred<EiosSnapshot?>()
        val rooms = CompletableDeferred<EiosSnapshot?>()
        val courses = CompletableDeferred<EiosSnapshot?>()
        val chat = CompletableDeferred<EiosSnapshot?>()
        val settings = MutableStateFlow(UserSettings(demoMode = false))
        val auth = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "tok-a"))

        val vm = EiosViewModel(
            settingsFlow = settings,
            authFlow = auth,
            loadGrades = { EiosLoadResult.Success(linkedSnapshot(gpa = "4.75")) },
            loadDeadlines = { deadlines.await() },
            loadRooms = { rooms.await() },
            loadCourses = { courses.await() },
            loadChatThreads = { chat.await() },
            cachedSnapshot = { null },
            demoAllowed = true,
            stageStaggerMs = 0L,
        )
        try {
            runCurrent()
            val afterGrades = vm.state.value
            assertFalse(afterGrades.loading)
            assertEquals("4.75", afterGrades.snapshot?.gpa)
            assertTrue(afterGrades.deadlinesLoading)
            assertTrue(afterGrades.roomsLoading)
            assertTrue(afterGrades.coursesLoading)
            assertTrue(afterGrades.chatLoading)

            courses.complete(linkedSnapshot(gpa = "4.75", coursesAvailable = true))
            runCurrent()
            assertFalse(vm.state.value.coursesLoading)
            assertTrue(vm.state.value.deadlinesLoading)
            assertTrue(vm.state.value.roomsLoading)
            assertTrue(vm.state.value.chatLoading)

            deadlines.complete(linkedSnapshot(gpa = "4.75", tasksAvailable = false))
            rooms.complete(linkedSnapshot(gpa = "4.75", roomsAvailable = true))
            chat.complete(linkedSnapshot(gpa = "4.75", chatAvailable = true))
            runCurrent()
            assertFalse(vm.state.value.anyLoading)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun retryDeadlinesAndCoursesOnlyInvokeTheirOwnEndpoint() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var gradesCalls = 0
        var deadlinesCalls = 0
        var roomsCalls = 0
        var coursesCalls = 0
        var chatCalls = 0
        val settings = MutableStateFlow(UserSettings(demoMode = false))
        val auth = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "tok-a"))

        val vm = EiosViewModel(
            settingsFlow = settings,
            authFlow = auth,
            loadGrades = { gradesCalls++; EiosLoadResult.Success(linkedSnapshot()) },
            loadDeadlines = { deadlinesCalls++; linkedSnapshot(tasksAvailable = deadlinesCalls >= 2) },
            loadRooms = { roomsCalls++; linkedSnapshot() },
            loadCourses = { coursesCalls++; linkedSnapshot(coursesAvailable = coursesCalls >= 2) },
            loadChatThreads = { chatCalls++; linkedSnapshot() },
            cachedSnapshot = { null },
            demoAllowed = true,
            stageStaggerMs = 0L,
        )
        try {
            runCurrent()
            assertEquals(1, gradesCalls)
            assertEquals(1, deadlinesCalls)
            assertEquals(1, roomsCalls)
            assertEquals(1, coursesCalls)
            assertEquals(1, chatCalls)

            vm.retryDeadlines()
            runCurrent()
            assertEquals(1, gradesCalls)
            assertEquals(2, deadlinesCalls)
            assertEquals(1, roomsCalls)
            assertEquals(1, coursesCalls)
            assertEquals(1, chatCalls)
            assertTrue(vm.state.value.snapshot?.tasksAvailable == true)

            vm.retryCourses()
            runCurrent()
            assertEquals(1, gradesCalls)
            assertEquals(2, deadlinesCalls)
            assertEquals(1, roomsCalls)
            assertEquals(2, coursesCalls)
            assertEquals(1, chatCalls)
            assertTrue(vm.state.value.snapshot?.coursesAvailable == true)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun refreshChatRunsIndependentlyWhileDeadlinesLoading() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val deadlines = CompletableDeferred<EiosSnapshot?>()
        var chatCalls = 0
        val settings = MutableStateFlow(UserSettings(demoMode = false))
        val auth = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "tok-a"))

        val vm = EiosViewModel(
            settingsFlow = settings,
            authFlow = auth,
            loadGrades = { EiosLoadResult.Success(linkedSnapshot()) },
            loadDeadlines = { deadlines.await() },
            loadRooms = { linkedSnapshot() },
            loadCourses = { linkedSnapshot() },
            loadChatThreads = { chatCalls++; linkedSnapshot(chatAvailable = true) },
            cachedSnapshot = { null },
            demoAllowed = true,
            stageStaggerMs = 0L,
        )
        try {
            runCurrent()
            assertTrue(vm.state.value.deadlinesLoading)
            assertFalse(vm.state.value.chatLoading)
            assertEquals(1, chatCalls)

            vm.refreshChat(sync = true)
            runCurrent()
            assertEquals(2, chatCalls)
            assertTrue(vm.state.value.deadlinesLoading)
            assertFalse(vm.state.value.chatLoading)

            deadlines.complete(linkedSnapshot())
            runCurrent()
            assertFalse(vm.state.value.deadlinesLoading)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun logoutOrAccountSwitchCancelsInFlightStagesAndClearsState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val oldDeadlines = CompletableDeferred<EiosSnapshot?>()
        var gradesCalls = 0
        val settings = MutableStateFlow(UserSettings(demoMode = false))
        val auth = MutableStateFlow(AuthSession(isAuthenticated = true, accessToken = "tok-a"))

        val vm = EiosViewModel(
            settingsFlow = settings,
            authFlow = auth,
            loadGrades = {
                gradesCalls++
                if (gradesCalls == 1) EiosLoadResult.Success(linkedSnapshot(gpa = "4.10"))
                else EiosLoadResult.Success(linkedSnapshot(gpa = "4.95"))
            },
            loadDeadlines = {
                if (gradesCalls == 1) oldDeadlines.await() else linkedSnapshot(gpa = "4.95")
            },
            loadRooms = { linkedSnapshot(gpa = if (gradesCalls == 1) "4.10" else "4.95") },
            loadCourses = { linkedSnapshot(gpa = if (gradesCalls == 1) "4.10" else "4.95") },
            loadChatThreads = { linkedSnapshot(gpa = if (gradesCalls == 1) "4.10" else "4.95") },
            cachedSnapshot = { null },
            demoAllowed = true,
            stageStaggerMs = 0L,
        )
        try {
            runCurrent()
            assertEquals("4.10", vm.state.value.snapshot?.gpa)
            assertTrue(vm.state.value.deadlinesLoading)

            auth.value = AuthSession(isAuthenticated = false, accessToken = null)
            runCurrent()
            assertNull(vm.state.value.snapshot)
            assertFalse(vm.state.value.anyLoading)

            auth.value = AuthSession(isAuthenticated = true, accessToken = "tok-b")
            oldDeadlines.complete(linkedSnapshot(gpa = "4.10"))
            runCurrent()
            assertEquals("4.95", vm.state.value.snapshot?.gpa)
            assertFalse(vm.state.value.anyLoading)
        } finally {
            vm.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}
