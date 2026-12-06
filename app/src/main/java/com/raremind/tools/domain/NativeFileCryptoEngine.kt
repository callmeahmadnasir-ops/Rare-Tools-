package com.raremind.tools.domain

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.raremind.tools.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.min

data class NativeFileMediaResult(
    val outputFile: File? = null,
    val mimeType: String = "application/octet-stream",
    val summary: String,
    val detailText: String = "",
    val copyText: String = ""
)

class NativeFileCryptoEngine(
    private val context: Context,
    private val cacheManager: LocalCacheManager
) {
    private val rng = SecureRandom()

    suspend fun processFileOp(
        uris: List<Uri>,
        op: String,
        paramA: String = ""
    ): Result<NativeFileMediaResult> = withContext(Dispatchers.IO) {
        runCatching {
            when (op) {
                "zip_create" -> createZip(uris)
                "zip_inspect" -> inspectZip(uris.firstOrNull() ?: error("Select a ZIP file"))
                "magic_bytes" -> inspectMagicBytes(uris.firstOrNull() ?: error("Select any file"))
                "hex_dump" -> hexDumpFile(uris.firstOrNull() ?: error("Select any file"))
                "file_hash" -> hashFile(uris.firstOrNull() ?: error("Select any file"))
                "compare_files" -> compareTwoFiles(uris)
                "aes_encrypt_file" -> encryptFile(uris.firstOrNull() ?: error("Select a file"), paramA)
                "aes_decrypt_file" -> decryptFile(uris.firstOrNull() ?: error("Select an encrypted .enc file"), paramA)
                "media_inspect" -> inspectMedia(uris.firstOrNull() ?: error("Select an audio or video file"))
                "video_frame" -> extractVideoFrame(
                    uris.firstOrNull() ?: error("Select a video file"),
                    paramA.toLongOrNull()?.coerceAtLeast(0L) ?: 1000L
                )
                else -> error("Unknown file operation")
            }
        }
    }

    private suspend fun createZip(uris: List<Uri>): NativeFileMediaResult {
        if (uris.isEmpty()) error("Select one or more files to zip")
        val outZip = cacheManager.createStudioTempFile("archive", "zip")
        val addedNames = mutableListOf<String>()
        ZipOutputStream(outZip.outputStream()).use { zos ->
            uris.forEachIndexed { idx, uri ->
                val displayName = resolveName(uri) ?: "file_${idx + 1}"
                val safeName = if (displayName in addedNames) "${idx + 1}_$displayName" else displayName
                addedNames.add(safeName)
                zos.putNextEntry(ZipEntry(safeName))
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.copyTo(zos)
                }
                zos.closeEntry()
            }
        }
        cacheManager.refreshStats()
        return NativeFileMediaResult(
            outputFile = outZip,
            mimeType = "application/zip",
            summary = "Zipped ${addedNames.size} file(s) · ${FormatUtils.formatBytes(outZip.length())}",
            detailText = addedNames.joinToString("\n") { "• $it" },
            copyText = addedNames.joinToString("\n")
        )
    }

    private suspend fun inspectZip(uri: Uri): NativeFileMediaResult {
        val entries = mutableListOf<String>()
        var totalRaw = 0L
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val sz = if (entry.size >= 0) FormatUtils.formatBytes(entry.size) else "?"
                    if (entry.size > 0) totalRaw += entry.size
                    entries.add("${if (entry.isDirectory) "[DIR]" else "[FILE]"} ${entry.name} ($sz)")
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: error("Cannot read ZIP stream")
        val detail = entries.ifEmpty { listOf("Archive is empty") }.joinToString("\n")
        return NativeFileMediaResult(
            summary = "${entries.size} entries · Raw ${FormatUtils.formatBytes(totalRaw)}",
            detailText = detail,
            copyText = detail
        )
    }

    private suspend fun inspectMagicBytes(uri: Uri): NativeFileMediaResult {
        val tmp = cacheManager.copyUriToTempFile(uri, "bin") ?: error("Unable to read file")
        try {
            val buf = ByteArray(min(32, tmp.length().toInt().coerceAtLeast(0)))
            tmp.inputStream().use { it.read(buf) }
            val hex = buf.joinToString(" ") { "%02X".format(it) }
            val detected = detectSignature(buf)
            val name = resolveName(uri) ?: tmp.name
            val detail = "File: $name\nSize: ${FormatUtils.formatBytes(tmp.length())}\nSignature: $detected\nFirst 32 Bytes:\n$hex"
            return NativeFileMediaResult(
                summary = detected,
                detailText = detail,
                copyText = detail
            )
        } finally {
            tmp.delete()
        }
    }

    private suspend fun hexDumpFile(uri: Uri): NativeFileMediaResult {
        val tmp = cacheManager.copyUriToTempFile(uri, "bin") ?: error("Unable to read file")
        try {
            val len = min(512, tmp.length().toInt().coerceAtLeast(0))
            val buf = ByteArray(len)
            tmp.inputStream().use { it.read(buf) }
            val dump = buildString {
                var offset = 0
                while (offset < len) {
                    val sliceEnd = min(offset + 8, len)
                    val hexPart = (offset until sliceEnd).joinToString(" ") { "%02X".format(buf[it]) }.padEnd(24, ' ')
                    val ascii = (offset until sliceEnd).map { idx ->
                        val c = buf[idx].toInt() and 0xFF
                        if (c in 32..126) c.toChar() else '.'
                    }.joinToString("")
                    appendLine("%04X: %s %s".format(offset, hexPart, ascii))
                    offset += 8
                }
            }.trim()
            return NativeFileMediaResult(
                summary = "Hex Dump (first $len of ${FormatUtils.formatBytes(tmp.length())})",
                detailText = dump,
                copyText = dump
            )
        } finally {
            tmp.delete()
        }
    }

    private suspend fun hashFile(uri: Uri): NativeFileMediaResult {
        val tmp = cacheManager.copyUriToTempFile(uri, "bin") ?: error("Unable to read file")
        try {
            val md5 = MessageDigest.getInstance("MD5")
            val sha1 = MessageDigest.getInstance("SHA-1")
            val sha256 = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(8192)
            tmp.inputStream().use { input ->
                while (true) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    md5.update(buf, 0, r)
                    sha1.update(buf, 0, r)
                    sha256.update(buf, 0, r)
                }
            }
            val toHex: (ByteArray) -> String = { b -> b.joinToString("") { "%02x".format(it) } }
            val s256 = toHex(sha256.digest())
            val detail = "SHA-256:\n$s256\n\nSHA-1:\n${toHex(sha1.digest())}\n\nMD5:\n${toHex(md5.digest())}"
            return NativeFileMediaResult(
                summary = "SHA-256: ${s256.take(18)}…",
                detailText = detail,
                copyText = s256
            )
        } finally {
            tmp.delete()
        }
    }

    private suspend fun compareTwoFiles(uris: List<Uri>): NativeFileMediaResult {
        if (uris.size < 2) error("Select 2 files to compare")
        val h1 = hashFile(uris[0]).copyText
        val h2 = hashFile(uris[1]).copyText
        val match = h1 == h2
        val detail = "File 1 SHA-256: $h1\nFile 2 SHA-256: $h2"
        return NativeFileMediaResult(
            summary = if (match) "Exact Identical Files" else "Files Are Different",
            detailText = detail,
            copyText = detail
        )
    }

    private suspend fun encryptFile(uri: Uri, password: String): NativeFileMediaResult {
        if (password.length < 4) error("Enter a password (min 4 characters)")
        val tmp = cacheManager.copyUriToTempFile(uri, "bin") ?: error("Unable to read file")
        try {
            val plain = tmp.readBytes()
            val salt = ByteArray(16).also { rng.nextBytes(it) }
            val iv = ByteArray(12).also { rng.nextBytes(it) }
            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val ct = cipher.doFinal(plain)
            val outFile = cacheManager.createStudioTempFile("encrypted", "enc")
            outFile.outputStream().use { out ->
                out.write(salt)
                out.write(iv)
                out.write(ct)
            }
            cacheManager.refreshStats()
            return NativeFileMediaResult(
                outputFile = outFile,
                mimeType = "application/octet-stream",
                summary = "AES-256-GCM Encrypted (${FormatUtils.formatBytes(outFile.length())})",
                detailText = "Saved encrypted file ${outFile.name}. Keep your password safe to decrypt."
            )
        } finally {
            tmp.delete()
        }
    }

    private suspend fun decryptFile(uri: Uri, password: String): NativeFileMediaResult {
        if (password.isEmpty()) error("Enter decryption password")
        val tmp = cacheManager.copyUriToTempFile(uri, "enc") ?: error("Unable to read file")
        try {
            val all = tmp.readBytes()
            if (all.size <= 28) error("Not a valid encrypted .enc file")
            val salt = all.copyOfRange(0, 16)
            val iv = all.copyOfRange(16, 28)
            val ct = all.copyOfRange(28, all.size)
            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(ct)
            val outFile = cacheManager.createStudioTempFile("decrypted", "bin")
            outFile.writeBytes(plain)
            cacheManager.refreshStats()
            return NativeFileMediaResult(
                outputFile = outFile,
                mimeType = "application/octet-stream",
                summary = "Decrypted (${FormatUtils.formatBytes(outFile.length())})",
                detailText = "Signature: ${detectSignature(plain.take(32).toByteArray())}"
            )
        } finally {
            tmp.delete()
        }
    }

    private suspend fun inspectMedia(uri: Uri): NativeFileMediaResult {
        val tmp = cacheManager.copyUriToTempFile(uri, "media") ?: error("Unable to read media file")
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(tmp.absolutePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) ?: "—"
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: "—"
            val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "—"
            val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE) ?: "—"
            val detail = buildString {
                appendLine("Duration: ${String.format("%.2f", durMs / 1000.0)} sec (${durMs} ms)")
                appendLine("MIME: $mime")
                appendLine("Video Size: $w x $h")
                appendLine("Bitrate: ${if (br != null) "${br / 1000} kbps" else "—"}")
                appendLine("Sample Rate: ${if (sr != "—") "$sr Hz" else "—"}")
                appendLine("File Size: ${FormatUtils.formatBytes(tmp.length())}")
            }.trim()
            return NativeFileMediaResult(
                summary = "${String.format("%.1f", durMs / 1000.0)}s · $mime",
                detailText = detail,
                copyText = detail
            )
        } finally {
            retriever.release()
            tmp.delete()
        }
    }

    private suspend fun extractVideoFrame(uri: Uri, timeMs: Long): NativeFileMediaResult {
        val tmp = cacheManager.copyUriToTempFile(uri, "mp4") ?: error("Unable to read video file")
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(tmp.absolutePath)
            val bmp = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: error("Could not extract frame from this video")
            val outPng = cacheManager.createStudioTempFile("video_frame", "png")
            outPng.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 94, it) }
            val w = bmp.width
            val h = bmp.height
            bmp.recycle()
            cacheManager.refreshStats()
            return NativeFileMediaResult(
                outputFile = outPng,
                mimeType = "image/png",
                summary = "Extracted ${w}x${h} frame at ${timeMs}ms",
                detailText = "Size: ${FormatUtils.formatBytes(outPng.length())}"
            )
        } finally {
            retriever.release()
            tmp.delete()
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 10_000, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun resolveName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun detectSignature(b: ByteArray): String {
        if (b.size >= 4 && b[0] == 0x25.toByte() && b[1] == 0x50.toByte() && b[2] == 0x44.toByte() && b[3] == 0x46.toByte()) return "PDF Document (%PDF)"
        if (b.size >= 4 && b[0] == 0x89.toByte() && b[1] == 0x50.toByte() && b[2] == 0x4E.toByte() && b[3] == 0x47.toByte()) return "PNG Image"
        if (b.size >= 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()) return "JPEG Image"
        if (b.size >= 4 && b[0] == 0x50.toByte() && b[1] == 0x4B.toByte() && b[2] == 0x03.toByte() && b[3] == 0x04.toByte()) return "ZIP Archive (or DOCX/APK/JAR)"
        if (b.size >= 4 && b[0] == 0x47.toByte() && b[1] == 0x49.toByte() && b[2] == 0x46.toByte()) return "GIF Image"
        if (b.size >= 12 && b[0] == 0x52.toByte() && b[1] == 0x49.toByte() && b[8] == 0x57.toByte() && b[9] == 0x45.toByte()) return "WebP Image (RIFF)"
        if (b.size >= 2 && b[0] == 0x1F.toByte() && b[1] == 0x8B.toByte()) return "GZIP Compressed"
        if (b.size >= 8 && b[4] == 0x66.toByte() && b[5] == 0x74.toByte() && b[6] == 0x79.toByte() && b[7] == 0x70.toByte()) return "MP4 / M4A Media (ftyp)"
        return "Plain Text / Custom Binary"
    }
}
