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
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.LruCache
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Path.Companion.toOkioPath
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
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.roundToInt

private const val MAX_IMAGE_DIMENSION = 4096
private const val PDF_CACHE_MAX_PAGES = 5
private const val MAX_REMOTE_BYTES = 50L * 1024L * 1024L
private const val MAX_REMOTE_CACHE_BYTES = 120L * 1024 * 1024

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

private enum class DetectedMediaKind {
    PDF,
    ANIMATED_IMAGE,
    IMAGE,
    VIDEO,
    UNSUPPORTED,
}

private val videoThumbCache = LruCache<String, ImageBitmap>(24)

object ZifraMediaCache {
    @Volatile
    private var sharedLoader: ImageLoader? = null

    fun imageLoader(context: Context): ImageLoader {
        sharedLoader?.let { return it }
        return synchronized(this) {
            sharedLoader?.let { return@synchronized it }
            val appContext = context.applicationContext
            val app = appContext as? ZifraApplication
            val baseClient = app?.container?.okHttpClient ?: fallbackRemoteClient
            val mediaClient = baseClient.newBuilder()
                .addInterceptor { chain ->
                    val req = chain.request()
                    val builder = req.newBuilder()
                    if (isTrustedMaterialUrl(req.url.toString()) && req.header("X-Session-Token").isNullOrBlank()) {
                        val liveToken = app?.container?.authRepository?.currentAccessToken()
                        if (!liveToken.isNullOrBlank()) {
                            builder.header("X-Session-Token", liveToken)
                        }
                    }
                    chain.proceed(builder.build())
                }
                .build()
            val cacheDir = File(appContext.cacheDir, "chat_media_cache").apply { mkdirs() }
            ImageLoader.Builder(appContext)
                .components {
                    add(OkHttpNetworkFetcherFactory(callFactory = { mediaClient }))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        add(AnimatedImageDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizeBytes(28L * 1024 * 1024)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(cacheDir.toOkioPath())
                        .maxSizeBytes(64L * 1024 * 1024)
                        .build()
                }
                .build()
                .also { sharedLoader = it }
        }
    }

    fun peekCachedRemoteFile(context: Context, url: String, displayName: String): File? {
        if (!isTrustedMaterialUrl(url)) return null
        val file = remoteCacheTargetFile(context.applicationContext, url, displayName)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    suspend fun loadCachedVideoThumbnail(
        context: Context,
        url: String,
        displayName: String,
    ): Pair<ImageBitmap, Long?>? = withContext(Dispatchers.IO) {
        val cached = peekCachedRemoteFile(context, url, displayName) ?: return@withContext null
        val cacheKey = cached.absolutePath
        val hit = videoThumbCache.get(cacheKey)
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(cached.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            if (hit != null) {
                return@withContext hit to durationMs
            }
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null
            val largest = maxOf(frame.width, frame.height)
            val scaled = if (largest > 720) {
                val ratio = 720f / largest
                frame.scale(
                    (frame.width * ratio).roundToInt().coerceAtLeast(1),
                    (frame.height * ratio).roundToInt().coerceAtLeast(1),
                    true,
                ).also {
                    if (it !== frame) frame.recycle()
                }
            } else {
                frame
            }
            val bmp = scaled.asImageBitmap()
            videoThumbCache.put(cacheKey, bmp)
            bmp to durationMs
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

fun clearMediaCaches(context: Context) {
    val app = context.applicationContext
    videoThumbCache.evictAll()
    runCatching {
        File(app.cacheDir, "materials_remote").deleteRecursively()
        File(app.cacheDir, "chat_media_cache").deleteRecursively()
        File(app.cacheDir, "materials").deleteRecursively()
    }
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

    class AnimatedImage(val file: File) : LoadedMaterial {
        override val pageCount: Int get() = 1
        override fun close() = Unit
    }

    class Video(val file: File) : LoadedMaterial {
        override val pageCount: Int get() = 1
        override fun close() = Unit
    }
}

private sealed interface MaterialViewerState {
    data class Loading(val bytesRead: Long = 0L, val totalBytes: Long = -1L) : MaterialViewerState
    data class Ready(val material: LoadedMaterial) : MaterialViewerState
    data class Error(val message: String) : MaterialViewerState
}

/**
 * Полноэкранный просмотр PDF, фото, GIF и видео с ограниченным дисковым
 * LRU-кэшем (как в Telegram) и мгновенным повторным открытием без сети.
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
    var state by remember(source) { mutableStateOf<MaterialViewerState>(MaterialViewerState.Loading()) }

    LaunchedEffect(source) {
        state = MaterialViewerState.Loading()
        state = try {
            val loaded = loadMaterial(
                context = context.applicationContext,
                source = source,
                onProgress = { read, total ->
                    state = MaterialViewerState.Loading(read, total)
                },
            )
            MaterialViewerState.Ready(loaded)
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
                            is LoadedMaterial.AnimatedImage -> "Анимация · в кэше"
                            is LoadedMaterial.SingleImage -> "Изображение"
                            is LoadedMaterial.Video -> "Видео"
                        }
                        is MaterialViewerState.Error -> "Ошибка открытия"
                        is MaterialViewerState.Loading -> {
                            if (current.bytesRead > 0L && current.totalBytes > 0L) {
                                "Загрузка · ${formatMbShort(current.bytesRead)} / ${formatMbShort(current.totalBytes)}"
                            } else if (current.bytesRead > 0L) {
                                "Загрузка · ${formatMbShort(current.bytesRead)}"
                            } else {
                                "Открываем…"
                            }
                        }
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
            is MaterialViewerState.Loading -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
                ) {
                    if (current.totalBytes > 0L && current.bytesRead > 0L) {
                        val pct = (current.bytesRead.toFloat() / current.totalBytes.toFloat()).coerceIn(0f, 1f)
                        CircularProgressIndicator(progress = { pct }, color = colors.accent)
                        LinearProgressIndicator(
                            progress = { pct },
                            color = colors.accent,
                            trackColor = colors.surfaceElevated,
                            modifier = Modifier.fillMaxWidth(0.55f).clip(CircleShape),
                        )
                        Text(
                            text = "${(pct * 100).roundToInt()}% · ${formatMbShort(current.bytesRead)} / ${formatMbShort(current.totalBytes)}",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                            color = colors.textSecondary,
                        )
                    } else {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }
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
                when (val material = current.material) {
                    is LoadedMaterial.Video -> {
                        VideoPlayerPane(
                            file = material.file,
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = ZifraSpacing.sm),
                        )
                    }
                    is LoadedMaterial.AnimatedImage -> {
                        AnimatedMediaPane(
                            file = material.file,
                            description = source.displayName,
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = ZifraSpacing.sm),
                        )
                    }
                    else -> {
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
    }
}

@Composable
private fun AnimatedMediaPane(
    file: File,
    description: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val loader = remember(context) { ZifraMediaCache.imageLoader(context) }
    val request = remember(context, file) {
        ImageRequest.Builder(context)
            .data(file)
            .crossfade(true)
            .build()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(0.5.dp, colors.border, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = request,
            imageLoader = loader,
            contentDescription = description,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(8.dp),
        )
    }
}

@Composable
private fun VideoPlayerPane(
    file: File,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var scrubbing by remember { mutableStateOf(false) }
    var scrubTargetMs by remember { mutableIntStateOf(0) }
    var controlsVisible by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(videoViewRef, isPlaying, isPrepared, scrubbing) {
        while (isActive) {
            val view = videoViewRef
            if (view != null && isPrepared && !scrubbing) {
                runCatching {
                    positionMs = view.currentPosition.coerceAtLeast(0)
                    isPlaying = view.isPlaying
                }
            }
            delay(250L)
        }
    }

    LaunchedEffect(isPlaying, controlsVisible) {
        if (isPlaying && controlsVisible) {
            delay(3200L)
            if (isPlaying) controlsVisible = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            mediaPlayerRef = null
            videoViewRef = null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black)
            .border(0.5.dp, colors.border, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { controlsVisible = !controlsVisible })
            },
        contentAlignment = Alignment.Center,
    ) {
        if (playerError != null) {
            ZifraEmptyState(
                icon = ZifraIcons.Warning,
                title = "Ошибка воспроизведения",
                message = playerError.orEmpty(),
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    val frame = FrameLayout(ctx)
                    val video = VideoView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER,
                        )
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            mp.isLooping = false
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            durationMs = duration.coerceAtLeast(0)
                            isPrepared = true
                            start()
                            isPlaying = true
                        }
                        setOnCompletionListener {
                            isPlaying = false
                            controlsVisible = true
                            positionMs = durationMs
                        }
                        setOnErrorListener { _, _, _ ->
                            playerError = "Формат видео не поддерживается этим устройством. Откройте его во внешнем плеере."
                            true
                        }
                        setVideoURI(Uri.fromFile(file))
                    }
                    videoViewRef = video
                    frame.addView(video)
                    frame
                },
                modifier = Modifier.fillMaxSize(),
            )

            AnimatedVisibility(
                visible = !isPrepared && playerError == null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                CircularProgressIndicator(color = Color.White)
            }

            AnimatedVisibility(
                visible = controlsVisible && isPrepared && playerError == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val effectiveMax = durationMs.coerceAtLeast(1)
                        val sliderPos = (if (scrubbing) scrubTargetMs else positionMs).toFloat().coerceIn(0f, effectiveMax.toFloat())
                        Slider(
                            value = sliderPos,
                            onValueChange = { next ->
                                scrubbing = true
                                scrubTargetMs = next.roundToInt()
                            },
                            onValueChangeFinished = {
                                val target = scrubTargetMs.coerceIn(0, durationMs)
                                runCatching { videoViewRef?.seekTo(target) }
                                positionMs = target
                                scrubbing = false
                            },
                            valueRange = 0f..effectiveMax.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = {
                                    val view = videoViewRef ?: return@Surface
                                    if (view.isPlaying) {
                                        view.pause()
                                        isPlaying = false
                                    } else {
                                        if (durationMs > 0 && positionMs >= durationMs - 200) {
                                            view.seekTo(0)
                                        }
                                        view.start()
                                        isPlaying = true
                                    }
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) ZifraIcons.Pause else ZifraIcons.PlayArrow,
                                        contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${formatDurationClock(if (scrubbing) scrubTargetMs else positionMs)} / ${formatDurationClock(durationMs)}",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelMedium),
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = {
                                    val nextMuted = !isMuted
                                    isMuted = nextMuted
                                    val vol = if (nextMuted) 0f else 1f
                                    runCatching { mediaPlayerRef?.setVolume(vol, vol) }
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isMuted) ZifraIcons.VolumeOff else ZifraIcons.VolumeUp,
                                        contentDescription = if (isMuted) "Включить звук" else "Выключить звук",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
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

private suspend fun loadMaterial(
    context: Context,
    source: MaterialSource,
    onProgress: (Long, Long) -> Unit = { _, _ -> },
): LoadedMaterial = withContext(Dispatchers.IO) {
    val cachedFile = if (source is MaterialSource.Remote) {
        materialRemoteFile(context, source, onProgress)
    } else null
    val effectiveSource = if (cachedFile != null) {
        MaterialSource.LocalUri(Uri.fromFile(cachedFile), source.displayName, source.mimeType)
    } else {
        source
    }
    val sniffed = sniffMediaKind(
        name = source.displayName,
        declaredMime = source.mimeType,
        file = cachedFile,
        context = context,
        source = effectiveSource,
    )
    when (sniffed) {
        DetectedMediaKind.PDF -> {
            val session = openPdfSession(context, effectiveSource)
            val firstPage = if (session.pageCount > 0) {
                runCatching { session.renderPage(0) }.getOrNull()
            } else null
            LoadedMaterial.Pdf(session = session, initialPage = firstPage)
        }
        DetectedMediaKind.ANIMATED_IMAGE -> {
            val file = cachedFile ?: copySourceToTempFile(context, effectiveSource)
            LoadedMaterial.AnimatedImage(file = file)
        }
        DetectedMediaKind.IMAGE -> {
            LoadedMaterial.SingleImage(image = loadImagePage(context, effectiveSource))
        }
        DetectedMediaKind.VIDEO -> {
            val file = cachedFile ?: copySourceToTempFile(context, effectiveSource)
            LoadedMaterial.Video(file = file)
        }
        DetectedMediaKind.UNSUPPORTED -> throw IOException("Unsupported material type")
    }
}

private fun sniffMediaKind(
    name: String,
    declaredMime: String?,
    file: File?,
    context: Context,
    source: MaterialSource,
): DetectedMediaKind {
    val lower = name.lowercase(Locale.US)
    val mime = declaredMime?.lowercase(Locale.US).orEmpty()
    if (mime.contains("gif") || lower.endsWith(".gif")) return DetectedMediaKind.ANIMATED_IMAGE
    if (mime.contains("pdf") || lower.endsWith(".pdf")) return DetectedMediaKind.PDF
    if (mime.startsWith("video/") ||
        lower.endsWith(".mp4") ||
        lower.endsWith(".m4v") ||
        lower.endsWith(".mov") ||
        lower.endsWith(".webm") ||
        lower.endsWith(".mkv") ||
        lower.endsWith(".3gp")
    ) {
        return DetectedMediaKind.VIDEO
    }
    if (mime.startsWith("image/") ||
        lower.endsWith(".png") ||
        lower.endsWith(".jpg") ||
        lower.endsWith(".jpeg") ||
        lower.endsWith(".webp") ||
        lower.endsWith(".bmp") ||
        lower.endsWith(".heic") ||
        lower.endsWith(".heif") ||
        lower.endsWith(".avif")
    ) {
        return DetectedMediaKind.IMAGE
    }

    val head = ByteArray(16)
    val readCount = runCatching {
        if (file != null) {
            file.inputStream().use { it.read(head) }
        } else {
            openMaterialInput(context, source).use { it.read(head) }
        }
    }.getOrDefault(0)
    if (readCount >= 4) {
        if (head[0] == '%'.code.toByte() && head[1] == 'P'.code.toByte() &&
            head[2] == 'D'.code.toByte() && head[3] == 'F'.code.toByte()
        ) {
            return DetectedMediaKind.PDF
        }
        if (head[0] == 'G'.code.toByte() && head[1] == 'I'.code.toByte() && head[2] == 'F'.code.toByte()) {
            return DetectedMediaKind.ANIMATED_IMAGE
        }
        if ((head[0].toInt() and 0xFF) == 0x89 && head[1] == 'P'.code.toByte() &&
            head[2] == 'N'.code.toByte() && head[3] == 'G'.code.toByte()
        ) {
            return DetectedMediaKind.IMAGE
        }
        if ((head[0].toInt() and 0xFF) == 0xFF && (head[1].toInt() and 0xFF) == 0xD8 &&
            (head[2].toInt() and 0xFF) == 0xFF
        ) {
            return DetectedMediaKind.IMAGE
        }
        if (readCount >= 12 &&
            head[0] == 'R'.code.toByte() && head[1] == 'I'.code.toByte() &&
            head[2] == 'F'.code.toByte() && head[3] == 'F'.code.toByte() &&
            head[8] == 'W'.code.toByte() && head[9] == 'E'.code.toByte() &&
            head[10] == 'B'.code.toByte() && head[11] == 'P'.code.toByte()
        ) {
            return DetectedMediaKind.IMAGE
        }
        if (readCount >= 8 &&
            head[4] == 'f'.code.toByte() && head[5] == 't'.code.toByte() &&
            head[6] == 'y'.code.toByte() && head[7] == 'p'.code.toByte()
        ) {
            return DetectedMediaKind.VIDEO
        }
        if ((head[0].toInt() and 0xFF) == 0x1A && (head[1].toInt() and 0xFF) == 0x45 &&
            (head[2].toInt() and 0xFF) == 0xDF && (head[3].toInt() and 0xFF) == 0xA3
        ) {
            return DetectedMediaKind.VIDEO
        }
    }
    return DetectedMediaKind.UNSUPPORTED
}

private fun materialAssetFile(context: Context, source: MaterialSource.Asset): File {
    val directory = File(context.cacheDir, "materials").apply { mkdirs() }
    val fileName = sanitizeMaterialFileName(source.path, fallback = "material.pdf")
    val file = File(directory, fileName)
    if (file.canonicalFile.parentFile != directory.canonicalFile) {
        throw IOException("Unsafe material cache path")
    }
    context.assets.open(source.path).use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}

private fun copySourceToTempFile(context: Context, source: MaterialSource): File {
    val directory = File(context.cacheDir, "materials_remote").apply { mkdirs() }
    val safeName = sanitizeMaterialFileName(source.displayName, fallback = "media.bin")
    val target = File(directory, "local_${sha256Prefix16(source.displayName + safeName)}_$safeName")
    if (target.canonicalFile.parentFile != directory.canonicalFile) {
        throw IOException("Unsafe material temp path")
    }
    if (target.isFile && target.length() > 0L) {
        target.setLastModified(System.currentTimeMillis())
        return target
    }
    openMaterialInput(context, source).use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    trimRemoteMediaCache(directory)
    return target
}

private fun sha256Prefix16(value: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return digest.take(8).joinToString("") { "%02x".format(it) }
}

private fun remoteCacheTargetFile(context: Context, url: String, displayName: String): File {
    val directory = File(context.cacheDir, "materials_remote").apply { mkdirs() }
    val safeName = sanitizeMaterialFileName(displayName, fallback = "material.bin")
    val file = File(directory, "${sha256Prefix16(url)}_$safeName")
    if (file.canonicalFile.parentFile != directory.canonicalFile) {
        throw IOException("Unsafe material cache path")
    }
    return file
}

private fun trimRemoteMediaCache(directory: File) {
    val files = directory.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") } ?: return
    var total = files.sumOf { it.length() }
    if (total <= MAX_REMOTE_CACHE_BYTES) return
    for (oldest in files.sortedBy { it.lastModified() }) {
        if (total <= MAX_REMOTE_CACHE_BYTES * 80 / 100) break
        val size = oldest.length()
        if (oldest.delete()) {
            total -= size
        }
    }
}

private val fallbackRemoteClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
}

private fun materialRemoteFile(
    context: Context,
    source: MaterialSource.Remote,
    onProgress: (Long, Long) -> Unit = { _, _ -> },
): File {
    if (!isTrustedMaterialUrl(source.url)) {
        throw IOException("Untrusted material host")
    }
    val file = remoteCacheTargetFile(context.applicationContext, source.url, source.displayName)
    val directory = file.parentFile ?: throw IOException("Missing cache dir")
    if (file.exists() && file.length() > 0L) {
        file.setLastModified(System.currentTimeMillis())
        return file
    }

    val app = context.applicationContext as? ZifraApplication
    val client = app?.container?.okHttpClient ?: fallbackRemoteClient
    val reqBuilder = Request.Builder().url(source.url)
    val token = app?.container?.authRepository?.currentAccessToken()?.takeIf(String::isNotBlank)
        ?: source.sessionToken?.takeIf(String::isNotBlank)
    token?.let { reqBuilder.header("X-Session-Token", it) }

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
                throw IOException("Material exceeds 50 MB limit")
            }
            body.byteStream().use { input ->
                tmpFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    var lastReport = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MAX_REMOTE_BYTES) {
                            throw IOException("Material exceeds 50 MB limit")
                        }
                        output.write(buffer, 0, read)
                        if (total - lastReport >= 64 * 1024 || (contentLength > 0 && total == contentLength)) {
                            lastReport = total
                            onProgress(total, contentLength)
                        }
                    }
                }
            }
        }
        if (file.exists()) file.delete()
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
        file.setLastModified(System.currentTimeMillis())
        trimRemoteMediaCache(directory)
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
        source.displayName.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
        source.displayName.endsWith(".mov", ignoreCase = true) -> "video/quicktime"
        source.displayName.endsWith(".webm", ignoreCase = true) -> "video/webm"
        source.displayName.endsWith(".gif", ignoreCase = true) -> "image/gif"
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
            source.displayName.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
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

private fun formatMbShort(bytes: Long): String {
    if (bytes < 1024L * 1024L) {
        return "${(bytes / 1024.0).roundToInt().coerceAtLeast(1)} КБ"
    }
    return String.format(Locale.forLanguageTag("ru"), "%.1f МБ", bytes / (1024.0 * 1024.0))
}

private fun formatDurationClock(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}
