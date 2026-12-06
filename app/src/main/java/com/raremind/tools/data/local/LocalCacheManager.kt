package com.raremind.tools.data.local

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CacheStats(
    val totalBytes: Long = 0L,
    val fileCount: Int = 0,
    val compressedCount: Int = 0,
    val qrCount: Int = 0
)

class LocalCacheManager(private val context: Context) {

    private val rootTempDir: File
        get() = File(context.cacheDir, ROOT_TEMP_FOLDER).apply { if (!exists()) mkdirs() }

    private val compressedDir: File
        get() = File(rootTempDir, COMPRESSED_SUBFOLDER).apply { if (!exists()) mkdirs() }

    private val qrDir: File
        get() = File(rootTempDir, QR_SUBFOLDER).apply { if (!exists()) mkdirs() }

    private val sourceDir: File
        get() = File(rootTempDir, SOURCE_SUBFOLDER).apply { if (!exists()) mkdirs() }

    private val studioDir: File
        get() = File(rootTempDir, "studio").apply { if (!exists()) mkdirs() }

    private val _cacheStats = MutableStateFlow(CacheStats())
    val cacheStats: StateFlow<CacheStats> = _cacheStats.asStateFlow()

    suspend fun refreshStats(): CacheStats = withContext(Dispatchers.IO) {
        val compressedFiles = compressedDir.listFiles()?.filter { it.isFile }.orEmpty()
        val qrFiles = qrDir.listFiles()?.filter { it.isFile }.orEmpty()
        val sourceFiles = sourceDir.listFiles()?.filter { it.isFile }.orEmpty()
        val studioFiles = studioDir.listFiles()?.filter { it.isFile }.orEmpty()
        val extraCacheBytes = calculateAdditionalCacheBytes()

        val tempFilesBytes = compressedFiles.sumOf { it.length() } +
            qrFiles.sumOf { it.length() } +
            sourceFiles.sumOf { it.length() } +
            studioFiles.sumOf { it.length() }
        val stats = CacheStats(
            totalBytes = tempFilesBytes + extraCacheBytes,
            fileCount = compressedFiles.size + qrFiles.size + studioFiles.size,
            compressedCount = compressedFiles.size,
            qrCount = qrFiles.size
        )
        _cacheStats.value = stats
        stats
    }

    private fun calculateAdditionalCacheBytes(): Long {
        val rootCache = context.cacheDir ?: return 0L
        return rootCache.listFiles()
            ?.filter { it.name != ROOT_TEMP_FOLDER }
            ?.sumOf { dirSize(it) }
            ?: 0L
    }

    private fun dirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    fun createCompressedTempFile(extension: String): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(compressedDir, "compressed_${stamp}.$extension")
    }

    fun createQrTempFile(): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(qrDir, "qr_${stamp}.png")
    }

    fun createStudioTempFile(prefix: String, extension: String): File {
        val safePrefix = prefix.lowercase(Locale.US).filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "output" }
        val safeExt = extension.lowercase(Locale.US).filter { it.isLetterOrDigit() }.ifBlank { "bin" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(studioDir, "${safePrefix}_${stamp}.$safeExt")
    }

    suspend fun copyUriToTempFile(uri: Uri, extHint: String = "tmp"): File? = withContext(Dispatchers.IO) {
        val outFile = createSourceTempFile(extHint)
        val resolver = context.contentResolver
        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { out -> input.copyTo(out) }
                true
            } ?: false
        }.getOrDefault(false) || runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.createInputStream().use { input ->
                    outFile.outputStream().use { out -> input.copyTo(out) }
                }
                true
            } ?: false
        }.getOrDefault(false)

        if (copied && outFile.exists() && outFile.length() > 0L) outFile else {
            outFile.delete()
            null
        }
    }

    fun createSourceTempFile(extension: String): File {
        val safeExt = extension.lowercase(Locale.US)
            .filter { it.isLetterOrDigit() }
            .ifBlank { "tmp" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return File(sourceDir, "source_${stamp}.$safeExt")
    }

    fun cleanupOldSourceFiles(keepFile: File? = null) {
        sourceDir.listFiles()?.forEach { file ->
            if (file.isFile && (keepFile == null || file.absolutePath != keepFile.absolutePath)) {
                file.delete()
            }
        }
    }

    suspend fun deleteTempFile(path: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(path)
        val deleted = if (file.exists()) file.delete() else false
        refreshStats()
        deleted
    }

    suspend fun clearAllCache(): Long = withContext(Dispatchers.IO) {
        val bytesBefore = refreshStats().totalBytes
        context.cacheDir?.listFiles()?.forEach { child ->
            child.deleteRecursively()
        }
        compressedDir.mkdirs()
        qrDir.mkdirs()
        sourceDir.mkdirs()
        refreshStats()
        bytesBefore
    }

    fun fileExists(path: String): Boolean = path.isNotBlank() && File(path).exists()

    fun getShareIntent(file: File, mimeType: String, chooserTitle: String): Intent? {
        if (!file.exists()) return null
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Saves a temporary image file to the public Pictures/Rare Tools folder using MediaStore
     * on Android 10+ (API 29+) without needing any storage permissions.
     * Returns true if saved successfully.
     */
    suspend fun saveToGalleryQPlus(sourceFile: File, displayName: String, mimeType: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                return@withContext false
            }
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Rare Tools")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return@withContext false
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: return@withContext false
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
                true
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                false
            }
        }

    /**
     * Copies a temporary file to a user-selected Document URI (SAF CreateDocument) on API < 29.
     */
    suspend fun copyFileToUri(sourceFile: File, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists()) return@withContext false
            runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }

    companion object {
        private const val ROOT_TEMP_FOLDER = "raretools_temp"
        private const val COMPRESSED_SUBFOLDER = "compressed"
        private const val QR_SUBFOLDER = "qrcodes"
        private const val SOURCE_SUBFOLDER = "source_cache"
    }
}
