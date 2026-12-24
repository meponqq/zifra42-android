package ru.zifra42.app.feature.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.R
import ru.zifra42.app.core.data.DemoData
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WidgetRenderTest {
    @Test fun remoteViewsInflateAtFourSizes() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val day = DemoData.day("ИС-251", LocalDate.of(2026, 12, 21), 0)
        val state = widgetState(day, null, day.lessons.first().startMinutes + 25)
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt()
        fun exact(dp: Int) = View.MeasureSpec.makeMeasureSpec(px(dp), View.MeasureSpec.EXACTLY)
        val sheet = Bitmap.createBitmap(px(368), px(652), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(0xFF40434A.toInt())
        instrumentation.runOnMainSync {
            var top = 12
            for ((width, height) in listOf(344 to 64, 344 to 140, 344 to 244, 154 to 144)) {
                val remote = renderWidget(context, state, "Демо   ·   ИС-251", width, height, true)
                val view = remote.apply(context, FrameLayout(context))
                view.measure(exact(width), exact(height))
                view.layout(0, 0, px(width), px(height))
                val title = view.findViewById<TextView>(R.id.widget_title)
                assertTrue(title.text.contains(state.title))
                assertEquals(View.VISIBLE, title.visibility)
                assertTrue(title.height > 0)
                if (height == 244) {
                    val room = view.findViewById<TextView>(R.id.widget_room)
                    assertTrue(room.text.isNotBlank())
                    assertEquals(0, room.layout.getEllipsisCount(0))
                }
                canvas.save()
                canvas.translate(px(12).toFloat(), px(top).toFloat())
                view.draw(canvas)
                canvas.restore()
                top += height + 12
            }
        }
        context.openFileOutput("widget-preview.png", 0).use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
