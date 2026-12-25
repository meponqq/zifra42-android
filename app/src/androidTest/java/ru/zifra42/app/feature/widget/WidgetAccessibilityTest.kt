package ru.zifra42.app.feature.widget

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.R
import ru.zifra42.app.core.data.DemoData
import java.time.LocalDate
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class WidgetAccessibilityTest {
    @Test
    fun smallTextMeetsContrastOnActualSurfacesIncludingWhiteWallpaper() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        try {
            for (theme in listOf(WidgetTheme.DARK, WidgetTheme.MONO, WidgetTheme.TRANSPARENT)) {
                val palette = resolveWidgetPalette(ctx, theme)
                // White wallpaper is the least favourable case for this dark translucent scrim.
                bitmap.eraseColor(Color.WHITE)
                val drawable = ctx.getDrawable(palette.backgroundRes)!!
                drawable.setBounds(0, 0, 96, 96)
                drawable.draw(Canvas(bitmap))
                val surface = bitmap.getPixel(48, 48)
                for (foreground in listOf(palette.textMuted, palette.textSecondary, palette.textPrimary)) {
                    val contrast = ColorUtils.calculateContrast(foreground, surface)
                    assertTrue("$theme text contrast is $contrast", contrast >= 4.5)
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun liveAndDayHaveUnclippedIndependentRefreshTargets_compactAndSquareRemainSingleAction() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = instrumentation.targetContext
        val day = DemoData.day("ИС-251", LocalDate.of(2026, 12, 21), 0)
        val state = widgetState(day, null, day.lessons.first().startMinutes + 20)
        instrumentation.runOnMainSync {
            for (scale in listOf(1f, 1.3f)) {
                val ctx = base.createConfigurationContext(Configuration(base.resources.configuration).apply { fontScale = scale })
                val density = ctx.resources.displayMetrics.density
                fun px(dp: Int) = (dp * density).roundToInt()
                for ((w, h) in listOf(344 to 72, 156 to 156, 236 to 118, 344 to 144, 344 to 156, 344 to 252)) {
                    val desc = "host ${w}x$h, font $scale"
                    val host = FrameLayout(ctx)
                    val view = renderWidget(ctx, state, "ИС-251", w, h, demo = true).apply(ctx, host)
                    host.addView(view)
                    host.measure(View.MeasureSpec.makeMeasureSpec(px(w), View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(px(h), View.MeasureSpec.EXACTLY))
                    host.layout(0, 0, px(w), px(h))
                    assertTrue("$desc schedule link", view.hasOnClickListeners())
                    val title = view.findViewById<TextView>(R.id.widget_title)
                    val titleBounds = Rect()
                    assertTrue("$desc title visible", title.getGlobalVisibleRect(titleBounds))
                    assertEquals("$desc title not clipped vertically", title.height, titleBounds.height())
                    val available = (h / scale).toInt()
                    val size = widgetSize((w / scale).toInt(), available)
                    val refresh = view.findViewById<View>(R.id.widget_refresh)
                    if (size == WidgetSize.COMPACT || size == WidgetSize.SQUARE) {
                        assertNull("$desc no secondary tap target", refresh)
                        if (size == WidgetSize.COMPACT) {
                            val meta = view.findViewById<TextView>(R.id.widget_meta)
                            val progress = view.findViewById<View>(R.id.widget_progress)
                            if (available >= 44 && meta.text.isNotBlank()) {
                                assertEquals("$desc retain time caption", View.VISIBLE, meta.visibility)
                                val metaBounds = Rect()
                                assertTrue("$desc retain visible caption", meta.getGlobalVisibleRect(metaBounds))
                                assertEquals("$desc caption not clipped vertically", meta.height, metaBounds.height())
                            }
                            if (available < 56) {
                                assertEquals("$desc omit optional progress", View.GONE, progress.visibility)
                            }
                        }
                    } else {
                        assertNotNull("$desc refresh", refresh)
                        val hit = Rect()
                        assertTrue(desc, refresh.getGlobalVisibleRect(hit))
                        assertTrue("$desc visible refresh $hit", hit.width() >= px(48) && hit.height() >= px(48))
                        assertFalse("$desc refresh overlaps heading", Rect.intersects(hit, titleBounds))
                        assertTrue("$desc labelled and clickable", !refresh.contentDescription.isNullOrBlank() && refresh.hasOnClickListeners())
                        val rows = view.findViewById<View>(R.id.widget_rows)
                        if (size == WidgetSize.LIVE && available < 134) {
                            assertEquals("$desc omit optional row", View.GONE, rows.visibility)
                        } else if (rows.visibility == View.VISIBLE) {
                            val actual = Rect()
                            assertTrue("$desc rows visible", rows.getGlobalVisibleRect(actual))
                            assertEquals("$desc rows not clipped", rows.height, actual.height())
                        }
                    }
                }
            }
        }
    }

    @Test
    fun veryLargeTypeAtCompactMinimumStillShowsEntireLessonAndRoom() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val base = instrumentation.targetContext
        val day = DemoData.day("ИС-251", LocalDate.of(2026, 12, 21), 0)
        val state = widgetState(day, null, day.lessons.first().startMinutes + 20)
        val ctx = base.createConfigurationContext(Configuration(base.resources.configuration).apply { fontScale = 2f })
        val density = ctx.resources.displayMetrics.density
        fun px(dp: Int) = (dp * density).roundToInt()
        instrumentation.runOnMainSync {
            for (height in listOf(56, 72)) {
                val host = FrameLayout(ctx)
                val view = renderWidget(ctx, state, "ИС-251", 344, height, demo = true).apply(ctx, host)
                host.addView(view)
                host.measure(View.MeasureSpec.makeMeasureSpec(px(344), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(px(height), View.MeasureSpec.EXACTLY))
                host.layout(0, 0, px(344), px(height))
                for (id in listOf(R.id.widget_title, R.id.widget_place)) {
                    val node = view.findViewById<TextView>(id)
                    if (node.text.isNotBlank()) {
                        assertEquals(View.VISIBLE, node.visibility)
                        val actual = Rect()
                        assertTrue("host $height visible text $id", node.getGlobalVisibleRect(actual))
                        assertEquals("host $height entire line $id", node.height, actual.height())
                    }
                }
                assertEquals(View.GONE, view.findViewById<View>(R.id.widget_progress).visibility)
                assertEquals(View.GONE, view.findViewById<View>(R.id.widget_meta).visibility)
            }
        }
    }
}
