package ru.zifra42.app.feature.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication

class WidgetHostTest {
    @Test fun bindResizeAndChangeGroup() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as ZifraApplication
        val manager = AppWidgetManager.getInstance(app)
        val store = app.container.settingsStore
        val initial = store.settings.first()
        val host = AppWidgetHost(app, 4261)
        val id = host.allocateAppWidgetId()
        val provider = ComponentName(app, ZifraScheduleWidgetProvider::class.java)
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 144)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 144)
        }
        try {
            instrumentation.uiAutomation.adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET")
            try {
                assertTrue(manager.bindAppWidgetIdIfAllowed(id, provider, options))
            } finally {
                instrumentation.uiAutomation.dropShellPermissionIdentity()
            }
            lateinit var view: AppWidgetHostView
            instrumentation.runOnMainSync {
                host.startListening()
                view = host.createView(app, id, manager.getAppWidgetInfo(id))
            }
            fun awaitView(predicate: (AppWidgetHostView) -> Boolean) {
                repeat(80) {
                    var ok = false
                    instrumentation.runOnMainSync { ok = predicate(view) }
                    if (ok) return
                    Thread.sleep(100)
                }
                error("Widget host did not receive expected state")
            }
            store.setDemoMode(true)
            store.selectGroup("ИС-251")
            awaitView { it.findViewById<TextView>(R.id.widget_header)?.text?.contains("ИС-251") == true }
            store.selectGroup("ПИ-241")
            awaitView { it.findViewById<TextView>(R.id.widget_header)?.text?.contains("ПИ-241") == true }
            // Resize 4x3 (DAY)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 344)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 344)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 252)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 252)
            manager.updateAppWidgetOptions(id, options)
            awaitView { it.findViewById<TextView>(R.id.widget_header)?.text?.contains("ПИ-241") == true }
            // Resize 4x1 (COMPACT)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 72)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 72)
            manager.updateAppWidgetOptions(id, options)
            awaitView { it.findViewById<TextView>(R.id.widget_header) == null && it.findViewById<TextView>(R.id.widget_square_sub) == null && it.findViewById<TextView>(R.id.widget_title) != null }
            // Resize 2x2 (SQUARE)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 140)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140)
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 140)
            manager.updateAppWidgetOptions(id, options)
            awaitView { it.findViewById<TextView>(R.id.widget_square_sub) != null && it.findViewById<TextView>(R.id.widget_title) != null }
        } finally {
            host.stopListening()
            host.deleteAppWidgetId(id)
            store.selectGroup(initial.group)
            store.setSubgroup(initial.subgroup)
            store.setDemoMode(initial.demoMode)
        }
        Unit
    }
}
