package ru.zifra42.app.feature.widget

import android.content.res.Configuration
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
        val state = widgetState(day, null, day.lessons.first().startMinutes + 28)
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt()
        fun exact(dp: Int) = View.MeasureSpec.makeMeasureSpec(px(dp), View.MeasureSpec.EXACTLY)

        val specs = listOf(
            Triple("widget-4x1.png", 344, 72),
            Triple("widget-4x2.png", 344, 156),
            Triple("widget-4x3.png", 344, 252),
            Triple("widget-2x2.png", 156, 156),
        )
        val sheet = Bitmap.createBitmap(px(368), px(688), Bitmap.Config.ARGB_8888)
        val sheetCanvas = Canvas(sheet)
        sheetCanvas.drawColor(0xFF0A0A0D.toInt())

        instrumentation.runOnMainSync {
            var top = 12
            for ((fileName, width, height) in specs) {
                val remote = renderWidget(context, state, "ИС-251", width, height, true)
                val view = remote.apply(context, FrameLayout(context))
                view.measure(exact(width), exact(height))
                view.layout(0, 0, px(width), px(height))
                val title = view.findViewById<TextView>(R.id.widget_title)
                assertTrue(title.text.contains(state.title))
                assertEquals(View.VISIBLE, title.visibility)
                assertTrue(title.height > 0)
                if (height == 252) {
                    val room = view.findViewById<TextView>(R.id.widget_room)
                    assertTrue(room.text.isNotBlank())
                    assertEquals(0, room.layout.getEllipsisCount(0))
                }
                // Save individual transparent-bordered high-res widget PNG
                val single = Bitmap.createBitmap(px(width), px(height), Bitmap.Config.ARGB_8888)
                val singleCanvas = Canvas(single)
                view.draw(singleCanvas)
                context.openFileOutput(fileName, 0).use { single.compress(Bitmap.CompressFormat.PNG, 100, it) }

                // Composite onto the 4-size comparison sheet
                sheetCanvas.save()
                sheetCanvas.translate(px(12).toFloat(), px(top).toFloat())
                view.draw(sheetCanvas)
                sheetCanvas.restore()
                top += height + 12
            }
        }
        context.openFileOutput("widget-preview.png", 0).use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun renderAllSevenWidgetStatesAndFontScaling() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val date = LocalDate.of(2026, 12, 21)
        val day = DemoData.day("ИС-251", date, 0)
        val tomorrow = DemoData.day("ИС-251", date.plusDays(1), 0)
        val first = day.lessons.first()
        val density = context.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).toInt()
        fun exact(dp: Int) = View.MeasureSpec.makeMeasureSpec(px(dp), View.MeasureSpec.EXACTLY)

        val states = listOf(
            "ИС-251" to widgetState(day, tomorrow, first.startMinutes + 25),
            "ИС-251" to widgetState(day, tomorrow, first.startMinutes - 20),
            "ИС-251" to widgetState(day, tomorrow, first.endMinutes + 2),
            "ИС-251" to widgetState(day, tomorrow, day.lessons.last().endMinutes + 10),
            "ИС-251" to widgetState(day.copy(lessons = emptyList()), tomorrow, 600),
            "ИС-251 · Офлайн" to widgetState(null, null, 600),
            "Ц42" to WidgetState("Расписание скрыто", "Откройте приложение", phase = WidgetPhase.PRIVACY),
        )

        val w = 344
        val h = 144
        val gap = 10
        val sheet = Bitmap.createBitmap(px(w + 24), px((h + gap) * states.size + 14), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(0xFF0A0A0D.toInt())

        instrumentation.runOnMainSync {
            var top = 12
            for ((header, state) in states) {
                val remote = renderWidget(context, state, header, w, h, demo = true)
                val view = remote.apply(context, FrameLayout(context))
                view.measure(exact(w), exact(h))
                view.layout(0, 0, px(w), px(h))
                val title = view.findViewById<TextView>(R.id.widget_title)
                assertEquals(View.VISIBLE, title.visibility)
                assertTrue(title.height > 0)
                if (state.phase == WidgetPhase.PRIVACY) {
                    val headerText = view.findViewById<TextView>(R.id.widget_header).text.toString()
                    assertTrue(!headerText.contains("ИС-251"))
                    assertEquals(View.GONE, view.findViewById<View>(R.id.widget_place).visibility)
                    assertEquals(View.GONE, view.findViewById<View>(R.id.widget_rows).visibility)
                    assertEquals(View.GONE, view.findViewById<View>(R.id.widget_refresh).visibility)
                }
                canvas.save()
                canvas.translate(px(12).toFloat(), px(top).toFloat())
                view.draw(canvas)
                canvas.restore()
                top += h + gap
            }

            // Verify fontScale = 1.3f inflates cleanly across all 4 layouts
            val scaledConfig = Configuration(context.resources.configuration).apply { fontScale = 1.3f }
            val scaledContext = context.createConfigurationContext(scaledConfig)
            val activeState = widgetState(day, tomorrow, first.startMinutes + 25)
            for ((sw, sh) in listOf(344 to 72, 344 to 156, 344 to 252, 156 to 156)) {
                val scaledView = renderWidget(scaledContext, activeState, "ИС-251", sw, sh, true)
                    .apply(scaledContext, FrameLayout(scaledContext))
                scaledView.measure(exact(sw), exact(sh))
                scaledView.layout(0, 0, px(sw), px(sh))
                assertTrue(scaledView.findViewById<TextView>(R.id.widget_title).height > 0)
            }
        }
        context.openFileOutput("widget-states.png", 0).use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }

        // Render all 5 widget themes side-by-side vertically (4x2 live active state)
        val activeThemeState = widgetState(day, tomorrow, first.startMinutes + 25)
        val themeSheet = Bitmap.createBitmap(px(w + 24), px((h + gap) * WidgetTheme.entries.size + 14), Bitmap.Config.ARGB_8888)
        val themeCanvas = Canvas(themeSheet)
        val bgPaint = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, themeSheet.width.toFloat(), themeSheet.height.toFloat(),
                intArrayOf(0xFF1D3557.toInt(), 0xFF457B9D.toInt(), 0xFFE07A5F.toInt(), 0xFF282B3A.toInt()),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        themeCanvas.drawRect(0f, 0f, themeSheet.width.toFloat(), themeSheet.height.toFloat(), bgPaint)
        val graphiteTokens = ru.zifra42.app.core.designsystem.ZifraColors.tokens(
            ru.zifra42.app.core.model.ZifraPalette.GRAPHITE,
            ru.zifra42.app.core.model.ThemeMode.DARK,
            false,
        )
        instrumentation.runOnMainSync {
            var top = 12
            for (widgetTheme in WidgetTheme.entries) {
                val remote = renderWidget(
                    context = context,
                    state = activeThemeState,
                    header = "ИС-251 · ${widgetTheme.title}",
                    width = w,
                    height = h,
                    demo = true,
                    theme = widgetTheme,
                    appTokens = graphiteTokens,
                )
                val view = remote.apply(context, FrameLayout(context))
                view.measure(exact(w), exact(h))
                view.layout(0, 0, px(w), px(h))
                themeCanvas.save()
                themeCanvas.translate(px(12).toFloat(), px(top).toFloat())
                view.draw(themeCanvas)
                themeCanvas.restore()
                top += h + gap
            }
        }
        context.openFileOutput("widget-themes.png", 0).use { themeSheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
