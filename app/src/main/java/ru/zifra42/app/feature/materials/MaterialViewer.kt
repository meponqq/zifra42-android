package ru.zifra42.app.feature.materials

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraSpacing
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.math.roundToInt

private const val MAX_PDF_PAGES = 60
private const val MAX_IMAGE_DIMENSION = 4096

sealed interface MaterialSource {
    val displayName: String
    val mimeType: String?

    data class Asset(
        val path: String,
        override val displayName: String,
        override val mimeType: String = "application/pdf",
    ) : MaterialSource

    data class LocalUri(
        val uri: Uri,
        override val displayName: String,
        override val mimeType: String?,
    ) : MaterialSource
}

private enum class MaterialKind { PDF, IMAGE }

private data class LoadedMaterial(
    val kind: MaterialKind,
    val pages: List<ImageBitmap>,
)

private sealed interface MaterialViewerState {
    data object Loading : MaterialViewerState
    data class Ready(val material: LoadedMaterial) : MaterialViewerState
    data class Error(val message: String) : MaterialViewerState
}

/**
 * Полноэкранный просмотр локального PDF или изображения. Для PDF используется
 * системный PdfRenderer, поэтому сторонняя PDF-библиотека не нужна.
 * Скачивание и ShareSheet работают только с реальным файлом/URI, а не с
 * выдуманным сетевым адресом.
 */
@Composable
fun MaterialViewerDialog(
    source: MaterialSource,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        MaterialViewerScreen(source = source, onClose = onDismiss)
    }
}

@Composable
fun MaterialViewerScreen(
    source: MaterialSource,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val scope = rememberCoroutineScope()
    var state by remember(source) { mutableStateOf<MaterialViewerState>(MaterialViewerState.Loading) }

    LaunchedEffect(source) {
        state = try {
            MaterialViewerState.Ready(loadMaterial(context.applicationContext, source))
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            MaterialViewerState.Error("Файл недоступен или формат не поддерживается.")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = ZifraSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = ZifraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.xs),
        ) {
            ZifraIconButton(
                icon = ZifraIcons.Close,
                contentDescription = "Закрыть просмотр",
                onClick = onClose,
                tint = colors.textPrimary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (state is MaterialViewerState.Ready) "Просмотр материала" else "Открываем…",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
            ZifraIconButton(
                icon = ZifraIcons.Download,
                contentDescription = "Скачать материал",
                onClick = {
                    scope.launch {
                        val message = try {
                            saveToDownloads(context.applicationContext, source)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Throwable) {
                            "Не удалось сохранить файл"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                },
                tint = colors.textSecondary,
            )
            ZifraIconButton(
                icon = ZifraIcons.Share,
                contentDescription = "Поделиться материалом",
                onClick = { shareMaterial(context, source) },
                tint = colors.textSecondary,
            )
        }
        when (val current = state) {
            MaterialViewerState.Loading -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.accent)
            }
            is MaterialViewerState.Error -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                ZifraEmptyState(
                    icon = ZifraIcons.Warning,
                    title = "Не удалось открыть материал",
                    message = current.message,
                    actionLabel = "Закрыть",
                    onAction = onClose,
                )
            }
            is MaterialViewerState.Ready -> {
                val pages = current.material.pages
                var pageIndex by remember(source) { mutableIntStateOf(0) }
                if (pages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("В документе нет страниц", color = colors.textSecondary)
                    }
                } else {
                    key(pageIndex) {
                        ZoomablePage(
                            page = pages[pageIndex.coerceIn(0, pages.lastIndex)],
                            modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                        )
                    }
                }
                if (pages.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = ZifraSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        ZifraIconButton(
                            icon = ZifraIcons.ChevronLeft,
                            contentDescription = "Предыдущая страница",
                            onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                            enabled = pageIndex > 0,
                            tint = colors.textSecondary,
                        )
                        Text(
                            text = "${pageIndex + 1} / ${pages.size}",
                            modifier = Modifier.padding(horizontal = ZifraSpacing.lg),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                        )
                        ZifraIconButton(
                            icon = ZifraIcons.ChevronRight,
                            contentDescription = "Следующая страница",
                            onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pages.lastIndex) },
                            enabled = pageIndex < pages.lastIndex,
                            tint = colors.textSecondary,
                        )
                    }
                } else {
                    Spacer(Modifier.height(ZifraSpacing.sm))
                }
            }
        }
    }
}

@Composable
private fun ZoomablePage(
    page: ImageBitmap,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val scope = rememberCoroutineScope()
    val scale = remember(page) { Animatable(1f) }
    val offsetX = remember(page) { Animatable(0f) }
    val offsetY = remember(page) { Animatable(0f) }
    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (scale.value * zoomChange).coerceIn(1f, 5f)
        scope.launch {
            scale.snapTo(next)
            if (next <= 1f) {
                offsetX.snapTo(0f)
                offsetY.snapTo(0f)
            } else {
                offsetX.snapTo(offsetX.value + panChange.x)
                offsetY.snapTo(offsetY.value + panChange.y)
            }
        }
    }
    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(page, animationsEnabled) {
                detectTapGestures(
                    onDoubleTap = {
                        val targetScale = if (scale.value > 1f) 1f else 2.5f
                        scope.launch {
                            if (animationsEnabled) {
                                val spec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                launch { scale.animateTo(targetScale, spec) }
                                launch { offsetX.animateTo(0f, spec) }
                                launch { offsetY.animateTo(0f, spec) }
                            } else {
                                scale.snapTo(targetScale)
                                offsetX.snapTo(0f)
                                offsetY.snapTo(0f)
                            }
                        }
                    },
                )
            }
            .transformable(transformableState),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = page,
            contentDescription = "Страница документа. Двойное нажатие меняет масштаб.",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    translationX = offsetX.value
                    translationY = offsetY.value
                }
                .padding(8.dp),
        )
    }
}

private suspend fun loadMaterial(context: Context, source: MaterialSource): LoadedMaterial =
    withContext(Dispatchers.IO) {
        val name = source.displayName.lowercase()
        val mime = source.mimeType?.lowercase().orEmpty()
        when {
            mime.contains("pdf") || name.endsWith(".pdf") -> LoadedMaterial(
                kind = MaterialKind.PDF,
                pages = loadPdfPages(context, source),
            )
            mime.startsWith("image/") ||
                name.endsWith(".png") ||
                name.endsWith(".jpg") ||
                name.endsWith(".jpeg") ||
                name.endsWith(".webp") -> LoadedMaterial(
                kind = MaterialKind.IMAGE,
                pages = listOf(loadImagePage(context, source)),
            )
            else -> throw IOException("Unsupported material type")
        }
    }

private fun materialAssetFile(context: Context, source: MaterialSource.Asset): File {
    val directory = File(context.cacheDir, "materials").apply { mkdirs() }
    val fileName = source.path.substringAfterLast('/').ifBlank { "material.pdf" }
    val file = File(directory, fileName)
    // Всегда обновляем копию: иначе после обновления APK пользователь увидит
    // старый встроенный файл из cacheDir.
    context.assets.open(source.path).use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}

private fun openMaterialInput(context: Context, source: MaterialSource): InputStream = when (source) {
    is MaterialSource.Asset -> context.assets.open(source.path)
    is MaterialSource.LocalUri -> context.contentResolver.openInputStream(source.uri)
        ?: throw IOException("Content resolver returned no stream")
}

private fun loadPdfPages(context: Context, source: MaterialSource): List<ImageBitmap> {
    val descriptor: ParcelFileDescriptor = when (source) {
        is MaterialSource.Asset ->
            ParcelFileDescriptor.open(materialAssetFile(context, source), ParcelFileDescriptor.MODE_READ_ONLY)
        is MaterialSource.LocalUri ->
            context.contentResolver.openFileDescriptor(source.uri, "r")
                ?: throw IOException("Content resolver returned no descriptor")
    }
    val renderer = PdfRenderer(descriptor)
    return try {
        val count = minOf(renderer.pageCount, MAX_PDF_PAGES)
        val pages = ArrayList<ImageBitmap>(count)
        for (index in 0 until count) {
            renderer.openPage(index).use { page ->
                val width = 1400
                val height = (width * page.height.toFloat() / page.width).roundToInt().coerceAtLeast(1)
                val bitmap = createBitmap(width, height)
                bitmap.eraseColor(AndroidColor.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                pages += bitmap.asImageBitmap()
            }
        }
        pages
    } finally {
        renderer.close()
        descriptor.close()
    }
}

private fun loadImagePage(context: Context, source: MaterialSource): ImageBitmap {
    val original = openMaterialInput(context, source).use { input -> BitmapFactory.decodeStream(input) }
        ?: throw IOException("Image could not be decoded")
    val largest = maxOf(original.width, original.height)
    val bitmap = if (largest > MAX_IMAGE_DIMENSION) {
        val ratio = MAX_IMAGE_DIMENSION.toFloat() / largest
        original.scale(
            (original.width * ratio).roundToInt().coerceAtLeast(1),
            (original.height * ratio).roundToInt().coerceAtLeast(1),
            true,
        )
    } else {
        original
    }
    return bitmap.asImageBitmap()
}

private fun shareMaterial(context: Context, source: MaterialSource) {
    try {
        val uri = when (source) {
            is MaterialSource.Asset -> FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                materialAssetFile(context, source),
            )
            is MaterialSource.LocalUri -> source.uri
        }
        val mime = source.mimeType ?: when {
            source.displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            else -> "image/*"
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, source.displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Поделиться материалом"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Не найдено приложение для отправки", Toast.LENGTH_SHORT).show()
    } catch (_: IllegalArgumentException) {
        Toast.makeText(context, "Не удалось подготовить файл", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun saveToDownloads(context: Context, source: MaterialSource): String =
    withContext(Dispatchers.IO) {
        val mime = source.mimeType ?: when {
            source.displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            else -> "application/octet-stream"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, source.displayName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Zifra 42")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("MediaStore insert failed")
            try {
                val output = resolver.openOutputStream(uri) ?: throw IOException("MediaStore stream failed")
                output.use { target ->
                    openMaterialInput(context, source).use { input -> input.copyTo(target) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
            "Сохранено в Загрузки/Zifra 42"
        } else {
            val directory = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                "Zifra 42",
            ).apply { mkdirs() }
            val target = File(directory, source.displayName)
            openMaterialInput(context, source).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            "Сохранено: ${target.absolutePath}"
        }
    }
