package ru.zifra42.app.feature.profile

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.designsystem.ZifraCustomBackgroundLayer
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSlider
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.zifraWallpaperCardAlpha
import ru.zifra42.app.core.model.BackgroundScaleMode
import ru.zifra42.app.core.model.CustomBackgroundConfig
import ru.zifra42.app.core.storage.CustomBackgroundStorage
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Custom photo, animated WebP, or GIF wallpaper studio:
 * - Portrait live phone preview matching real screen aspect ratio (drag pan + double-tap center),
 * - Quick presets (`Яркий`, `Баланс`, `Мягкий`) + Glass/Solid card opacity toggle,
 * - Auto-extracted accent swatches from the wallpaper (`Подбор акцента`),
 * - Precision `ZifraSlider`s with haptic detents, tap-value reset, and commit-on-release.
 */
/**
 * Custom accent color picker ported from the Mini App `ColorSpectrumGraph` concept:
 * HSL hue spectrum slider + curated presets + live WCAG contrast badge.
 */
@Composable
internal fun CustomAccentSpectrumSection(
    activeHex: String?,
    onSelectHex: (String?) -> Unit,
) {
    val colors = LocalZifraColors.current
    val baseHue = remember(activeHex, colors.accent) {
        val c = ZifraColors.parseHexColor(activeHex) ?: colors.accent
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(
            android.graphics.Color.rgb(
                (c.red * 255).toInt(),
                (c.green * 255).toInt(),
                (c.blue * 255).toInt(),
            ),
            hsv,
        )
        hsv[0]
    }
    var hue by remember(activeHex) { mutableFloatStateOf(baseHue) }
    val previewRgb = android.graphics.Color.HSVToColor(
        floatArrayOf(hue, if (colors.isLight) 0.72f else 0.56f, if (colors.isLight) 0.62f else 0.94f),
    )
    val previewHex = String.format(Locale.US, "#%06X", previewRgb and 0xFFFFFF)
    val previewColor = ZifraColors.parseHexColor(previewHex) ?: colors.accent
    val contrast = ZifraColors.contrastRatio(previewColor, colors.surface)
    val hueBrush = remember {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFFF5F6D),
                Color(0xFFFFC371),
                Color(0xFF9ECE6A),
                Color(0xFF4CC3C8),
                Color(0xFF86AEFF),
                Color(0xFFCFAFF8),
                Color(0xFFFF6B9E),
                Color(0xFFFF5F6D),
            ),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        HorizontalDivider(color = colors.divider)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Свой цвет акцента",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (activeHex != null && contrast < 4.5f) {
                Text(
                    text = "Контраст выровнен",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            if (activeHex != null) {
                Text(
                    text = "По теме",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.accent,
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .clickable { onSelectHex(null) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        ZifraSlider(
            value = hue,
            onValueChange = { hue = it },
            onValueChangeFinished = {
                val argb = android.graphics.Color.HSVToColor(
                    floatArrayOf(hue, if (colors.isLight) 0.72f else 0.56f, if (colors.isLight) 0.62f else 0.94f),
                )
                onSelectHex(String.format(Locale.US, "#%06X", argb and 0xFFFFFF))
            },
            valueRange = 0f..360f,
            trackBrush = hueBrush,
            thumbColorOverride = previewColor,
        )
        val presets = listOf("#F4F4F5", "#E6D8C5", "#86CFA9", "#FF917A", "#EBBCBA", "#CFAFF8", "#FCD34D")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            presets.forEach { hex ->
                val c = ZifraColors.parseHexColor(hex) ?: return@forEach
                val selected = activeHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectHex(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 30.dp else 26.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.textPrimary else colors.border,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Dedicated full-screen wallpaper editor subscreen (`ProfileSection.WALLPAPER_EDITOR`).
 * Provides generous live portrait preview, drag-to-pan, double-tap reset, presets,
 * extracted accent dots, zoom/blur/dim sliders, and explicit Save / Cancel / Reset actions.
 */
@Composable
internal fun WallpaperEditorSubScreen(
    initialConfig: CustomBackgroundConfig,
    onSave: (CustomBackgroundConfig) -> Unit,
    onClear: () -> Unit,
    onCancel: () -> Unit,
    onPickAccent: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var importJob by remember { mutableStateOf<Job?>(null) }
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    val latestDraft by rememberUpdatedState(draft)

    val fileExists = remember(draft.path) { draft.path.isNotBlank() && File(draft.path).isFile }
    val hasValidBg = draft.active && fileExists

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importJob?.cancel()
        importing = true
        importJob = scope.launch {
            val res = CustomBackgroundStorage.importFromUri(context, uri)
            importing = false
            res.onSuccess { saved ->
                val recommendedDim = if (saved.imageLuminance > 0.62f && !colors.isLight) 0.76f else 0.68f
                draft = latestDraft.copy(
                    path = saved.absolutePath,
                    isGif = saved.isAnimated,
                    zoom = 1f,
                    offsetX = 0f,
                    offsetY = 0f,
                    dimAlpha = recommendedDim,
                    imageLuminance = saved.imageLuminance,
                    extractedAccents = saved.extractedAccents,
                )
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.message ?: "Не удалось загрузить файл",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = ZifraSpacing.screenHorizontal,
            end = ZifraSpacing.screenHorizontal,
            top = ZifraSpacing.md,
            bottom = ZifraSpacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
    ) {
        item(key = "editor-header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.background.copy(alpha = 0.78f),
                border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(ZifraShapes.control)
                            .clickable(onClick = onCancel)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Отмена",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                        )
                    }
                    Text(
                        text = "Редактор фона",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(ZifraShapes.control)
                            .clickable {
                                if (hasValidBg) onSave(draft) else onCancel()
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Сохранить",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (hasValidBg) colors.accent else colors.textSecondary,
                        )
                    }
                }
            }
        }

        item(key = "editor-preview") {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .height(310.dp)
                        .aspectRatio(0.56f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.background)
                        .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                        .pointerInput(hasValidBg) {
                            if (!hasValidBg) return@pointerInput
                            detectTapGestures(
                                onDoubleTap = {
                                    draft = latestDraft.copy(offsetX = 0f, offsetY = 0f, zoom = 1f)
                                },
                            )
                        }
                        .pointerInput(hasValidBg) {
                            if (!hasValidBg) return@pointerInput
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dx = dragAmount.x / (size.width.coerceAtLeast(1) * 0.45f)
                                val dy = dragAmount.y / (size.height.coerceAtLeast(1) * 0.45f)
                                draft = latestDraft.copy(
                                    offsetX = (latestDraft.offsetX + dx).coerceIn(-1f, 1f),
                                    offsetY = (latestDraft.offsetY + dy).coerceIn(-1f, 1f),
                                )
                            }
                        },
                ) {
                    if (hasValidBg) {
                        ZifraCustomBackgroundLayer(config = draft)
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 12.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface.copy(alpha = if (hasValidBg) zifraWallpaperCardAlpha(colors, draft.glassCards) else 1f),
                        border = BorderStroke(0.5.dp, colors.border.copy(alpha = 0.72f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Математический анализ",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "09:55-11:10 · 1312",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (!hasValidBg) {
                        Text(
                            text = "Выберите фото, WebP или GIF",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp),
                        )
                    } else {
                        Text(
                            text = if (draft.isGif) "GIF" else "Фото",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(ZifraShapes.tiny)
                                .background(colors.background.copy(alpha = 0.76f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        item(key = "editor-actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                ZifraButton(
                    text = if (importing) "Загрузка..." else if (hasValidBg) "Сменить файл" else "Выбрать фото / GIF",
                    onClick = {
                        if (!importing) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    },
                    leadingIcon = ZifraIcons.Gallery,
                    style = if (hasValidBg) ZifraButtonStyle.SECONDARY else ZifraButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f),
                )
                if (hasValidBg) {
                    ZifraButton(
                        text = "Сбросить",
                        onClick = {
                            importJob?.cancel()
                            importing = false
                            scope.launch {
                                CustomBackgroundStorage.clear(context)
                                onClear()
                            }
                        },
                        style = ZifraButtonStyle.GHOST,
                    )
                }
            }
        }

        if (hasValidBg) {
            item(key = "editor-presets") {
                ZifraCard {
                    Column(
                        modifier = Modifier.padding(ZifraSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                    ) {
                        Text(
                            text = "Быстрые стили",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                Triple("Яркий", 0.42f, 0f),
                                Triple("Баланс", 0.70f, 8f),
                                Triple("Мягкий", 0.80f, 16f),
                            ).forEach { (label, dim, blur) ->
                                val active = kotlin.math.abs(draft.dimAlpha - dim) < 0.04f &&
                                    kotlin.math.abs(draft.blurDp - blur) < 1.5f
                                Surface(
                                    onClick = { draft = draft.copy(dimAlpha = dim, blurDp = blur) },
                                    modifier = Modifier.weight(1f),
                                    shape = ZifraShapes.control,
                                    color = if (active) colors.surfaceSelected else colors.surfaceElevated,
                                    border = BorderStroke(
                                        if (active) 1.dp else 0.5.dp,
                                        if (active) colors.accent.copy(alpha = 0.6f) else colors.border,
                                    ),
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (active) colors.textPrimary else colors.textSecondary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                        if (draft.extractedAccents.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Цвета из фона",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                draft.extractedAccents.forEach { hex ->
                                    val swatchColor = ZifraColors.parseHexColor(hex) ?: return@forEach
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onPickAccent(hex) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(1.5.dp, colors.border, CircleShape),
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = colors.divider)
                        SettingLabel("Масштабирование")
                        ZifraSegmentedControl(
                            options = BackgroundScaleMode.entries,
                            selected = draft.scaleMode,
                            label = { it.title },
                            onSelect = { draft = draft.copy(scaleMode = it) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SettingLabel("Карточки поверх фона")
                        ZifraSegmentedControl(
                            options = listOf(true, false),
                            selected = draft.glassCards,
                            label = { if (it) "Полупрозрачные" else "Плотные" },
                            onSelect = { draft = draft.copy(glassCards = it) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        PrecisionSliderRow(
                            label = "Увеличение",
                            valueLabel = "${(draft.zoom * 100f).roundToInt()}%",
                            value = draft.zoom,
                            valueRange = 1f..2.2f,
                            detentValues = listOf(1f, 1.5f, 2f),
                            onValueChange = { draft = draft.copy(zoom = it) },
                            onValueChangeFinished = {},
                            onReset = { draft = draft.copy(zoom = 1f, offsetX = 0f, offsetY = 0f) },
                        )
                        PrecisionSliderRow(
                            label = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Размытие" else "Размытие (Android 12+)",
                            valueLabel = "${draft.blurDp.roundToInt()} dp",
                            value = draft.blurDp,
                            valueRange = 0f..28f,
                            detentValues = listOf(0f, 8f, 16f),
                            onValueChange = { draft = draft.copy(blurDp = it) },
                            onValueChangeFinished = {},
                            onReset = { draft = draft.copy(blurDp = 8f) },
                        )
                        PrecisionSliderRow(
                            label = "Затемнение",
                            valueLabel = "${(draft.dimAlpha * 100f).roundToInt()}%",
                            value = draft.dimAlpha,
                            valueRange = 0f..0.88f,
                            detentValues = listOf(0.42f, 0.70f, 0.80f),
                            onValueChange = { draft = draft.copy(dimAlpha = it) },
                            onValueChangeFinished = {},
                            onReset = { draft = draft.copy(dimAlpha = 0.70f) },
                        )
                        if (draft.isGif) {
                            HorizontalDivider(color = colors.divider)
                            ToggleRow(
                                title = "Анимировать GIF / WebP",
                                subtitle = "Выключите для экономии заряда",
                                checked = draft.animateGif,
                                onCheckedChange = { draft = draft.copy(animateGif = it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrecisionSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    detentValues: List<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueLabel,
                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium).copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                modifier = Modifier
                    .clip(ZifraShapes.tiny)
                    .clickable(onClick = onReset)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        ZifraSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = { onValueChangeFinished() },
            valueRange = valueRange,
            detentValues = detentValues,
        )
    }
}
