package com.raremind.tools.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.raremind.tools.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

data class NativeImageResult(
    val outputFile: File? = null,
    val mimeType: String = "image/png",
    val summary: String,
    val detailText: String = "",
    val copyText: String = ""
)

class NativeImageEngine(
    private val context: Context,
    private val cacheManager: LocalCacheManager
) {
    suspend fun processImageOp(
        uri: Uri,
        op: String,
        paramA: String = "",
        paramB: String = ""
    ): Result<NativeImageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val localSrc = cacheManager.copyUriToTempFile(uri, "img")
                ?: error("Unable to open image. If stored in the cloud, download it locally first.")
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(localSrc.absolutePath, bounds)
                val rawW = bounds.outWidth
                val rawH = bounds.outHeight
                if (rawW <= 0 || rawH <= 0) error("Unsupported or corrupted image file")

                if (op == "inspect_info") {
                    val exifSummary = readExifSummary(localSrc)
                    val sampleBmp = decodeScaled(localSrc, 200)
                    val palette = extractDominantHex(sampleBmp)
                    sampleBmp?.recycle()
                    val detail = buildString {
                        appendLine("Dimensions: ${rawW} x ${rawH} px")
                        appendLine("File Size: ${FormatUtils.formatBytes(localSrc.length())}")
                        appendLine("Megapixels: ${String.format("%.2f", (rawW.toLong() * rawH) / 1_000_000.0)} MP")
                        appendLine("Palette Colors: ${palette.joinToString(", ")}")
                        appendLine()
                        appendLine(exifSummary)
                    }.trim()
                    return@runCatching NativeImageResult(
                        summary = "${rawW}x${rawH} · ${FormatUtils.formatBytes(localSrc.length())}",
                        detailText = detail,
                        copyText = detail
                    )
                }

                if (op == "to_base64") {
                    val bytes = localSrc.readBytes()
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val mime = context.contentResolver.getType(uri) ?: "image/png"
                    val dataUri = "data:$mime;base64,$b64"
                    return@runCatching NativeImageResult(
                        summary = "Base64 Data URI (${FormatUtils.formatBytes(dataUri.length.toLong())})",
                        detailText = dataUri.take(1500) + if (dataUri.length > 1500) "\n…(full string copied when you tap Copy)" else "",
                        copyText = dataUri
                    )
                }

                val src = decodeScaled(localSrc, 2048) ?: error("Could not decode bitmap")
                var working = applyOp(src, op, paramA, paramB)
                if (working !== src) src.recycle()

                val isJpeg = op in setOf("convert_jpg", "strip_exif_jpg")
                val isWebp = op == "convert_webp"
                val format = when {
                    isJpeg -> Bitmap.CompressFormat.JPEG
                    isWebp -> Bitmap.CompressFormat.WEBP
                    else -> Bitmap.CompressFormat.PNG
                }
                val ext = when {
                    isJpeg -> "jpg"
                    isWebp -> "webp"
                    else -> "png"
                }
                val mime = when {
                    isJpeg -> "image/jpeg"
                    isWebp -> "image/webp"
                    else -> "image/png"
                }
                val outFile = cacheManager.createStudioTempFile("img_$op", ext)
                outFile.outputStream().use { out ->
                    working.compress(format, 92, out)
                }
                val w = working.width
                val h = working.height
                working.recycle()
                cacheManager.refreshStats()

                NativeImageResult(
                    outputFile = outFile,
                    mimeType = mime,
                    summary = "${w} x ${h} px · ${FormatUtils.formatBytes(outFile.length())}",
                    detailText = "Saved locally as ${outFile.name} (${ext.uppercase()})"
                )
            } finally {
                localSrc.delete()
            }
        }
    }

    private fun applyOp(src: Bitmap, op: String, paramA: String, paramB: String): Bitmap {
        return when (op) {
            "resize_custom" -> {
                val tw = paramA.toIntOrNull()?.coerceIn(16, 4096) ?: (src.width / 2).coerceAtLeast(16)
                val th = paramB.toIntOrNull()?.coerceIn(16, 4096)
                    ?: ((tw.toDouble() * src.height) / src.width).roundToInt().coerceAtLeast(16)
                Bitmap.createScaledBitmap(src, tw, th, true)
            }
            "resize_50" -> Bitmap.createScaledBitmap(src, (src.width / 2).coerceAtLeast(1), (src.height / 2).coerceAtLeast(1), true)
            "rotate_90" -> rotateBitmap(src, 90f)
            "rotate_180" -> rotateBitmap(src, 180f)
            "rotate_270" -> rotateBitmap(src, 270f)
            "flip_h" -> flipBitmap(src, horizontal = true)
            "flip_v" -> flipBitmap(src, horizontal = false)
            "crop_square" -> cropAspect(src, 1, 1)
            "crop_16_9" -> cropAspect(src, 16, 9)
            "crop_9_16" -> cropAspect(src, 9, 16)
            "crop_4_5" -> cropAspect(src, 4, 5)
            "crop_circle" -> circleCrop(src)
            "rounded_corners" -> roundedCorners(src, (min(src.width, src.height) * 0.12f))
            "grayscale" -> applyColorMatrix(src, ColorMatrix().apply { setSaturation(0f) })
            "sepia" -> applyColorMatrix(
                src,
                ColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "invert" -> applyColorMatrix(
                src,
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "brightness_boost" -> applyColorMatrix(
                src,
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, 35f,
                        0f, 1f, 0f, 0f, 35f,
                        0f, 0f, 1f, 0f, 35f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "contrast_boost" -> {
                val c = 1.35f
                val t = (-0.5f * c + 0.5f) * 255f
                applyColorMatrix(
                    src,
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            "vibrance_boost" -> applyColorMatrix(src, ColorMatrix().apply { setSaturation(1.45f) })
            "pixelate" -> {
                val factor = paramA.toIntOrNull()?.coerceIn(4, 64) ?: 18
                val sw = (src.width / factor).coerceAtLeast(4)
                val sh = (src.height / factor).coerceAtLeast(4)
                val small = Bitmap.createScaledBitmap(src, sw, sh, true)
                val pixelated = Bitmap.createScaledBitmap(small, src.width, src.height, false)
                small.recycle()
                pixelated
            }
            "blur_soft" -> {
                val small = Bitmap.createScaledBitmap(src, (src.width / 8).coerceAtLeast(8), (src.height / 8).coerceAtLeast(8), true)
                val blurred = Bitmap.createScaledBitmap(small, src.width, src.height, true)
                small.recycle()
                blurred
            }
            "watermark" -> addWatermark(src, paramA.ifBlank { "Rare Tools" })
            "border_frame" -> addFrame(src)
            "favicon_512" -> Bitmap.createScaledBitmap(cropAspect(src, 1, 1), 512, 512, true)
            "social_avatar" -> circleCrop(Bitmap.createScaledBitmap(cropAspect(src, 1, 1), 512, 512, true))
            "youtube_thumb_1280" -> Bitmap.createScaledBitmap(cropAspect(src, 16, 9), 1280, 720, true)
            else -> src.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    private fun decodeScaled(file: File, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    private fun rotateBitmap(src: Bitmap, deg: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(deg) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun flipBitmap(src: Bitmap, horizontal: Boolean): Bitmap {
        val matrix = Matrix().apply {
            if (horizontal) postScale(-1f, 1f) else postScale(1f, -1f)
        }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    private fun cropAspect(src: Bitmap, aspectW: Int, aspectH: Int): Bitmap {
        val targetRatio = aspectW.toFloat() / aspectH.toFloat()
        val srcRatio = src.width.toFloat() / src.height.toFloat()
        val cropW: Int
        val cropH: Int
        if (srcRatio > targetRatio) {
            cropH = src.height
            cropW = (cropH * targetRatio).roundToInt().coerceIn(1, src.width)
        } else {
            cropW = src.width
            cropH = (cropW / targetRatio).roundToInt().coerceIn(1, src.height)
        }
        val x = ((src.width - cropW) / 2).coerceAtLeast(0)
        val y = ((src.height - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(src, x, y, cropW, cropH)
    }

    private fun circleCrop(src: Bitmap): Bitmap {
        val size = min(src.width, src.height)
        val squared = cropAspect(src, 1, 1)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = size / 2f
        canvas.drawCircle(r, r, r, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(squared, 0f, 0f, paint)
        if (squared !== src) squared.recycle()
        return out
    }

    private fun roundedCorners(src: Bitmap, radius: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun applyColorMatrix(src: Bitmap, matrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun addWatermark(src: Bitmap, label: String): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 255, 255, 255)
            textSize = (min(src.width, src.height) * 0.065f).coerceAtLeast(24f)
            setShadowLayer(4f, 2f, 2f, Color.argb(140, 0, 0, 0))
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(label, src.width - 28f, src.height - 28f, paint)
        return out
    }

    private fun addFrame(src: Bitmap): Bitmap {
        val pad = (min(src.width, src.height) * 0.06f).roundToInt().coerceAtLeast(16)
        val out = Bitmap.createBitmap(src.width + pad * 2, src.height + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, Rect(0, 0, src.width, src.height), Rect(pad, pad, pad + src.width, pad + src.height), null)
        return out
    }

    private fun readExifSummary(file: File): String = runCatching {
        val exif = ExifInterface(file.absolutePath)
        val make = exif.getAttribute(ExifInterface.TAG_MAKE) ?: "—"
        val model = exif.getAttribute(ExifInterface.TAG_MODEL) ?: "—"
        val date = exif.getAttribute(ExifInterface.TAG_DATETIME) ?: "—"
        val orient = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        "EXIF Camera: $make $model\nEXIF Date: $date\nEXIF Orientation: $orient"
    }.getOrDefault("EXIF Metadata: None / Stripped")

    private fun extractDominantHex(bmp: Bitmap?): List<String> {
        if (bmp == null) return emptyList()
        val buckets = LinkedHashMap<String, Int>()
        val stepX = (bmp.width / 12).coerceAtLeast(1)
        val stepY = (bmp.height / 12).coerceAtLeast(1)
        var x = 0
        while (x < bmp.width) {
            var y = 0
            while (y < bmp.height) {
                val p = bmp.getPixel(x, y)
                val r = (Color.red(p) / 16) * 16
                val g = (Color.green(p) / 16) * 16
                val b = (Color.blue(p) / 16) * 16
                val hex = "#%02X%02X%02X".format(r, g, b)
                buckets[hex] = (buckets[hex] ?: 0) + 1
                y += stepY
            }
            x += stepX
        }
        return buckets.entries.sortedByDescending { it.value }.take(5).map { it.key }
    }
}
