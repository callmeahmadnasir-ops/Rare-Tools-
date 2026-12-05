package com.raremind.tools.domain

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.raremind.tools.R
import com.raremind.tools.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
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
    val localFile: File,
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

class ImageStreamOpenException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class ImageCompressorEngine(
    private val context: Context,
    private val cacheManager: LocalCacheManager
) {

    suspend fun inspectImage(uri: Uri): Result<SourceImageMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            var displayName = uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
                ?: "photo.jpg"
            var queriedSize = 0L

            runCatching {
                resolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            queriedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }
            }

            val ext = resolveExtension(resolver, uri, displayName)
            if (!displayName.contains('.')) {
                displayName = "$displayName.$ext"
            }

            // Copy immediately into app-local temporary cache so cloud / Photo Picker URIs
            // (Google Photos, Drive, one-time grants) remain readable without permission loss.
            val localFile = copyUriToLocalFile(resolver, uri, ext)
            cacheManager.cleanupOldSourceFiles(keepFile = localFile)

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(localFile.absolutePath, boundsOptions)

            var rawWidth = boundsOptions.outWidth
            var rawHeight = boundsOptions.outHeight
            var usedImageDecoderForBounds = false

            if ((rawWidth <= 0 || rawHeight <= 0) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val probed = runCatching {
                    val source = ImageDecoder.createSource(localFile)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        rawWidth = info.size.width
                        rawHeight = info.size.height
                        decoder.setTargetSize(1, 1)
                    }.recycle()
                }
                if (probed.isSuccess) {
                    usedImageDecoderForBounds = true
                }
            }

            if (rawWidth <= 0 || rawHeight <= 0) {
                localFile.delete()
                cacheManager.refreshStats()
                throw ImageStreamOpenException(context.getString(R.string.compressor_error_open_stream))
            }

            val orientation = if (usedImageDecoderForBounds) {
                ExifInterface.ORIENTATION_NORMAL
            } else {
                readExifOrientation(localFile)
            }
            val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE

            val width = if (rotated) rawHeight else rawWidth
            val height = if (rotated) rawWidth else rawHeight
            val finalSize = if (localFile.length() > 0L) localFile.length() else queriedSize

            cacheManager.refreshStats()

            SourceImageMeta(
                uri = uri,
                localFile = localFile,
                displayName = displayName,
                sizeBytes = finalSize,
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
            val workingFile = if (source.localFile.exists() && source.localFile.length() > 0L) {
                source.localFile
            } else {
                val ext = resolveExtension(resolver, source.uri, source.displayName)
                copyUriToLocalFile(resolver, source.uri, ext).also { copied ->
                    cacheManager.cleanupOldSourceFiles(keepFile = copied)
                }
            }

            val targetMaxPx = config.maxDimension.maxPx ?: MAX_SAFE_DECODE_DIMENSION

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(workingFile.absolutePath, boundsOptions)

            var orientedBitmap: Bitmap? = null
            if (boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
                val sampleSize = calculateInSampleSize(
                    rawWidth = boundsOptions.outWidth,
                    rawHeight = boundsOptions.outHeight,
                    maxEdge = targetMaxPx
                )
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeFile(workingFile.absolutePath, decodeOptions)
                if (decoded != null) {
                    val rotated = applyExifOrientation(decoded, readExifOrientation(workingFile))
                    if (rotated !== decoded) {
                        decoded.recycle()
                    }
                    orientedBitmap = rotated
                }
            }

            if (orientedBitmap == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                orientedBitmap = runCatching {
                    val imageSource = ImageDecoder.createSource(workingFile)
                    ImageDecoder.decodeBitmap(imageSource) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val w = info.size.width
                        val h = info.size.height
                        val longest = max(w, h)
                        if (longest > targetMaxPx && longest > 0) {
                            val scale = targetMaxPx.toFloat() / longest.toFloat()
                            decoder.setTargetSize(
                                (w * scale).roundToInt().coerceAtLeast(1),
                                (h * scale).roundToInt().coerceAtLeast(1)
                            )
                        }
                    }
                }.getOrNull()
            }

            val readyBitmap = orientedBitmap
                ?: throw ImageStreamOpenException(context.getString(R.string.compressor_error_open_stream))

            val finalBitmap = scaleIfNeeded(readyBitmap, config.maxDimension.maxPx)
            if (finalBitmap !== readyBitmap) {
                readyBitmap.recycle()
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

                cacheManager.refreshStats()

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

    private fun copyUriToLocalFile(
        resolver: ContentResolver,
        uri: Uri,
        extension: String
    ): File {
        val localFile = cacheManager.createSourceTempFile(extension)
        val inputStream = openRobustInputStream(resolver, uri)
            ?: run {
                localFile.delete()
                throw ImageStreamOpenException(context.getString(R.string.compressor_error_open_stream))
            }

        val copiedBytes = try {
            inputStream.use { input ->
                FileOutputStream(localFile).use { output ->
                    val bytes = input.copyTo(output)
                    output.flush()
                    bytes
                }
            }
        } catch (t: Throwable) {
            localFile.delete()
            throw ImageStreamOpenException(
                context.getString(R.string.compressor_error_open_stream),
                t
            )
        }

        if (copiedBytes <= 0L || !localFile.exists() || localFile.length() <= 0L) {
            localFile.delete()
            throw ImageStreamOpenException(context.getString(R.string.compressor_error_open_stream))
        }

        return localFile
    }

    private fun openRobustInputStream(resolver: ContentResolver, uri: Uri): InputStream? {
        // 1. Standard content stream
        runCatching { resolver.openInputStream(uri) }
            .getOrNull()
            ?.let { return it }

        // 2. Typed asset descriptor (handles virtual/cloud streams such as Google Drive / Photos)
        runCatching { resolver.openTypedAssetFileDescriptor(uri, "image/*", null)?.createInputStream() }
            .getOrNull()
            ?.let { return it }

        // 3. Explicit stream MIME type from provider
        runCatching {
            resolver.getStreamTypes(uri, "image/*")
                ?.firstOrNull()
                ?.let { mime -> resolver.openTypedAssetFileDescriptor(uri, mime, null)?.createInputStream() }
        }.getOrNull()?.let { return it }

        // 4. Generic asset file descriptor
        runCatching { resolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }
            .getOrNull()
            ?.let { return it }

        // 5. Raw ParcelFileDescriptor fallback
        runCatching {
            resolver.openFileDescriptor(uri, "r")?.let { pfd ->
                ParcelFileDescriptor.AutoCloseInputStream(pfd)
            }
        }.getOrNull()?.let { return it }

        return null
    }

    private fun resolveExtension(resolver: ContentResolver, uri: Uri, displayName: String): String {
        val mime = runCatching { resolver.getType(uri) }.getOrNull()
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank()) return fromMime
        val fromName = displayName.substringAfterLast('.', "")
        if (fromName.isNotBlank() && fromName.length <= 5) return fromName
        return "jpg"
    }

    private fun readExifOrientation(file: File): Int {
        return runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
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
