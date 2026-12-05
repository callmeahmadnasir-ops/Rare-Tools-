package com.raremind.tools.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.raremind.tools.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class CompressionFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val supportsQuality: Boolean
) {
    JPEG("JPEG", "jpg", "image/jpeg", true),
    WEBP("WebP", "webp", "image/webp", true),
    PNG("PNG", "png", "image/png", false)
}

enum class MaxDimensionPreset(val label: String, val maxPx: Int?) {
    ORIGINAL("Original", null),
    HD_1920("1920px", 1920),
    MEDIUM_1280("1280px", 1280),
    COMPACT_800("800px", 800)
}

data class SourceImageMeta(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int
)

data class CompressionConfig(
    val format: CompressionFormat = CompressionFormat.JPEG,
    val quality: Int = 75,
    val maxDimension: MaxDimensionPreset = MaxDimensionPreset.ORIGINAL
)

data class CompressionResult(
    val outputFile: File,
    val displayName: String,
    val originalSizeBytes: Long,
    val compressedSizeBytes: Long,
    val originalWidth: Int,
    val originalHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val format: CompressionFormat,
    val quality: Int
)

class ImageCompressorEngine(
    private val context: Context,
    private val cacheManager: LocalCacheManager
) {

    suspend fun inspectImage(uri: Uri): Result<SourceImageMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "photo.jpg"
            var sizeBytes = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }

            if (sizeBytes <= 0L) {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: error("Unable to open image stream")

            val orientation = readExifOrientation(uri)
            val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE

            val width = if (rotated) boundsOptions.outHeight else boundsOptions.outWidth
            val height = if (rotated) boundsOptions.outWidth else boundsOptions.outHeight

            SourceImageMeta(
                uri = uri,
                displayName = displayName,
                sizeBytes = sizeBytes,
                widthPx = width.coerceAtLeast(1),
                heightPx = height.coerceAtLeast(1)
            )
        }
    }

    suspend fun compress(
        source: SourceImageMeta,
        config: CompressionConfig
    ): Result<CompressionResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val targetMaxPx = config.maxDimension.maxPx ?: MAX_SAFE_DECODE_DIMENSION

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: error("Cannot read selected photo")

            val sampleSize = calculateInSampleSize(
                rawWidth = boundsOptions.outWidth,
                rawHeight = boundsOptions.outHeight,
                maxEdge = targetMaxPx
            )

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoded = resolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: error("Failed to decode image")

            val oriented = applyExifOrientation(decoded, readExifOrientation(source.uri))
            if (oriented !== decoded) {
                decoded.recycle()
            }

            val finalBitmap = scaleIfNeeded(oriented, config.maxDimension.maxPx)
            if (finalBitmap !== oriented) {
                oriented.recycle()
            }

            val outputFile = cacheManager.createCompressedTempFile(config.format.extension)
            val compressFormat = resolveBitmapCompressFormat(config.format)
            val qualityValue = if (config.format.supportsQuality) config.quality.coerceIn(10, 100) else 100

            try {
                FileOutputStream(outputFile).use { fos ->
                    val ok = finalBitmap.compress(compressFormat, qualityValue, fos)
                    if (!ok) error("Bitmap compression failed")
                    fos.flush()
                }

                val outWidth = finalBitmap.width
                val outHeight = finalBitmap.height
                val outSize = outputFile.length()

                val baseName = source.displayName.substringBeforeLast('.')
                val resultName = "${baseName}_compressed.${config.format.extension}"

                CompressionResult(
                    outputFile = outputFile,
                    displayName = resultName,
                    originalSizeBytes = source.sizeBytes,
                    compressedSizeBytes = outSize,
                    originalWidth = source.widthPx,
                    originalHeight = source.heightPx,
                    outputWidth = outWidth,
                    outputHeight = outHeight,
                    format = config.format,
                    quality = qualityValue
                )
            } finally {
                finalBitmap.recycle()
            }
        }
    }

    private fun readExifOrientation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleIfNeeded(bitmap: Bitmap, maxDimension: Int?): Bitmap {
        if (maxDimension == null) return bitmap
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        val longest = max(rawWidth, rawHeight)
        while (longest / (inSampleSize * 2) >= maxEdge) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    @Suppress("DEPRECATION")
    private fun resolveBitmapCompressFormat(format: CompressionFormat): Bitmap.CompressFormat {
        return when (format) {
            CompressionFormat.JPEG -> Bitmap.CompressFormat.JPEG
            CompressionFormat.PNG -> Bitmap.CompressFormat.PNG
            CompressionFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
    }

    companion object {
        private const val MAX_SAFE_DECODE_DIMENSION = 4096
    }
}
