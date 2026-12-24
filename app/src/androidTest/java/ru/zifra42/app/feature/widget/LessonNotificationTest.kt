package ru.zifra42.app.feature.widget

import android.app.Notification
import android.app.NotificationManager
import androidx.core.content.edit
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.notifications.OngoingLessonNotifier
import java.time.LocalDate

class LessonNotificationTest {
    @Test fun progressAndDismissal() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val manager = context.getSystemService(NotificationManager::class.java)
        val lesson = DemoData.day("ИС-251", LocalDate.of(2026, 12, 21), 0).lessons.first()
        val end = System.currentTimeMillis() + 120000
        val permission = android.Manifest.permission.POST_NOTIFICATIONS
        val grant = Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(permission) != 0
        if (grant) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, permission)
        try {
            OngoingLessonNotifier.show(context, "Демо", lesson, 48, end)
            fun posted() = manager.activeNotifications.firstOrNull { it.id == OngoingLessonNotifier.NOTIFICATION_ID }
            for (i in 0..40) {
                if (posted() != null) break
                Thread.sleep(50)
            }
            val notification = checkNotNull(posted()).notification
            assertEquals(lesson.discipline, notification.extras.getString(Notification.EXTRA_TITLE))
            assertTrue(notification.timeoutAfter in 1..120000L)
            if (Build.VERSION.SDK_INT >= 36) {
                assertTrue(notification.hasPromotableCharacteristics())
                val result = android.os.Bundle().apply {
                    putString("promotionAllowed", manager.canPostPromotedNotifications().toString())
                    putString("promoted", ((notification.flags and Notification.FLAG_PROMOTED_ONGOING) != 0).toString())
                }
                instrumentation.sendStatus(2, result)
            } else {
                assertEquals(48, notification.extras.getInt(Notification.EXTRA_PROGRESS))
            }
            if (InstrumentationRegistry.getArguments().getString("captureShade") == "true") {
                val automation = instrumentation.uiAutomation
                automation.executeShellCommand("cmd statusbar expand-notifications").close()
                try {
                    Thread.sleep(4000)
                    context.openFileOutput("lesson-preview.png", 0).use {
                        automation.takeScreenshot().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                    }
                } finally {
                    automation.executeShellCommand("cmd statusbar collapse").close()
                }
            }
            assertTrue("Notification disappeared before dismissal", posted() != null)
            notification.actions.single().actionIntent.send()
            for (i in 0..40) {
                if (posted() == null) break
                Thread.sleep(50)
            }
            assertTrue(posted() == null)
        } finally {
            OngoingLessonNotifier.cancel(context)
            context.getSharedPreferences("ongoing", 0).edit { remove("hiddenEnd") }
        }
    }
}
