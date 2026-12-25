package ru.zifra42.app.core.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow

/** Result of copying a user-picked image, animated WebP, or GIF into app-private storage. */
data class SavedBackgroundMedia(
    val absolutePath: String,
    val isAnimated: Boolean,
    val sizeBytes: Long,
    val imageLuminance: Float,
    val extractedAccents: List<String>,
)

/**
 * Safely imports user-chosen photo, animated WebP, or GIF from Photo Picker into
 * `filesDir/custom_bg/`. Validates magic bytes, size cap (<= 25 MB), pixel bounds
 * (rejects decompression bombs > 8192px per side), computes average luminance, and
 * extracts up to 3 harmonized accent swatches for 1-tap theme matching.
 */
object CustomBackgroundStorage {
    private const val DIR_NAME = "custom_bg"
    private const val MAX_BYTES = 25L * 1024L * 1024L
    private const val MAX_DIMENSION = 8192
    private const val MAX_PIXELS = 40_000_000L

    suspend fun importFromUri(context: Context, uri: Uri): Result<SavedBackgroundMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
                val tmp = File(dir, "bg_import_${System.currentTimeMillis()}.tmp")
                var total = 0L
                val header = ByteArray(48)
                var headerRead = 0
                resolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            if (headerRead < header.size) {
                                val take = minOf(n, header.size - headerRead)
                                System.arraycopy(buf, 0, header, headerRead, take)
                                headerRead += take
                            }
                            total += n
                            if (total > MAX_BYTES) {
                                tmp.delete()
                                throw IllegalArgumentException("Файл больше 25 МБ")
                            }
                            output.write(buf, 0, n)
                        }
                    }
                } ?: throw IllegalStateException("Не удалось открыть файл")

                if (headerRead < 12) {
                    tmp.delete()
                    throw IllegalArgumentException("Пустой или повреждённый файл")
                }

                val ext = detectImageExtension(header, headerRead)
                    ?: run {
                        tmp.delete()
                        throw IllegalArgumentException("Поддерживаются только JPG, PNG, WebP и GIF")
                    }

                // Reject decompression bombs without allocating full bitmap pixels.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tmp.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    tmp.delete()
                    throw IllegalArgumentException("Повреждённое изображение")
                }
                if (bounds.outWidth > MAX_DIMENSION || bounds.outHeight > MAX_DIMENSION ||
                    bounds.outWidth.toLong() * bounds.outHeight.toLong() > MAX_PIXELS
                ) {
                    tmp.delete()
                    throw IllegalArgumentException("Слишком большое разрешение (максимум 8192 px)")
                }

                val isAnimated = ext == "gif" || isAnimatedWebp(header, headerRead)
                val target = File(dir, "wallpaper_${System.currentTimeMillis()}.$ext")
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.absolutePath != target.absolutePath) {
                        f.delete()
                    }
                }

                val (lum, accents) = analyzeImageColors(target, bounds.outWidth, bounds.outHeight)
                SavedBackgroundMedia(
                    absolutePath = target.absolutePath,
                    isAnimated = isAnimated,
                    sizeBytes = total,
                    imageLuminance = lum,
                    extractedAccents = accents,
                )
            }
        }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { if (it.isFile) it.delete() }
        }
    }

    private fun analyzeImageColors(file: File, width: Int, height: Int): Pair<Float, List<String>> {
        return runCatching {
            val longest = max(width, height).coerceAtLeast(1)
            var sample = 1
            while (longest / sample > 96) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching -1f to emptyList()
            try {
                val w = bmp.width
                val h = bmp.height
                val pixels = IntArray(w * h)
                bmp.getPixels(pixels, 0, w, 0, 0, w, h)

                var lumSum = 0.0
                val hueBins = IntArray(12)
                val satSum = FloatArray(12)
                val valSum = FloatArray(12)
                val hueSum = FloatArray(12)
                val hsv = FloatArray(3)

                for (px in pixels) {
                    lumSum += relativeLuminance(px)
                    Color.colorToHSV(px, hsv)
                    val s = hsv[1]
                    val v = hsv[2]
                    if (s >= 0.24f && v in 0.20f..1.0f) {
                        val bin = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                        hueBins[bin]++
                        hueSum[bin] += hsv[0]
                        satSum[bin] += s
                        valSum[bin] += v
                    }
                }
                val avgLum = (lumSum / pixels.size.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
                val ranked = (0 until 12)
                    .filter { hueBins[it] > 0 }
                    .sortedByDescending { hueBins[it] }

                val chosen = mutableListOf<Int>()
                for (bin in ranked) {
                    if (chosen.size >= 3) break
                    val distinct = chosen.all { prev ->
                        val d = kotlin.math.abs(prev - bin)
                        minOf(d, 12 - d) >= 2
                    }
                    if (distinct) chosen += bin
                }
                val hexes = chosen.map { bin ->
                    val count = hueBins[bin].coerceAtLeast(1)
                    val hDeg = (hueSum[bin] / count).coerceIn(0f, 360f)
                    val sAvg = (satSum[bin] / count).coerceIn(0.45f, 0.78f)
                    val vAvg = (valSum[bin] / count).coerceIn(0.68f, 0.94f)
                    val c = Color.HSVToColor(floatArrayOf(hDeg, sAvg, vAvg))
                    String.format(Locale.US, "#%06X", c and 0xFFFFFF)
                }
                avgLum to hexes
            } finally {
                bmp.recycle()
            }
        }.getOrElse { -1f to emptyList() }
    }

    private fun relativeLuminance(argb: Int): Double {
        fun lin(ch: Int): Double {
            val s = ch / 255.0
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(Color.red(argb)) +
            0.7152 * lin(Color.green(argb)) +
            0.0722 * lin(Color.blue(argb))
    }

    private fun detectImageExtension(h: ByteArray, len: Int): String? {
        if (len >= 6 &&
            h[0] == 'G'.code.toByte() && h[1] == 'I'.code.toByte() && h[2] == 'F'.code.toByte() &&
            h[3] == '8'.code.toByte() && (h[4] == '7'.code.toByte() || h[4] == '9'.code.toByte()) &&
            h[5] == 'a'.code.toByte()
        ) return "gif"
        if (len >= 8 &&
            h[0] == 0x89.toByte() && h[1] == 0x50.toByte() && h[2] == 0x4E.toByte() && h[3] == 0x47.toByte()
        ) return "png"
        if (len >= 3 &&
            h[0] == 0xFF.toByte() && h[1] == 0xD8.toByte() && h[2] == 0xFF.toByte()
        ) return "jpg"
        if (len >= 12 &&
            h[0] == 'R'.code.toByte() && h[1] == 'I'.code.toByte() && h[2] == 'F'.code.toByte() && h[3] == 'F'.code.toByte() &&
            h[8] == 'W'.code.toByte() && h[9] == 'E'.code.toByte() && h[10] == 'B'.code.toByte() && h[11] == 'P'.code.toByte()
        ) return "webp"
        return null
    }

    /** Checks VP8X extended WebP header animation flag (bit 1 = 0x02 at offset 20). */
    private fun isAnimatedWebp(h: ByteArray, len: Int): Boolean {
        if (len < 21) return false
        val isVp8x = h[12] == 'V'.code.toByte() && h[13] == 'P'.code.toByte() &&
            h[14] == '8'.code.toByte() && h[15] == 'X'.code.toByte()
        return isVp8x && (h[20].toInt() and 0x02) != 0
    }
}
