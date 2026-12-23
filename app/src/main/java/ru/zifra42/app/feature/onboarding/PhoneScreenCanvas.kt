package ru.zifra42.app.feature.onboarding

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import ru.zifra42.app.R
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraPalette
import kotlin.math.min

/**
 * Shared demo lesson model for both the 3D Filament screen and OnboardingScreen bottom deck.
 */
@Immutable
data class PhoneDemoPair(
    val num: Int,
    val start: String,
    val end: String,
    val title: String,
    val teacher: String,
    val room: String,
    val breakAfter: Int,
)

/**
 * Immutable snapshot rendered onto the 3D `cockpit.glb` display surface.
 */
@Immutable
data class PhoneDisplayState(
    val step: Int,
    val settings: UserSettings,
    val focusedPairIndex: Int,
    val eiosTab: Int,
    val showBells: Boolean,
    val countdownSeconds: Int,
    val systemDark: Boolean,
) {
    fun structurallyEquals(other: PhoneDisplayState): Boolean =
        step == other.step &&
            settings.group == other.settings.group &&
            settings.subgroup == other.settings.subgroup &&
            settings.palette == other.settings.palette &&
            settings.themeMode == other.settings.themeMode &&
            focusedPairIndex == other.focusedPairIndex &&
            eiosTab == other.eiosTab &&
            showBells == other.showBells &&
            systemDark == other.systemDark
}

private val UserSettings.groupOrEmpty: String get() = group

/**
 * Pure Android Canvas renderer mirroring and extending the Svelte Mini App Intro3D
 * screenKit/display/appScreens. Coordinates use 393x786 logical space scaled 2x into
 * a 786x1572 ARGB_8888 bitmap mapped onto the `Display` material of `cockpit.glb`.
 */
object PhoneScreenCanvas {
    const val LOGICAL_W = 393f
    const val LOGICAL_H = 786f
    const val BITMAP_W = 786
    const val BITMAP_H = 1572

    /** Returns even positive texture dimensions scaled to the active device tier. */
    fun bitmapDimensions(scale: Float): Pair<Int, Int> {
        val clamped = scale.coerceIn(1.0f, 2.0f)
        val w = ((LOGICAL_W * clamped).toInt().coerceAtLeast(2) + 1) and 1.inv()
        val h = ((LOGICAL_H * clamped).toInt().coerceAtLeast(2) + 1) and 1.inv()
        return w to h
    }

    private data class PaletteSpec(
        val palette: ZifraPalette,
        val title: String,
        val accentHex: Int,
        val bodyHex: Int,
        val glowHex: Int,
        val note: String,
    )

    private val paletteSpecs = listOf(
        PaletteSpec(ZifraPalette.OBSIDIAN, "Обсидиан", 0xFF38BDF8.toInt(), 0xFF05070B.toInt(), 0xFF0E2842.toInt(), "OLED-чёрный и лед"),
        PaletteSpec(ZifraPalette.SAPPHIRE, "Сапфир", 0xFF818CF8.toInt(), 0xFF080B1B.toInt(), 0xFF182459.toInt(), "Бархатный кобальт"),
        PaletteSpec(ZifraPalette.GRAPHITE, "Графит", 0xFFF4F4F5.toInt(), 0xFF0A0A0D.toInt(), 0xFF16181F.toInt(), "Строгий монохром"),
        PaletteSpec(ZifraPalette.EMERALD, "Изумруд", 0xFF2DD4BF.toInt(), 0xFF06120F.toInt(), 0xFF103830.toInt(), "Мята и хвоя"),
        PaletteSpec(ZifraPalette.TERRACOTTA, "Терракота", 0xFFFB923C.toInt(), 0xFF130B07.toInt(), 0xFF432515.toInt(), "Тёплый янтарь"),
        PaletteSpec(ZifraPalette.RUBY, "Рубин", 0xFFFB7185.toInt(), 0xFF180911.toInt(), 0xFF451429.toInt(), "Глубокий коралл"),
    )

    val demoPairs: List<PhoneDemoPair> = listOf(
        PhoneDemoPair(2, "09:55", "11:10", "Математический анализ", "Волкова М.С.", "Каб. 1312", 40),
        PhoneDemoPair(3, "11:50", "13:05", "Базы данных", "Лебедев И.А.", "Каб. 1410", 10),
        PhoneDemoPair(4, "13:15", "14:30", "Разработка ПО", "Романова Е.П.", "Каб. 2228", 40),
        PhoneDemoPair(5, "15:10", "16:25", "Компьютерные сети", "Дистант", "Онлайн", 0),
    )

    private val officialBells = listOf(
        Triple(1, "08:30", "09:45"),
        Triple(2, "09:55", "11:10"),
        Triple(3, "11:50", "13:05"),
        Triple(4, "13:15", "14:30"),
        Triple(5, "15:10", "16:25"),
        Triple(6, "16:35", "17:50"),
    )

    private class ResourcesCache(context: Context) {
        private fun safeFont(context: Context, primary: Int, fallback: Int, defaultFace: Typeface): Typeface =
            runCatching { ResourcesCompat.getFont(context, primary) }.getOrNull()
                ?: runCatching { ResourcesCompat.getFont(context, fallback) }.getOrNull()
                ?: defaultFace

        val regular: Typeface = safeFont(context, R.font.onest_regular, R.font.manrope_regular, Typeface.SANS_SERIF)
        val medium: Typeface = safeFont(context, R.font.onest_medium, R.font.manrope_medium, regular)
        val semiBold: Typeface = safeFont(context, R.font.onest_semibold, R.font.manrope_semibold, Typeface.DEFAULT_BOLD)
        val bold: Typeface = safeFont(context, R.font.onest_bold, R.font.manrope_bold, Typeface.DEFAULT_BOLD)
        val logo: Bitmap? = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.zifra_logo)
        }.getOrNull()

        // Reusable drawing primitives to eliminate per-frame heap/GC churn.
        val renderLock = Any()
        val scratchCanvas = Canvas()
        val scratchPath = Path()
        val scratchRect = RectF()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rippleRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val rippleGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private var cachedGlowBg: Int = 0
        private var cachedBodyBg: Int = 0
        private var cachedBgShader: LinearGradient? = null

        fun bgShader(glowBg: Int, bodyBg: Int): LinearGradient {
            val existing = cachedBgShader
            if (existing != null && cachedGlowBg == glowBg && cachedBodyBg == bodyBg) {
                return existing
            }
            return LinearGradient(0f, 0f, 0f, 260f, glowBg, bodyBg, Shader.TileMode.CLAMP).also {
                cachedGlowBg = glowBg
                cachedBodyBg = bodyBg
                cachedBgShader = it
            }
        }
    }

    @Volatile
    private var cache: ResourcesCache? = null

    private fun getCache(context: Context): ResourcesCache =
        cache ?: synchronized(this) {
            cache ?: ResourcesCache(context.applicationContext).also { cache = it }
        }

    fun accentForPalette(palette: ZifraPalette, light: Boolean): Int {
        if (palette == ZifraPalette.GRAPHITE) {
            return if (light) 0xFF18181B.toInt() else 0xFFF4F4F5.toInt()
        }
        return paletteSpecs.first { it.palette == palette }.accentHex
    }

    fun bodyColorForPalette(palette: ZifraPalette): Int =
        paletteSpecs.first { it.palette == palette }.bodyHex

    fun glowColorForPalette(palette: ZifraPalette): Int =
        paletteSpecs.first { it.palette == palette }.glowHex

    fun paletteNote(palette: ZifraPalette): String =
        paletteSpecs.first { it.palette == palette }.note

    fun renderInto(
        context: Context,
        bitmap: Bitmap,
        step: Int,
        settings: UserSettings,
        focusedPairIndex: Int,
        eiosTab: Int,
        systemDark: Boolean,
        showBells: Boolean = false,
        countdownSeconds: Int = 12 * 60 + 48,
    ) {
        val state = PhoneDisplayState(
            step = step,
            settings = settings,
            focusedPairIndex = focusedPairIndex,
            eiosTab = eiosTab,
            showBells = showBells,
            countdownSeconds = countdownSeconds,
            systemDark = systemDark,
        )
        renderTransitionInto(context, bitmap, state, state, 1f)
    }

    fun renderTransitionInto(
        context: Context,
        bitmap: Bitmap,
        from: PhoneDisplayState,
        to: PhoneDisplayState,
        progress: Float,
        tapOrigin: Pair<Float, Float>? = null,
        tapRippleProgress: Float = 1f,
    ) {
        val t = progress.coerceIn(0f, 1f)
        val res = getCache(context)
        synchronized(res.renderLock) {
            val canvas = res.scratchCanvas
            canvas.setBitmap(bitmap)
            canvas.save()
            canvas.scale(bitmap.width / LOGICAL_W, bitmap.height / LOGICAL_H)

            when {
                t >= 1f -> drawFrame(canvas, res, to, eiosIndicatorPos = to.eiosTab.toFloat(), sheetProgress = 1f)
                t <= 0f -> drawFrame(canvas, res, from, eiosIndicatorPos = from.eiosTab.toFloat(), sheetProgress = 1f)
                from.step == 0 && to.step == 1 -> {
                    drawFrame(canvas, res, from, eiosIndicatorPos = 0f, sheetProgress = 0f)
                    val p = makePen(canvas, res, to)
                    drawPairSheet(p, to.focusedPairIndex, to.showBells, progress = t, countdownSeconds = to.countdownSeconds)
                }
                from.step == 1 && to.step == 0 -> {
                    drawFrame(canvas, res, to, eiosIndicatorPos = 0f, sheetProgress = 0f)
                    val p = makePen(canvas, res, from)
                    drawPairSheet(p, from.focusedPairIndex, from.showBells, progress = 1f - t, countdownSeconds = from.countdownSeconds)
                }
                from.step == 2 && to.step == 2 -> {
                    val indicator = from.eiosTab + (to.eiosTab - from.eiosTab) * t
                    drawFrame(canvas, res, to, eiosIndicatorPos = indicator, sheetProgress = 1f)
                }
                from.step == 3 && to.step == 3 && from.settings.palette != to.settings.palette -> {
                    // Circular ink-spread reveal expanding from the exact finger hit or chosen swatch card.
                    drawFrame(canvas, res, from, eiosIndicatorPos = 0f, sheetProgress = 1f)
                    val idx = paletteSpecs.indexOfFirst { it.palette == to.settings.palette }.coerceAtLeast(0)
                    val col = idx % 2
                    val row = idx / 2
                    val cx = tapOrigin?.let { it.first * LOGICAL_W } ?: (14f + col * 188f + 88.5f)
                    val cy = tapOrigin?.let { it.second * LOGICAL_H } ?: (378f + row * 107f + 48.5f)
                    val clipPath = res.scratchPath
                    clipPath.rewind()
                    clipPath.addCircle(cx, cy, 960f * t, Path.Direction.CW)
                    canvas.save()
                    canvas.clipPath(clipPath)
                    drawFrame(canvas, res, to, eiosIndicatorPos = 0f, sheetProgress = 1f)
                    canvas.restore()
                }
                else -> {
                    val forward = to.step >= from.step
                    drawFrame(canvas, res, from, eiosIndicatorPos = from.eiosTab.toFloat(), sheetProgress = 1f)
                    val clipLeft = if (forward) LOGICAL_W * (1f - t) else 0f
                    val clipRight = if (forward) LOGICAL_W else LOGICAL_W * t
                    canvas.save()
                    canvas.clipRect(clipLeft, 0f, clipRight, LOGICAL_H)
                    drawFrame(canvas, res, to, eiosIndicatorPos = to.eiosTab.toFloat(), sheetProgress = 1f)
                    canvas.restore()
                }
            }

            // Expanding radial glass tap ripple directly on the 3D display surface.
            if (tapOrigin != null && tapRippleProgress in 0.01f..0.99f) {
                val rx = tapOrigin.first.coerceIn(0f, 1f) * LOGICAL_W
                val ry = tapOrigin.second.coerceIn(0f, 1f) * LOGICAL_H
                val alpha = ((1f - tapRippleProgress) * 145f).toInt().coerceIn(0, 255)
                val radius = 14f + 78f * tapRippleProgress
                res.rippleRingPaint.strokeWidth = 2.6f * (1f - tapRippleProgress * 0.5f)
                res.rippleRingPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, alpha)
                res.rippleGlowPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, (alpha * 0.30f).toInt())
                canvas.drawCircle(rx, ry, radius, res.rippleGlowPaint)
                canvas.drawCircle(rx, ry, radius, res.rippleRingPaint)
            }
            canvas.restore()
            canvas.setBitmap(null)
        }
    }

    private fun makePen(canvas: Canvas, res: ResourcesCache, state: PhoneDisplayState): Pen {
        val light = when (state.settings.themeMode) {
            ThemeMode.LIGHT -> true
            ThemeMode.DARK, ThemeMode.AMOLED -> false
            ThemeMode.SYSTEM -> !state.systemDark
        }
        val amoled = state.settings.themeMode == ThemeMode.AMOLED
        val spec = paletteSpecs.first { it.palette == state.settings.palette }
        val accent = accentForPalette(state.settings.palette, light)
        val bodyBg = when {
            light -> 0xFFF3F6FB.toInt()
            amoled -> 0xFF000000.toInt()
            else -> spec.bodyHex
        }
        val glowBg = if (light) 0xFFDCEAFA.toInt() else spec.glowHex
        return Pen(
            c = canvas,
            res = res,
            accent = accent,
            bodyBg = bodyBg,
            glowBg = glowBg,
            white = if (light) 0xFF19243A.toInt() else 0xFFF8F8FB.toInt(),
            dim = if (light) 0xFF52637A.toInt() else 0xFFA2A3AE.toInt(),
            ink = if (light) 0xFFFFFFFF.toInt() else 0xFF0E1016.toInt(),
            panel = if (light) 0xFFFCFDFF.toInt() else 0xFF141418.toInt(),
            border = if (light) 0x2019243A else 0x1BFFFFFF,
            shade = if (light) 0x0D19243A else 0x0DFFFFFF,
            light = light,
            amoled = amoled,
        )
    }

    private fun drawFrame(
        canvas: Canvas,
        res: ResourcesCache,
        state: PhoneDisplayState,
        eiosIndicatorPos: Float,
        sheetProgress: Float,
    ) {
        val p = makePen(canvas, res, state)
        res.bgPaint.shader = res.bgShader(p.glowBg, p.bodyBg)
        canvas.drawRect(0f, 0f, LOGICAL_W, LOGICAL_H, res.bgPaint)

        when (state.step.coerceIn(0, 3)) {
            0 -> {
                drawDayScreen(p, state.settings, state.focusedPairIndex, highlightSubgroup = false, countdownSeconds = state.countdownSeconds)
                p.dock(0)
            }
            1 -> {
                drawDayScreen(p, state.settings, state.focusedPairIndex, highlightSubgroup = true, countdownSeconds = state.countdownSeconds)
                p.dock(0)
                drawPairSheet(p, state.focusedPairIndex, state.showBells, progress = sheetProgress, countdownSeconds = state.countdownSeconds)
            }
            2 -> {
                drawEiosScreen(p, state.eiosTab, indicatorPos = eiosIndicatorPos)
                p.dock(1)
            }
            else -> {
                drawStyleScreen(p, state.settings.palette, p.light, p.amoled)
                p.dock(2)
            }
        }
    }

    private fun drawDayScreen(
        p: Pen,
        settings: UserSettings,
        focusedIndex: Int,
        highlightSubgroup: Boolean,
        countdownSeconds: Int,
    ) {
        val group = settings.groupOrEmpty.ifBlank { "ИИ-251" }
        val activeIdx = focusedIndex.coerceIn(0, demoPairs.lastIndex)
        val active = demoPairs[activeIdx]

        // Top bar with real Ц42 logo.
        p.roundBox(24f, 22f, 24f, 24f, 7f, 0xFF050508.toInt(), p.border)
        val logo = p.res.logo
        if (logo != null) {
            val dest = p.rect.apply { set(24f, 22f, 48f, 46f) }
            val clip = p.path.apply {
                rewind()
                addRoundRect(dest, 7f, 7f, Path.Direction.CW)
            }
            p.c.save()
            p.c.clipPath(clip)
            p.c.drawBitmap(logo, null, dest, p.bitmapPaint)
            p.c.restore()
        } else {
            p.center("42", 36f, 34f, 11f, Color.WHITE, 700, 22f)
        }
        p.label(group, 56f, 34f, 15.5f, p.white, 700, 106f)
        p.iconChevronDown(148f, 34f, 12f, p.dim)
        if (highlightSubgroup || settings.subgroup > 0) {
            val subText = when (settings.subgroup) {
                1 -> "1-я п/г"
                2 -> "2-я п/г"
                else -> "Вся группа"
            }
            p.pill(166f, 23f, 84f, 22f, subText, p.accent, 10.5f)
        }
        p.iconBell(310f, 34f, 17f, p.dim)
        p.iconCalendar(352f, 34f, 17f, p.dim)

        // Date header + Day/Week toggle.
        p.label("23 декабря", 20f, 82f, 20f, p.white, 700, 160f)
        p.iconChevronDown(157f, 82f, 13f, p.dim)
        p.roundBox(242f, 58f, 136f, 46f, 13f, p.panel, p.border)
        p.roundBox(246f, 62f, 64f, 38f, 10f, p.shade)
        p.center("День", 278f, 81f, 12f, p.white, 650, 58f)
        p.center("Неделя", 343f, 81f, 12f, p.dim, 500, 58f)

        // 6-day calendar strip.
        p.iconChevronLeft(28f, 144f, 13f, p.dim)
        p.iconChevronRight(363f, 144f, 13f, p.dim)
        val weekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб")
        for (i in 0..5) {
            val selected = i == 2
            val cx = 71f + i * 50f
            if (selected) {
                p.roundBox(cx - 22f, 118f, 44f, 50f, 11f, ColorUtils.setAlphaComponent(p.accent, 34))
                p.roundBox(cx - 22f, 166f, 44f, 3.2f, 2f, p.accent)
            }
            p.center(weekdays[i], cx, 131f, 11.5f, if (selected) p.white else p.dim, 500, 38f)
            p.center((21 + i).toString(), cx, 152f, 17f, if (selected) p.white else p.dim, 680, 38f)
        }

        // Day summary row.
        p.label("4 пары", 18f, 199f, 14f, p.white, 680, 80f)
        p.label("09:55 - 16:25", 80f, 199f, 13f, p.dim, 480, 140f)
        p.roundBox(337f, 181f, 38f, 36f, 10f, p.shade, p.border)
        p.iconShare(356f, 199f, 15f, p.dim)

        // Main timeline surface.
        p.roundBox(14f, 224f, 365f, 472f, 22f, p.panel, p.border)
        p.roundBox(24f, 232f, 345f, 172f, 16f, ColorUtils.setAlphaComponent(p.accent, 25), ColorUtils.setAlphaComponent(p.accent, 130))

        fun drawTimeColumn(pair: PhoneDemoPair, y: Float, focus: Boolean) {
            p.roundBox(36f, y, 48f, 19f, 6f, if (focus) p.accent else p.border)
            p.center("${pair.num} пара", 60f, y + 9.5f, 10f, if (focus) p.ink else p.white, 700, 44f)
            p.label(pair.start, 36f, y + 32f, 16f, p.white, 700, 56f)
            p.label(pair.end, 36f, y + 51f, 12f, p.dim, 480, 56f)
        }

        drawTimeColumn(active, 246f, focus = true)
        p.pill(108f, 246f, 84f, 20f, "•  Сейчас", p.accent, 10.5f)
        val parts = splitTitle(active.title, 20)
        p.label(parts.first, 108f, 281f, 16.5f, p.white, 700, 244f)
        if (parts.second.isNotEmpty()) {
            p.label(parts.second, 108f, 302f, 16.5f, p.white, 700, 244f)
        }
        val metaY = if (parts.second.isNotEmpty()) 326f else 312f
        p.label(active.teacher, 108f, metaY, 12f, p.dim, 500, 230f)
        p.label(active.room, 108f, metaY + 21f, 12f, p.dim, 500, 190f)
        p.iconChevronRight(348f, metaY + 12f, 13f, p.dim)

        // Live countdown & progress bar.
        val secs = countdownSeconds.coerceIn(0, 4500)
        val frac = (1f - secs / 4500f).coerceIn(0.06f, 0.99f)
        val mm = (secs / 60).toString().padStart(2, '0')
        val ss = (secs % 60).toString().padStart(2, '0')
        p.label("Осталось $mm:$ss", 108f, 372f, 12f, p.dim, 500, 180f)
        p.right("${(frac * 100).toInt()}%", 354f, 372f, 12f, p.white, 700, 60f)
        p.meter(108f, 386f, 246f, frac, p.accent, 5.5f)

        if (active.breakAfter > 0) {
            val restLabel = if (active.breakAfter >= 30) "Большая перемена" else "Перемена"
            p.pill(62f, 415f, 268f, 23f, "$restLabel · ${active.breakAfter} мин", p.dim, 10.5f)
        }

        val upcoming = (1..2).mapNotNull { offset ->
            demoPairs.getOrNull((activeIdx + offset) % demoPairs.size)
        }
        upcoming.forEachIndexed { idx, slot ->
            val y = 456f + idx * 96f
            drawTimeColumn(slot, y, focus = false)
            if (idx == 0) {
                p.pill(108f, y, 80f, 18f, "Ближайшая", p.dim, 9.8f)
            }
            p.label(slot.title, 108f, y + 32f, 16f, p.white, 660, 242f)
            p.label("${slot.teacher} · ${slot.room}", 108f, y + 54f, 12f, p.dim, 480, 236f)
            p.roundBox(26f, y + 79f, 341f, 1f, 0f, p.border)
        }

        p.label("Нажмите на пару для просмотра", 36f, 672f, 12.5f, p.dim, 500, 280f)
        p.iconChevronDown(348f, 672f, 13f, p.dim)
    }

    private fun drawPairSheet(
        p: Pen,
        focusedIndex: Int,
        showBells: Boolean,
        progress: Float,
        countdownSeconds: Int,
    ) {
        val activeIdx = focusedIndex.coerceIn(0, demoPairs.lastIndex)
        val selected = demoPairs[activeIdx]
        val minsLeft = (countdownSeconds / 60).coerceAtLeast(1)
        val frac = (1f - countdownSeconds / 4500f).coerceIn(0.06f, 0.96f)
        val pct = (frac * 100f).toInt()
        val clamped = progress.coerceIn(0f, 1f)

        // Dim overlay scaled with slide progress, keeping the top bar, date, and full 6-day calendar strip legible.
        p.c.drawColor(ColorUtils.setAlphaComponent(Color.BLACK, (170 * clamped).toInt()))

        // Single cohesive bottom sheet starting cleanly below the full 6-day calendar strip.
        val sheetTop = 204f
        val sheetH = LOGICAL_H - sheetTop + 28f
        val shift = (1f - clamped) * sheetH
        p.c.save()
        p.c.translate(0f, shift)
        p.roundBox(0f, sheetTop, LOGICAL_W, sheetH, 26f, p.panel, p.border)
        p.roundBox(176f, sheetTop + 13f, 41f, 4.5f, 3f, ColorUtils.setAlphaComponent(p.dim, 150))

        if (showBells) {
            // Borderless BellsModal replica matching Mini App: clean hairlines, zero heavy bordered boxes.
            p.label("Расписание звонков", 22f, sheetTop + 42f, 18.5f, p.white, 720, 270f)
            p.label("Общая сетка · 6 пар по 75 мин", 22f, sheetTop + 65f, 11f, p.dim, 480, 240f)
            p.iconClose(358f, sheetTop + 44f, 15f, p.dim)

            // Borderless bell-now status row + single hairline divider below.
            val endParts = selected.end.split(":")
            val endTotal = (endParts.getOrNull(0)?.toIntOrNull() ?: 11) * 60 +
                (endParts.getOrNull(1)?.toIntOrNull() ?: 10)
            val clockTotal = (endTotal - minsLeft).coerceIn(0, 1439)
            val clockLabel = "%02d:%02d".format(clockTotal / 60, clockTotal % 60)
            p.label("Идёт ${selected.num}-я пара · осталось $minsLeft мин", 22f, sheetTop + 100f, 13f, p.white, 660, 250f)
            p.right(clockLabel, 371f, sheetTop + 95f, 17f, p.white, 720, 74f)
            p.right("в колледже", 371f, sheetTop + 112f, 9.5f, p.dim, 480, 84f)
            p.roundBox(20f, sheetTop + 126f, 353f, 1f, 0f, p.border)

            // 6 airy borderless rows; only the current pair gets a subtle soft tint.
            var rowY = sheetTop + 138f
            officialBells.forEach { (pair, start, end) ->
                val isCurrent = pair == selected.num
                if (isCurrent) {
                    p.roundBox(16f, rowY, 361f, 46f, 12f, ColorUtils.setAlphaComponent(p.accent, 26))
                }
                p.label(
                    "$pair-я пара",
                    30f,
                    rowY + (if (isCurrent) 17f else 23f),
                    14f,
                    if (isCurrent) p.white else p.dim,
                    if (isCurrent) 700 else 550,
                    140f,
                )
                if (isCurrent) {
                    p.iconDot(33f, rowY + 34f, 3f, p.accent)
                    p.label("Сейчас", 41f, rowY + 34f, 10.5f, p.accent, 680, 100f)
                }
                p.right(
                    "$start - $end",
                    363f,
                    rowY + 23f,
                    14.5f,
                    if (isCurrent) p.accent else p.white,
                    if (isCurrent) 700 else 580,
                    160f,
                )
                rowY += 50f

                if (pair == 2) {
                    p.iconDot(32f, rowY + 11f, 2.8f, p.accent)
                    p.label("Большая перемена · 40 мин", 42f, rowY + 11f, 10.5f, p.accent, 600, 210f)
                    p.right("11:10 - 11:50", 363f, rowY + 11f, 10.5f, p.accent, 650, 120f)
                    rowY += 26f
                }
            }
        } else {
            // Faithful PairDetailModal replica: status pill, hero title, live progress card, vector-icon detail card.
            p.pill(22f, sheetTop + 34f, 84f, 22f, "•  Сейчас", p.accent, 10.5f)
            p.iconClose(356f, sheetTop + 44f, 16f, p.dim)

            val parts = splitTitle(selected.title, 22)
            p.label(parts.first, 22f, sheetTop + 82f, 21f, p.white, 730, 344f)
            val afterTitleY = if (parts.second.isNotEmpty()) {
                p.label(parts.second, 22f, sheetTop + 108f, 21f, p.white, 730, 344f)
                sheetTop + 134f
            } else {
                sheetTop + 110f
            }
            p.label("${selected.num}-я пара · Среда, 23 дек · ${selected.start}-${selected.end}", 22f, afterTitleY, 12f, p.dim, 500, 344f)

            val liveY = afterTitleY + 22f
            p.roundBox(20f, liveY, 353f, 58f, 15f, ColorUtils.setAlphaComponent(p.accent, 26), ColorUtils.setAlphaComponent(p.accent, 110))
            p.label("Идёт сейчас · осталось $minsLeft мин", 34f, liveY + 20f, 12f, p.dim, 520, 240f)
            p.right("$pct%", 357f, liveY + 20f, 12.5f, p.accent, 720, 60f)
            p.meter(34f, liveY + 39f, 323f, frac, p.accent, 5.5f)

            val cardY = liveY + 74f
            val online = selected.room.equals("Онлайн", ignoreCase = true) || selected.room.equals("Дистант", ignoreCase = true)
            p.roundBox(20f, cardY, 353f, 244f, 18f, p.shade, p.border)
            val rows = listOf(
                Triple("Преподаватель", selected.teacher, 0),
                Triple(if (online) "Формат" else "Кабинет", if (online) "Дистант (онлайн)" else selected.room, if (online) 1 else 2),
                Triple("Напомнить за 10 мин", "Расписание звонков", 3),
                Triple("Поделиться парой", "Отправить одногруппникам", 4),
            )
            rows.forEachIndexed { i, (top, main, iconId) ->
                val y = cardY + i * 61f
                if (i > 0) p.roundBox(22f, y, 349f, 1f, 0f, p.border)
                p.roundBox(34f, y + 13f, 34f, 34f, 10f, ColorUtils.setAlphaComponent(if (iconId == 3) p.accent else p.white, 24))
                val tint = if (iconId == 3) p.accent else p.white
                when (iconId) {
                    0 -> p.iconUser(51f, y + 30f, 16f, tint)
                    1 -> p.iconLaptop(51f, y + 30f, 16f, tint)
                    2 -> p.iconDoor(51f, y + 30f, 16f, tint)
                    3 -> p.iconBell(51f, y + 30f, 16f, tint)
                    else -> p.iconShare(51f, y + 30f, 16f, tint)
                }
                if (i < 2) {
                    p.label(top, 80f, y + 20f, 11f, p.dim, 500, 240f)
                    p.label(main, 80f, y + 40f, 14f, p.white, 660, 250f)
                } else {
                    p.label(top, 80f, y + 22f, 13.5f, if (i == 2) p.accent else p.white, 660, 232f)
                    p.label(main, 80f, y + 40f, 11f, p.dim, 480, 232f)
                    p.iconChevronRight(351f, y + 30f, 14f, p.dim)
                }
            }
            p.roundBox(20f, cardY + 260f, 353f, 44f, 14f, p.accent)
            p.center("Посмотреть звонки", 196.5f, cardY + 282f, 13.5f, p.ink, 700, 300f)
        }
        p.c.restore()
    }

    private fun drawEiosScreen(p: Pen, activeTab: Int, indicatorPos: Float) {
        val tab = activeTab.coerceIn(0, 3)
        // Padded cleanly inside rounded phone bezel corner, matching appScreens.ts.
        p.label("ЭИОС", 24f, 30f, 12f, p.dim, 550, 120f)
        p.label("Учебный журнал", 24f, 54f, 22f, p.white, 730, 260f)
        p.label("Пример · не ваши данные", 24f, 77f, 12f, p.dim, 490, 250f)
        p.iconRefresh(302f, 44f, 17f, p.dim)
        p.iconExit(350f, 44f, 16f, p.dim)

        // Smooth sliding 4-tab bar.
        p.roundBox(14f, 96f, 365f, 52f, 15f, p.panel, p.border)
        val indicatorX = 19f + 89f * indicatorPos.coerceIn(0f, 3f)
        p.roundBox(indicatorX, 101f, 86f, 42f, 11f, ColorUtils.setAlphaComponent(p.accent, 38), ColorUtils.setAlphaComponent(p.accent, 140))
        val labels = listOf("Оценки", "Задания", "Курсы", "Чат")
        labels.forEachIndexed { i, title ->
            val col = if (i == tab) p.accent else p.dim
            val cx = 62f + i * 89f
            when (i) {
                0 -> p.iconBook(cx - 27f, 122f, 12f, col)
                1 -> p.iconPencil(cx - 29f, 122f, 12f, col)
                2 -> p.iconCap(cx - 26f, 122f, 12f, col)
                else -> p.iconChat(cx - 21f, 122f, 12f, col)
            }
            p.center(title, cx + 6f, 122f, 11f, col, if (i == tab) 700 else 560, 62f)
        }

        // Action banner only on Grades and Tasks tabs, matching appScreens.ts.
        if (tab < 2) {
            p.roundBox(14f, 160f, 365f, 88f, 15f, p.panel, p.border)
            p.label("Что делать сегодня", 29f, 183f, 15.5f, p.white, 700, 280f)
            p.iconChevronRight(349f, 183f, 14f, p.accent)
            p.label("Компьютерные сети · Задание", 29f, 209f, 11.5f, p.dim, 520, 270f)
            p.label("Отчёт по лабораторной", 29f, 230f, 14.5f, p.white, 675, 250f)
            p.right("сегодня", 362f, 230f, 11f, p.accent, 650, 80f)
        }

        when (tab) {
            1 -> {
                p.label("БЛИЖАЙШИЕ 7 ДНЕЙ", 18f, 276f, 11f, p.dim, 600, 220f)
                val tasks = listOf(
                    Triple("Нормализация таблиц", "Базы данных · Задание", "до 25 дек"),
                    Triple("Написать конспект", "Математика · Задание", "до 27 дек"),
                    Triple("Итоговый тест", "Компьютерные сети", "до 30 дек"),
                )
                tasks.forEachIndexed { i, (t, s, due) ->
                    val y = 294f + i * 84f
                    p.roundBox(14f, y, 365f, 72f, 15f, p.panel, p.border)
                    p.label(s, 29f, y + 23f, 11.5f, p.dim, 500, 250f)
                    p.label(t, 29f, y + 48f, 15f, p.white, 660, 240f)
                    p.right(due, 360f, y + 48f, 11.5f, p.accent, 640, 88f)
                }
            }
            2 -> {
                p.label("КОМНАТЫ ДИСЦИПЛИН", 18f, 178f, 11f, p.dim, 600, 220f)
                val courses = listOf(
                    Triple("Основы проектирования БД", "14 материалов · 72%", 0.72f),
                    Triple("Разработка программных модулей", "9 материалов · 48%", 0.48f),
                    Triple("Высшая математика", "12 материалов · 35%", 0.35f),
                )
                courses.forEachIndexed { i, (t, meta, frac) ->
                    val y = 198f + i * 94f
                    p.roundBox(14f, y, 365f, 80f, 16f, p.panel, p.border)
                    p.label(t, 29f, y + 25f, 14f, p.white, 660, 310f)
                    p.label(meta, 29f, y + 46f, 11.5f, p.dim, 500, 280f)
                    p.meter(29f, y + 63f, 332f, frac, p.accent, 5f)
                }
            }
            3 -> {
                p.label("ПЕРЕПИСКИ", 18f, 178f, 11f, p.dim, 600, 180f)
                p.right("3 диалога", 374f, 178f, 11f, p.dim, 500, 100f)
                val chats = listOf(
                    arrayOf("ИС", "ИС-251 · группа", "Староста: Методичку прикрепил", "10:42", "2"),
                    arrayOf("ВМ", "Куратор · Волкова М.С.", "Вы: Спасибо, посмотрю вечером", "Вчера", "0"),
                    arrayOf("КП", "Команда проекта", "Лебедев: Схема БД в курсе", "Вчера", "1"),
                )
                chats.forEachIndexed { i, row ->
                    val y = 198f + i * 90f
                    p.roundBox(14f, y, 365f, 76f, 16f, p.panel, p.border)
                    p.roundBox(28f, y + 18f, 40f, 40f, 20f, ColorUtils.setAlphaComponent(p.accent, 34), ColorUtils.setAlphaComponent(p.accent, 110))
                    p.center(row[0], 48f, y + 38f, 13f, p.accent, 700, 34f)
                    p.label(row[1], 80f, y + 28f, 13.5f, p.white, 680, 210f)
                    p.label(row[2], 80f, y + 49f, 11.5f, p.dim, 480, 224f)
                    p.right(row[3], 362f, y + 28f, 10.5f, p.dim, 500, 64f)
                    if (row[4] != "0") {
                        p.roundBox(341f, y + 40f, 21f, 21f, 10.5f, p.accent)
                        p.center(row[4], 351.5f, y + 50.5f, 11f, p.ink, 700, 20f)
                    }
                }
            }
            else -> {
                // Unified GPA + Attendance card matching appScreens.ts (clean monochrome numbers).
                p.roundBox(14f, 259f, 365f, 145f, 18f, p.panel, p.border)
                p.roundBox(197f, 260f, 1f, 142f, 0f, p.border)
                p.label("Средний балл", 31f, 281f, 12f, p.dim, 500, 140f)
                p.label("4.62", 31f, 316f, 29f, p.white, 730, 110f)
                p.label("из 5,0", 108f, 321f, 11f, p.dim, 500, 60f)
                p.meter(31f, 338f, 149f, 0.924f, p.accent, 6f)
                p.label("8 оценок", 31f, 359f, 11f, p.dim, 510, 140f)
                p.label("Посещаемость", 214f, 281f, 12f, p.dim, 500, 150f)
                p.label("72%", 214f, 316f, 28f, p.white, 730, 120f)
                p.label("14 ч пропусков", 214f, 347f, 11f, p.dim, 510, 150f)

                // Filter pills row matching appScreens.ts.
                listOf("Предметы", "Пропуски", "Долги · 1").forEachIndexed { i, title ->
                    val px = 14f + i * 101f
                    if (i == 0) {
                        p.pill(px, 417f, 96f, 40f, title, p.accent, 11.5f)
                    } else {
                        p.roundBox(px, 417f, 96f, 40f, 20f, p.panel, p.border)
                        p.center(title, px + 48f, 437f, 11.5f, p.dim, 590, 88f)
                    }
                }

                p.label("ПРЕДМЕТЫ СЕМЕСТРА", 16f, 478f, 11f, p.dim, 600, 220f)
                p.right("3 предмета", 375f, 478f, 11f, p.dim, 500, 100f)

                val subjects = listOf(
                    Triple("Математика", "Иванова А. П. · 2 ч пропусков", "4.62" to 0xFF10BA89.toInt()),
                    Triple("Компьютерные сети", "Петров Б. С. · 12 ч пропусков", "3.40" to 0xFFE4A834.toInt()),
                    Triple("Разработка ПО", "Сидорова В. К.", "4.10" to p.accent),
                )
                subjects.forEachIndexed { i, (name, sub, markPair) ->
                    val y = 490f + i * 67f
                    p.roundBox(14f, y, 365f, 60f, 16f, p.panel, p.border)
                    p.roundBox(15f, y + 1f, 363f, 1f, 1f, p.shade)
                    p.label(name, 30f, y + 21f, 13f, p.white, 670, 250f)
                    p.label(sub, 30f, y + 41f, 11f, p.dim, 520, 245f)
                    p.pill(296f, y + 17f, 44f, 26f, markPair.first, markPair.second, 11.5f)
                    p.iconChevronDown(355f, y + 30f, 13f, p.dim)
                }
            }
        }
    }

    private fun drawStyleScreen(
        p: Pen,
        selectedPalette: ZifraPalette,
        light: Boolean,
        amoled: Boolean,
    ) {
        val currentSpec = paletteSpecs.first { it.palette == selectedPalette }
        val modeLabel = when {
            light -> "Светлая"
            amoled -> "OLED"
            else -> "Тёмная"
        }
        p.label("Оформление", 22f, 38f, 24f, p.white, 720, 300f)
        p.label("Тема, палитра и шрифт интерфейса", 22f, 65f, 13f, p.dim, 500, 330f)

        p.roundBox(14f, 92f, 365f, 152f, 20f, p.panel, p.border)
        p.label("Предпросмотр · ИИ-251", 29f, 117f, 12f, p.dim, 500, 180f)
        p.pill(216f, 105f, 147f, 24f, "${currentSpec.title} · $modeLabel", p.accent, 10.5f)
        p.roundBox(29f, 138f, 335f, 92f, 16f, ColorUtils.setAlphaComponent(p.accent, 28), ColorUtils.setAlphaComponent(p.accent, 135))
        p.pill(42f, 149f, 54f, 21f, "2 пара", p.accent, 10.5f)
        p.right("09:55-11:10 · 72%", 350f, 160f, 11.5f, p.white, 640, 160f)
        p.label("Разработка программных модулей", 42f, 184f, 13.5f, p.white, 660, 305f)
        p.label("Романова Е.П. · каб. 2228", 42f, 204f, 11.5f, p.dim, 480, 280f)
        p.meter(42f, 219f, 308f, 0.72f, p.accent, 4.5f)

        p.label("Тема", 20f, 272f, 17f, p.white, 700, 120f)
        p.label("Режим отображения и палитра карточек", 20f, 297f, 12.5f, p.dim, 480, 320f)
        p.roundBox(14f, 318f, 365f, 46f, 14f, p.panel, p.border)
        val activeModeIdx = when {
            light -> 0
            amoled -> 2
            else -> 1
        }
        p.roundBox(18f + activeModeIdx * 119f, 322f, 118f, 38f, 11f, p.accent)
        listOf("Светлая", "Тёмная", "OLED").forEachIndexed { idx, label ->
            val col = if (idx == activeModeIdx) p.ink else p.dim
            val cx = 77f + idx * 119f
            when (idx) {
                0 -> p.iconSun(cx - 34f, 341f, 13f, col)
                1 -> p.iconMoon(cx - 32f, 341f, 13f, col)
                else -> p.iconBolt(cx - 28f, 341f, 13f, col)
            }
            p.center(label, cx + 8f, 341f, 12f, col, if (idx == activeModeIdx) 700 else 560, 82f)
        }

        paletteSpecs.forEachIndexed { i, spec ->
            val col = i % 2
            val row = i / 2
            val x = 14f + col * 188f
            val y = 378f + row * 107f
            val isSelected = spec.palette == selectedPalette
            p.roundBox(
                x, y, 177f, 97f, 18f,
                spec.bodyHex,
                if (isSelected) p.accent else p.border,
                strokeWidth = if (isSelected) 2f else 1f,
            )
            p.roundBox(x + 11f, y + 10f, 155f, 34f, 10f, ColorUtils.setAlphaComponent(spec.accentHex, 28))
            p.roundBox(x + 21f, y + 18f, 3.2f, 18f, 2f, spec.accentHex)
            p.roundBox(x + 31f, y + 21f, 84f, 5f, 2.5f, 0xADFFFFFF.toInt())
            p.roundBox(x + 31f, y + 30f, 52f, 4f, 2f, 0x64FFFFFF)
            p.roundBox(x + 146f, y + 22f, 10f, 10f, 5f, spec.accentHex)
            p.label(spec.title, x + 12f, y + 61f, 13.5f, 0xFFF5F5F7.toInt(), 680, 125f)
            p.label(spec.note, x + 12f, y + 81f, 10.5f, 0xFFA1A1AA.toInt(), 480, 145f)
            if (isSelected) {
                p.roundBox(x + 145f, y + 58f, 20f, 20f, 10f, p.accent)
                p.iconCheck(x + 155f, y + 68f, 12f, p.ink)
            }
        }
    }

    private fun splitTitle(title: String, maxFirst: Int): Pair<String, String> {
        if (title.length <= maxFirst) return title to ""
        val cut = title.lastIndexOf(' ', maxFirst)
        return if (cut > 0) title.substring(0, cut) to title.substring(cut + 1)
        else title to ""
    }

    private class Pen(
        val c: Canvas,
        val res: ResourcesCache,
        val accent: Int,
        val bodyBg: Int,
        val glowBg: Int,
        val white: Int,
        val dim: Int,
        val ink: Int,
        val panel: Int,
        val border: Int,
        val shade: Int,
        val light: Boolean,
        val amoled: Boolean,
    ) {
        val fillPaint = res.fillPaint
        val strokePaint = res.strokePaint
        val textPaint = res.textPaint
        val bitmapPaint = res.bitmapPaint
        val rect = res.scratchRect
        val path = res.scratchPath

        fun roundBox(
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            r: Float,
            fill: Int,
            stroke: Int? = null,
            strokeWidth: Float = 1f,
        ) {
            rect.set(x, y, x + w, y + h)
            fillPaint.color = fill
            c.drawRoundRect(rect, r, r, fillPaint)
            if (stroke != null) {
                strokePaint.color = stroke
                strokePaint.strokeWidth = strokeWidth
                c.drawRoundRect(rect, r, r, strokePaint)
            }
        }

        fun label(
            value: String,
            x: Float,
            y: Float,
            size: Float,
            color: Int,
            weight: Int,
            maxW: Float,
            align: Paint.Align = Paint.Align.LEFT,
        ) {
            textPaint.typeface = when {
                weight >= 700 -> res.bold
                weight >= 600 -> res.semiBold
                weight >= 500 -> res.medium
                else -> res.regular
            }
            textPaint.textSize = size
            textPaint.color = color
            textPaint.textAlign = align
            var text = value.trim()
            if (textPaint.measureText(text) > maxW) {
                while (text.isNotEmpty() && textPaint.measureText("$text...") > maxW) {
                    text = text.dropLast(1)
                }
                text = "$text..."
            }
            val fm = textPaint.fontMetrics
            val baseline = y - (fm.ascent + fm.descent) / 2f
            c.drawText(text, x, baseline, textPaint)
        }

        fun center(value: String, x: Float, y: Float, size: Float, color: Int, weight: Int, maxW: Float) {
            label(value, x, y, size, color, weight, maxW, Paint.Align.CENTER)
        }

        fun right(value: String, x: Float, y: Float, size: Float, color: Int, weight: Int, maxW: Float) {
            label(value, x, y, size, color, weight, maxW, Paint.Align.RIGHT)
        }

        fun pill(x: Float, y: Float, w: Float, h: Float, text: String, tint: Int, size: Float) {
            roundBox(
                x, y, w, h, h / 2f,
                ColorUtils.setAlphaComponent(tint, 36),
                ColorUtils.setAlphaComponent(tint, 98),
                1f,
            )
            center(text, x + w / 2f, y + h / 2f, size, tint, 680, w - 8f)
        }

        fun meter(x: Float, y: Float, w: Float, fraction: Float, tint: Int, h: Float) {
            roundBox(x, y, w, h, h / 2f, border)
            roundBox(x, y, w * fraction.coerceIn(0.03f, 1f), h, h / 2f, tint)
        }

        fun dock(selected: Int) {
            roundBox(15f, 708f, 363f, 62f, 22f, panel, border)
            val sel = selected.coerceIn(0, 2)
            roundBox(20f + 119f * sel, 713f, 115f, 52f, 18f, ColorUtils.setAlphaComponent(accent, 52))
            val titles = listOf("Главная", "ЭИОС", "Профиль")
            titles.forEachIndexed { i, title ->
                val col = if (i == sel) accent else dim
                val cx = 77.5f + i * 119f
                when (i) {
                    0 -> iconHome(cx, 730f, 18f, col)
                    1 -> iconBook(cx, 730f, 18f, col)
                    else -> iconUser(cx, 730f, 18f, col)
                }
                center(title, cx, 753f, 11.5f, col, if (i == sel) 680 else 560, 100f)
            }
        }

        fun iconChevronDown(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.8f
            val r = s * 0.34f
            path.rewind()
            path.moveTo(cx - r, cy - r * 0.45f)
            path.lineTo(cx, cy + r * 0.55f)
            path.lineTo(cx + r, cy - r * 0.45f)
            c.drawPath(path, strokePaint)
        }

        fun iconChevronLeft(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.8f
            val r = s * 0.34f
            path.rewind()
            path.moveTo(cx + r * 0.5f, cy - r)
            path.lineTo(cx - r * 0.5f, cy)
            path.lineTo(cx + r * 0.5f, cy + r)
            c.drawPath(path, strokePaint)
        }

        fun iconChevronRight(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.8f
            val r = s * 0.34f
            path.rewind()
            path.moveTo(cx - r * 0.5f, cy - r)
            path.lineTo(cx + r * 0.5f, cy)
            path.lineTo(cx - r * 0.5f, cy + r)
            c.drawPath(path, strokePaint)
        }

        fun iconCheck(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 2.1f
            val r = s * 0.42f
            path.rewind()
            path.moveTo(cx - r, cy + r * 0.05f)
            path.lineTo(cx - r * 0.25f, cy + r * 0.72f)
            path.lineTo(cx + r, cy - r * 0.65f)
            c.drawPath(path, strokePaint)
        }

        fun iconDot(cx: Float, cy: Float, r: Float, col: Int) {
            fillPaint.color = col
            c.drawCircle(cx, cy, r, fillPaint)
        }

        fun iconBell(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.38f
            rect.set(cx - r * 0.85f, cy - r, cx + r * 0.85f, cy + r * 0.7f)
            c.drawArc(rect, 180f, 180f, false, strokePaint)
            c.drawLine(cx - r * 1.1f, cy + r * 0.65f, cx + r * 1.1f, cy + r * 0.65f, strokePaint)
            c.drawCircle(cx, cy + r * 0.95f, r * 0.2f, strokePaint)
        }

        fun iconCalendar(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.42f
            rect.set(cx - r, cy - r * 0.8f, cx + r, cy + r)
            c.drawRoundRect(rect, 3f, 3f, strokePaint)
            c.drawLine(cx - r, cy - r * 0.2f, cx + r, cy - r * 0.2f, strokePaint)
        }

        fun iconShare(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.42f
            c.drawLine(cx, cy + r * 0.3f, cx, cy - r * 0.85f, strokePaint)
            c.drawLine(cx - r * 0.45f, cy - r * 0.4f, cx, cy - r * 0.85f, strokePaint)
            c.drawLine(cx + r * 0.45f, cy - r * 0.4f, cx, cy - r * 0.85f, strokePaint)
            path.rewind()
            path.moveTo(cx - r, cy + r * 0.2f)
            path.lineTo(cx - r, cy + r)
            path.lineTo(cx + r, cy + r)
            path.lineTo(cx + r, cy + r * 0.2f)
            c.drawPath(path, strokePaint)
        }

        fun iconHome(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.7f
            val r = min(s, 20f) * 0.42f
            path.rewind()
            path.moveTo(cx - r, cy - r * 0.1f)
            path.lineTo(cx, cy - r)
            path.lineTo(cx + r, cy - r * 0.1f)
            path.lineTo(cx + r * 0.8f, cy + r)
            path.lineTo(cx - r * 0.8f, cy + r)
            path.close()
            c.drawPath(path, strokePaint)
        }

        fun iconBook(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.7f
            val r = min(s, 20f) * 0.42f
            rect.set(cx - r, cy - r * 0.8f, cx + r, cy + r * 0.85f)
            c.drawRoundRect(rect, 2.5f, 2.5f, strokePaint)
            c.drawLine(cx, cy - r * 0.8f, cx, cy + r * 0.85f, strokePaint)
        }

        fun iconUser(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.7f
            val r = min(s, 20f) * 0.42f
            c.drawCircle(cx, cy - r * 0.45f, r * 0.42f, strokePaint)
            rect.set(cx - r * 0.9f, cy + r * 0.1f, cx + r * 0.9f, cy + r * 1.4f)
            c.drawArc(rect, 195f, 150f, false, strokePaint)
        }

        fun iconClose(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.8f
            val r = s * 0.38f
            c.drawLine(cx - r, cy - r, cx + r, cy + r, strokePaint)
            c.drawLine(cx + r, cy - r, cx - r, cy + r, strokePaint)
        }

        fun iconDoor(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.42f
            c.drawLine(cx - r * 1.05f, cy + r, cx + r * 1.05f, cy + r, strokePaint)
            rect.set(cx - r * 0.7f, cy - r, cx + r * 0.7f, cy + r)
            c.drawRect(rect, strokePaint)
            c.drawCircle(cx + r * 0.32f, cy + r * 0.05f, 1.1f, fillPaint.apply { color = col })
        }

        fun iconLaptop(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.42f
            rect.set(cx - r * 0.85f, cy - r * 0.65f, cx + r * 0.85f, cy + r * 0.45f)
            c.drawRoundRect(rect, 2f, 2f, strokePaint)
            c.drawLine(cx - r * 1.1f, cy + r * 0.72f, cx + r * 1.1f, cy + r * 0.72f, strokePaint)
        }

        fun iconSun(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.5f
            val r = s * 0.25f
            c.drawCircle(cx, cy, r, strokePaint)
            val o = s * 0.46f
            val i = s * 0.34f
            c.drawLine(cx, cy - o, cx, cy - i, strokePaint)
            c.drawLine(cx, cy + i, cx, cy + o, strokePaint)
            c.drawLine(cx - o, cy, cx - i, cy, strokePaint)
            c.drawLine(cx + i, cy, cx + o, cy, strokePaint)
        }

        fun iconMoon(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.5f
            val r = s * 0.40f
            rect.set(cx - r, cy - r, cx + r, cy + r)
            c.drawArc(rect, -60f, 230f, false, strokePaint)
            path.rewind()
            path.moveTo(cx + r * 0.5f, cy - r * 0.86f)
            path.quadTo(cx - r * 0.05f, cy - r * 0.1f, cx + r * 0.72f, cy + r * 0.66f)
            c.drawPath(path, strokePaint)
        }

        fun iconBolt(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.5f
            val r = s * 0.42f
            path.rewind()
            path.moveTo(cx + r * 0.15f, cy - r)
            path.lineTo(cx - r * 0.65f, cy + r * 0.08f)
            path.lineTo(cx + r * 0.05f, cy + r * 0.08f)
            path.lineTo(cx - r * 0.15f, cy + r)
            path.lineTo(cx + r * 0.65f, cy - r * 0.08f)
            path.lineTo(cx - r * 0.05f, cy - r * 0.08f)
            path.close()
            c.drawPath(path, strokePaint)
        }

        fun iconPencil(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.5f
            val r = s * 0.40f
            path.rewind()
            path.moveTo(cx - r, cy + r)
            path.lineTo(cx - r * 0.8f, cy + r * 0.35f)
            path.lineTo(cx + r * 0.45f, cy - r * 0.9f)
            path.lineTo(cx + r, cy - r * 0.35f)
            path.lineTo(cx - r * 0.25f, cy + r * 0.9f)
            path.close()
            c.drawPath(path, strokePaint)
        }

        fun iconCap(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.5f
            val r = s * 0.44f
            path.rewind()
            path.moveTo(cx, cy - r * 0.65f)
            path.lineTo(cx + r, cy - r * 0.1f)
            path.lineTo(cx, cy + r * 0.45f)
            path.lineTo(cx - r, cy - r * 0.1f)
            path.close()
            c.drawPath(path, strokePaint)
            c.drawLine(cx - r * 0.55f, cy + r * 0.2f, cx - r * 0.55f, cy + r * 0.72f, strokePaint)
            c.drawLine(cx + r * 0.55f, cy + r * 0.2f, cx + r * 0.55f, cy + r * 0.72f, strokePaint)
        }

        fun iconChat(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.5f
            val r = s * 0.42f
            rect.set(cx - r, cy - r * 0.78f, cx + r, cy + r * 0.52f)
            c.drawRoundRect(rect, 3f, 3f, strokePaint)
            path.rewind()
            path.moveTo(cx - r * 0.45f, cy + r * 0.52f)
            path.lineTo(cx - r * 0.65f, cy + r * 0.95f)
            path.lineTo(cx, cy + r * 0.52f)
            c.drawPath(path, strokePaint)
        }

        fun iconRefresh(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.42f
            rect.set(cx - r, cy - r, cx + r, cy + r)
            c.drawArc(rect, -35f, 265f, false, strokePaint)
            path.rewind()
            path.moveTo(cx + r * 0.28f, cy - r * 0.92f)
            path.lineTo(cx + r * 0.88f, cy - r * 0.56f)
            path.lineTo(cx + r * 0.34f, cy - r * 0.16f)
            c.drawPath(path, strokePaint)
        }

        fun iconExit(cx: Float, cy: Float, s: Float, col: Int) {
            strokePaint.color = col
            strokePaint.strokeWidth = 1.6f
            val r = s * 0.42f
            path.rewind()
            path.moveTo(cx - r * 0.15f, cy - r)
            path.lineTo(cx - r * 0.95f, cy - r)
            path.lineTo(cx - r * 0.95f, cy + r)
            path.lineTo(cx - r * 0.15f, cy + r)
            c.drawPath(path, strokePaint)
            c.drawLine(cx - r * 0.2f, cy, cx + r, cy, strokePaint)
            path.rewind()
            path.moveTo(cx + r * 0.45f, cy - r * 0.48f)
            path.lineTo(cx + r, cy)
            path.lineTo(cx + r * 0.45f, cy + r * 0.48f)
            c.drawPath(path, strokePaint)
        }
    }
}
