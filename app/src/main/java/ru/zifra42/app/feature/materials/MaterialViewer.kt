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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import android.util.LruCache
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.roundToInt

private const val MAX_IMAGE_DIMENSION = 4096
private const val PDF_CACHE_MAX_PAGES = 5
private const val MAX_REMOTE_BYTES = 25L * 1024L * 1024L

internal fun isTrustedMaterialUrl(url: String, apiBaseUrl: String = BuildConfig.API_BASE_URL): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    val base = apiBaseUrl.toHttpUrlOrNull() ?: return false
    if (parsed.scheme != "https") return false
    if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
    return parsed.host.equals(base.host, ignoreCase = true)
}

internal fun sanitizeMaterialFileName(raw: String, fallback: String = "material.pdf"): String {
    val base = raw.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[\\u0000-\\u001F<>:\"|?*]"), "_")
        .trim()
        .trimStart('.')
    if (base.isEmpty() || base == "." || base == "..") return fallback
    return base.take(120)
}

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

    data class Remote(
        val url: String,
        override val displayName: String,
        override val mimeType: String? = null,
        val sessionToken: String? = null,
    ) : MaterialSource
}

private class PdfDocumentSession(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) : Closeable {
    private val lock = ReentrantLock()
    private val cache = LruCache<Int, ImageBitmap>(PDF_CACHE_MAX_PAGES)
    @Volatile private var closed = false
    val pageCount: Int = renderer.pageCount

    suspend fun renderPage(index: Int): ImageBitmap = withContext(Dispatchers.IO) {
        lock.withLock {
            if (closed) throw IOException("PDF session closed")
            val clamped = index.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            cache.get(clamped)?.let { return@withLock it }
            renderer.openPage(clamped).use { page ->
                val width = 1400
                val height = (width * page.height.toFloat() / page.width).roundToInt().coerceAtLeast(1)
                val bitmap = createBitmap(width, height)
                bitmap.eraseColor(AndroidColor.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val image = bitmap.asImageBitmap()
                cache.put(clamped, image)
                image
            }
        }
    }

    override fun close() {
        lock.withLock {
            if (closed) return
            closed = true
            cache.evictAll()
            runCatching { renderer.close() }
            runCatching { descriptor.close() }
        }
    }
}

private sealed interface LoadedMaterial : Closeable {
    val pageCount: Int

    class Pdf(
        val session: PdfDocumentSession,
        val initialPage: ImageBitmap? = null,
    ) : LoadedMaterial {
        override val pageCount: Int get() = session.pageCount
        override fun close() = session.close()
    }

    class SingleImage(val image: ImageBitmap) : LoadedMaterial {
        override val pageCount: Int get() = 1
        override fun close() = Unit
    }
}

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

    DisposableEffect(state) {
        val ready = state as? MaterialViewerState.Ready
        onDispose { ready?.material?.close() }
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
                    text = when (val current = state) {
                        is MaterialViewerState.Ready -> when (current.material) {
                            is LoadedMaterial.Pdf -> "PDF · ${current.material.pageCount} стр."
                            is LoadedMaterial.SingleImage -> "Изображение"
                        }
                        is MaterialViewerState.Error -> "Ошибка открытия"
                        MaterialViewerState.Loading -> "Открываем…"
                    },
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                    color = colors.textSecondary,
                )
            }
            ZifraIconButton(
                icon = ZifraIcons.Link,
                contentDescription = "Открыть в другом приложении",
                onClick = {
                    scope.launch { openMaterialExternally(context, source) }
                },
                tint = colors.textSecondary,
            )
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
                onClick = {
                    scope.launch { shareMaterial(context, source) }
                },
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
                val material = current.material
                val totalPages = material.pageCount
                var pageIndex by remember(source) { mutableIntStateOf(0) }
                var renderedPage by remember(material, pageIndex) {
                    mutableStateOf(
                        when {
                            material is LoadedMaterial.SingleImage -> material.image
                            material is LoadedMaterial.Pdf && pageIndex == 0 -> material.initialPage
                            else -> null
                        },
                    )
                }
                var pageError by remember(material, pageIndex) { mutableStateOf<String?>(null) }

                if (material is LoadedMaterial.Pdf && totalPages > 0) {
                    LaunchedEffect(material, pageIndex) {
                        pageError = null
                        if (pageIndex == 0 && material.initialPage != null && renderedPage != null) {
                            if (totalPages > 1) {
                                runCatching { material.session.renderPage(1) }
                            }
                            return@LaunchedEffect
                        }
                        try {
                            renderedPage = material.session.renderPage(pageIndex)
                            if (pageIndex + 1 < totalPages) {
                                runCatching { material.session.renderPage(pageIndex + 1) }
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Throwable) {
                            pageError = "Не удалось отобразить страницу ${pageIndex + 1}."
                        }
                    }
                }

                val currentBitmap = renderedPage
                if (totalPages <= 0) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("В документе нет страниц", color = colors.textSecondary)
                    }
                } else if (pageError != null) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(pageError.orEmpty(), color = colors.error)
                    }
                } else if (currentBitmap == null) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                } else {
                    key(pageIndex) {
                        ZoomablePage(
                            page = currentBitmap,
                            pageDescription = "Страница документа ${pageIndex + 1} из $totalPages",
                            onSwipePrev = if (pageIndex > 0) {
                                { pageIndex = (pageIndex - 1).coerceAtLeast(0) }
                            } else null,
                            onSwipeNext = if (pageIndex < totalPages - 1) {
                                { pageIndex = (pageIndex + 1).coerceAtMost(totalPages - 1) }
                            } else null,
                            modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                        )
                    }
                }
                if (totalPages > 1) {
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
                            text = "${pageIndex + 1} / $totalPages",
                            modifier = Modifier.padding(horizontal = ZifraSpacing.lg),
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                            color = colors.textSecondary,
                        )
                        ZifraIconButton(
                            icon = ZifraIcons.ChevronRight,
                            contentDescription = "Следующая страница",
                            onClick = { pageIndex = (pageIndex + 1).coerceAtMost(totalPages - 1) },
                            enabled = pageIndex < totalPages - 1,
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
    pageDescription: String,
    modifier: Modifier = Modifier,
    onSwipePrev: (() -> Unit)? = null,
    onSwipeNext: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val scope = rememberCoroutineScope()
    val scale = remember(page) { Animatable(1f) }
    val offsetX = remember(page) { Animatable(0f) }
    val offsetY = remember(page) { Animatable(0f) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(rawX: Float, rawY: Float, targetScale: Float): Pair<Float, Float> {
        if (targetScale <= 1f) return 0f to 0f
        val maxX = (viewportSize.width * (targetScale - 1f)) / 2f
        val maxY = (viewportSize.height * (targetScale - 1f)) / 2f
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { viewportSize = it }
            .pointerInput(page, onSwipePrev, onSwipeNext) {
                var totalDrag = 0f
                val threshold = 72.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragCancel = { totalDrag = 0f },
                    onDragEnd = {
                        if (scale.value <= 1.02f) {
                            when {
                                totalDrag > threshold -> onSwipePrev?.invoke()
                                totalDrag < -threshold -> onSwipeNext?.invoke()
                            }
                        }
                        totalDrag = 0f
                    },
                ) { _, dragAmount ->
                    if (scale.value <= 1.02f) {
                        totalDrag += dragAmount
                    }
                }
            }
            .pointerInput(page, animationsEnabled) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        val prevScale = scale.value
                        val targetScale = if (prevScale > 1.05f) 1f else 2.5f
                        val (tx, ty) = if (targetScale <= 1f) {
                            0f to 0f
                        } else {
                            val cx = viewportSize.width / 2f
                            val cy = viewportSize.height / 2f
                            val ratio = targetScale / prevScale
                            clampOffset(
                                (offsetX.value + (cx - tapOffset.x)) * ratio - (cx - tapOffset.x),
                                (offsetY.value + (cy - tapOffset.y)) * ratio - (cy - tapOffset.y),
                                targetScale,
                            )
                        }
                        scope.launch {
                            if (animationsEnabled) {
                                val spec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                launch { scale.animateTo(targetScale, spec) }
                                launch { offsetX.animateTo(tx, spec) }
                                launch { offsetY.animateTo(ty, spec) }
                            } else {
                                scale.snapTo(targetScale)
                                offsetX.snapTo(tx)
                                offsetY.snapTo(ty)
                            }
                        }
                    },
                )
            }
            .pointerInput(page) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val prevScale = scale.value
                    val nextScale = (prevScale * zoom).coerceIn(1f, 5f)
                    val ratio = nextScale / prevScale
                    val cx = viewportSize.width / 2f
                    val cy = viewportSize.height / 2f
                    val rawX = (offsetX.value + pan.x + (cx - centroid.x) * (1f - 1f / ratio)) * ratio
                    val rawY = (offsetY.value + pan.y + (cy - centroid.y) * (1f - 1f / ratio)) * ratio
                    val (clampedX, clampedY) = if (nextScale <= 1.01f) {
                        0f to 0f
                    } else {
                        clampOffset(rawX, rawY, nextScale)
                    }
                    scope.launch {
                        scale.snapTo(nextScale)
                        offsetX.snapTo(clampedX)
                        offsetY.snapTo(clampedY)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = page,
            contentDescription = pageDescription,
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
                .padding(8.dp)
                .border(0.5.dp, colors.border),
        )
    }
}

private suspend fun loadMaterial(context: Context, source: MaterialSource): LoadedMaterial =
    withContext(Dispatchers.IO) {
        val name = source.displayName.lowercase()
        val mime = source.mimeType?.lowercase().orEmpty()
        when {
            mime.contains("pdf") || name.endsWith(".pdf") -> {
                val session = openPdfSession(context, source)
                val firstPage = if (session.pageCount > 0) {
                    runCatching { session.renderPage(0) }.getOrNull()
                } else {
                    null
                }
                LoadedMaterial.Pdf(session = session, initialPage = firstPage)
            }
            mime.startsWith("image/") ||
                name.endsWith(".png") ||
                name.endsWith(".jpg") ||
                name.endsWith(".jpeg") ||
                name.endsWith(".webp") -> LoadedMaterial.SingleImage(
                image = loadImagePage(context, source),
            )
            else -> throw IOException("Unsupported material type")
        }
    }

private fun materialAssetFile(context: Context, source: MaterialSource.Asset): File {
    val directory = File(context.cacheDir, "materials").apply { mkdirs() }
    val fileName = sanitizeMaterialFileName(source.path, fallback = "material.pdf")
    val file = File(directory, fileName)
    if (file.canonicalFile.parentFile != directory.canonicalFile) {
        throw IOException("Unsafe material cache path")
    }
    // Всегда обновляем копию: иначе после обновления APK пользователь увидит
    // старый встроенный файл из cacheDir.
    context.assets.open(source.path).use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}

private fun sha256Prefix16(value: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return digest.take(8).joinToString("") { "%02x".format(it) }
}

private val fallbackRemoteClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}

private fun materialRemoteFile(context: Context, source: MaterialSource.Remote): File {
    if (!isTrustedMaterialUrl(source.url)) {
        throw IOException("Untrusted material host")
    }
    val directory = File(context.cacheDir, "materials_remote").apply { mkdirs() }
    val safeName = sanitizeMaterialFileName(source.displayName, fallback = "material.pdf")
    val file = File(directory, "${sha256Prefix16(source.url)}_$safeName")
    if (file.canonicalFile.parentFile != directory.canonicalFile) {
        throw IOException("Unsafe material cache path")
    }
    if (file.exists() && file.length() > 0L) {
        return file
    }

    val client = (context.applicationContext as? ZifraApplication)?.container?.okHttpClient
        ?: fallbackRemoteClient
    val reqBuilder = Request.Builder().url(source.url)
    source.sessionToken?.takeIf(String::isNotBlank)?.let { token ->
        reqBuilder.header("X-Session-Token", token)
    }
    val tmpFile = File(directory, "${file.name}.part")
    if (tmpFile.canonicalFile.parentFile != directory.canonicalFile) {
        throw IOException("Unsafe material temp path")
    }
    try {
        client.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Material download failed: HTTP ${response.code}")
            }
            val body = response.body
            val contentLength = body.contentLength()
            if (contentLength > MAX_REMOTE_BYTES) {
                throw IOException("Material exceeds 25 MB limit")
            }
            body.byteStream().use { input ->
                tmpFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_REMOTE_BYTES) {
                            throw IOException("Material exceeds 25 MB limit")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
        }
        if (file.exists()) file.delete()
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
        return file
    } catch (error: Throwable) {
        tmpFile.delete()
        throw error
    }
}

private fun openMaterialInput(context: Context, source: MaterialSource): InputStream = when (source) {
    is MaterialSource.Asset -> context.assets.open(source.path)
    is MaterialSource.LocalUri -> context.contentResolver.openInputStream(source.uri)
        ?: throw IOException("Content resolver returned no stream")
    is MaterialSource.Remote -> materialRemoteFile(context, source).inputStream()
}

private fun openPdfSession(context: Context, source: MaterialSource): PdfDocumentSession {
    val descriptor: ParcelFileDescriptor = when (source) {
        is MaterialSource.Asset ->
            ParcelFileDescriptor.open(materialAssetFile(context, source), ParcelFileDescriptor.MODE_READ_ONLY)
        is MaterialSource.LocalUri ->
            context.contentResolver.openFileDescriptor(source.uri, "r")
                ?: throw IOException("Content resolver returned no descriptor")
        is MaterialSource.Remote ->
            ParcelFileDescriptor.open(materialRemoteFile(context, source), ParcelFileDescriptor.MODE_READ_ONLY)
    }
    return try {
        val renderer = PdfRenderer(descriptor)
        PdfDocumentSession(descriptor, renderer)
    } catch (error: Throwable) {
        runCatching { descriptor.close() }
        throw error
    }
}

private fun loadImagePage(context: Context, source: MaterialSource): ImageBitmap {
    val original = openMaterialInput(context, source).use { input -> BitmapFactory.decodeStream(input) }
        ?: throw IOException("Image could not be decoded")
    val largest = maxOf(original.width, original.height)
    val bitmap = if (largest > MAX_IMAGE_DIMENSION) {
        val ratio = MAX_IMAGE_DIMENSION.toFloat() / largest
        val scaled = original.scale(
            (original.width * ratio).roundToInt().coerceAtLeast(1),
            (original.height * ratio).roundToInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== original) {
            original.recycle()
        }
        scaled
    } else {
        original
    }
    return bitmap.asImageBitmap()
}

private fun resolveMaterialUriAndMime(context: Context, source: MaterialSource): Pair<Uri, String> {
    val uri = when (source) {
        is MaterialSource.Asset -> FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            materialAssetFile(context, source),
        )
        is MaterialSource.LocalUri -> source.uri
        is MaterialSource.Remote -> FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            materialRemoteFile(context, source),
        )
    }
    val mime = source.mimeType ?: when {
        source.displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
        else -> "image/*"
    }
    return uri to mime
}

private suspend fun openMaterialExternally(context: Context, source: MaterialSource) {
    try {
        val (uri, mime) = withContext(Dispatchers.IO) { resolveMaterialUriAndMime(context.applicationContext, source) }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(viewIntent, "Открыть в приложении"))
    } catch (error: CancellationException) {
        throw error
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Нет приложения для этого типа файла", Toast.LENGTH_SHORT).show()
    } catch (_: IllegalArgumentException) {
        Toast.makeText(context, "Не удалось подготовить файл", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun shareMaterial(context: Context, source: MaterialSource) {
    try {
        val (uri, mime) = withContext(Dispatchers.IO) { resolveMaterialUriAndMime(context.applicationContext, source) }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, source.displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Поделиться материалом"))
    } catch (error: CancellationException) {
        throw error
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
            val safeName = sanitizeMaterialFileName(source.displayName, fallback = "material.pdf")
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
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
            val safeName = sanitizeMaterialFileName(source.displayName, fallback = "material.pdf")
            val target = File(directory, safeName)
            if (target.canonicalFile.parentFile != directory.canonicalFile) {
                throw IOException("Unsafe download destination")
            }
            openMaterialInput(context, source).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            "Сохранено: ${target.absolutePath}"
        }
    }
