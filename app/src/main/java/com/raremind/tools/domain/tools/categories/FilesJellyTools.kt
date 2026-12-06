package com.raremind.tools.domain.tools.categories

import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.ToolExec
import com.raremind.tools.domain.tools.ToolField
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.ToolResultMetric
import com.raremind.tools.domain.tools.ToolResultOutput
import com.raremind.tools.domain.tools.UtilityToolDef

object FilesJellyTools {
    private fun nativeFile(
        id: String,
        title: String,
        subtitle: String,
        op: String,
        kw: List<String>,
        fields: List<ToolField> = emptyList()
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.FILES, kw, kind = ToolKind.NATIVE_FILE_OP, nativeOp = op, fields = fields)

    private fun f(
        id: String,
        title: String,
        subtitle: String,
        kw: List<String>,
        fields: List<ToolField>,
        action: String = "Run",
        exec: (Map<String, String>) -> ToolResultOutput
    ) = UtilityToolDef(id, title, subtitle, ToolCategory.FILES, kw, fields = fields, actionLabel = action, execute = exec)

    val all: List<UtilityToolDef> = listOf(
        // 1..8 Real Android File Studio Operations (SAF Picker -> Process -> Export/Share)
        nativeFile("file_zip_create", "ZIP Archive Creator", "Bundle multiple local files into a compressed .zip archive", "zip_create", listOf("zip", "archive", "compress")),
        nativeFile("file_zip_inspect", "ZIP Contents & Size Inspector", "List files, folders and sizes inside any local .zip archive", "zip_inspect", listOf("zip", "unzip", "inspect", "list")),
        nativeFile("file_magic_bytes", "File Type & Magic Bytes Detector", "Identify true file format from header bytes (PDF, PNG, ZIP, MP4)", "magic_bytes", listOf("magic", "mime", "signature", "detect")),
        nativeFile("file_hex_dump", "Binary File Hex & ASCII Viewer", "Inspect first 512 bytes of any file in Hex + ASCII columns", "hex_dump", listOf("hex", "binary", "dump", "bytes")),
        nativeFile("file_checksum_all", "File Hasher (SHA-256 / SHA-1 / MD5)", "Compute cryptographic integrity hashes for any local file", "file_hash", listOf("sha256", "md5", "checksum", "verify")),
        nativeFile("file_compare_exact", "Two-File Exact Byte Comparer", "Verify if 2 local files are 100% byte-for-byte identical", "compare_files", listOf("compare", "diff", "duplicate", "verify")),
        nativeFile("file_aes_encrypt", "AES-256 File Encryptor (.enc)", "Lock any file locally with PBKDF2 + AES-256-GCM password", "aes_encrypt_file", listOf("encrypt", "lock", "aes", "file"),
            listOf(ToolField.TextField("a", "Encryption Password (min 4 chars)", "", ""))),
        nativeFile("file_aes_decrypt", "AES-256 File Decryptor", "Unlock an encrypted .enc file back to original bytes", "aes_decrypt_file", listOf("decrypt", "unlock", "aes"),
            listOf(ToolField.TextField("a", "Decryption Password", "", ""))),

        // 9..16 File Naming, Path, Storage & Checksum Utilities
        f("file_safe_name", "Cross-Platform Filename Sanitizer", "Clean illegal characters for Windows, macOS, Android & Linux", listOf("filename", "sanitize", "clean"),
            listOf(ToolField.TextField("name", "Raw Filename", "Report: 2026/Q4 <Final>?.pdf", "Report: 2026/Q4 <Final>?.pdf")), "Sanitize") { m ->
            val cleaned = ToolExec.str(m, "name").replace(Regex("[<>:\"/\\\\|?*\\x00-\\x1F]"), "_").replace(Regex("_+"), "_").trim('_', '.', ' ')
            val safe = cleaned.ifBlank { "untitled_file" }
            ToolResultOutput(safe, copyText = safe)
        },
        f("file_sig_lookup", "File Extension & Magic Byte Reference", "Look up expected header bytes & MIME type by extension", listOf("extension", "mime", "header", "magic"),
            listOf(ToolField.ChoiceField("ext", "File Extension", listOf(".pdf", ".png", ".jpg", ".zip", ".mp4", ".webp", ".gz", ".sqlite"), 0)), "Lookup") { m ->
            val d = when (ToolExec.str(m, "ext")) {
                ".pdf" -> "Header: 25 50 44 46 (%PDF) | MIME: application/pdf"
                ".png" -> "Header: 89 50 4E 47 0D 0A 1A 0A | MIME: image/png"
                ".jpg" -> "Header: FF D8 FF | MIME: image/jpeg"
                ".zip" -> "Header: 50 4B 03 04 (PK..) | MIME: application/zip"
                ".mp4" -> "Offset 4: 66 74 79 70 (ftyp) | MIME: video/mp4"
                ".webp" -> "Header: 52 49 46 46 .. 57 45 42 50 | MIME: image/webp"
                ".gz" -> "Header: 1F 8B | MIME: application/gzip"
                else -> "Header: 53 51 4C 69 74 65 (SQLite format 3) | MIME: application/vnd.sqlite3"
            }
            ToolResultOutput(d.substringBefore(" |"), detailText = d, copyText = d)
        },
        f("file_raid_calc", "RAID Usable Storage Calculator", "Compute usable TB & fault tolerance for RAID 0, 1, 5, 6 & 10", listOf("raid", "nas", "storage", "tb"),
            listOf(
                ToolField.NumberField("drives", "Drive Count", "4", "4", false),
                ToolField.NumberField("tb", "Capacity / Drive (TB)", "4", "4"),
                ToolField.ChoiceField("lvl", "RAID Level", listOf("RAID 0", "RAID 1", "RAID 5", "RAID 6", "RAID 10"), 2)
            ), "Calculate") { m ->
            val n = ToolExec.intVal(m, "drives", 4).coerceAtLeast(2)
            val tb = ToolExec.num(m, "tb", 4.0)
            val usable = when (ToolExec.str(m, "lvl")) {
                "RAID 0" -> n * tb
                "RAID 1" -> tb
                "RAID 5" -> (n - 1) * tb
                "RAID 6" -> (n - 2).coerceAtLeast(0) * tb
                else -> (n / 2) * tb
            }
            ToolResultOutput("${ToolExec.fmt(usable, 1)} TB Usable", metrics = listOf(ToolResultMetric("Raw Pool", "${ToolExec.fmt(n * tb, 1)} TB"), ToolResultMetric("Efficiency", "${ToolExec.fmt((usable / (n * tb)) * 100, 0)}%")))
        },
        f("file_transfer_speed", "USB / LAN File Transfer Time Calc", "Estimate copy duration across USB 2.0, USB 3.0, Wi-Fi & 1GbE", listOf("transfer", "usb", "lan", "copy"),
            listOf(
                ToolField.NumberField("gb", "Folder Size (GB)", "25", "25"),
                ToolField.ChoiceField("bus", "Connection", listOf("USB 2.0 (~35 MB/s)", "USB 3.0 (~180 MB/s)", "NVMe USB-C (~900 MB/s)", "1GbE LAN (~112 MB/s)", "Wi-Fi 6 (~65 MB/s)"), 1)
            ), "Estimate") { m ->
            val mb = ToolExec.num(m, "gb", 25.0) * 1024.0
            val mbps = when {
                ToolExec.str(m, "bus").contains("2.0") -> 35.0
                ToolExec.str(m, "bus").contains("NVMe") -> 900.0
                ToolExec.str(m, "bus").contains("1GbE") -> 112.0
                ToolExec.str(m, "bus").contains("Wi-Fi") -> 65.0
                else -> 180.0
            }
            val sec = (mb / mbps).toLong()
            ToolResultOutput(ToolExec.formatDurationSeconds(sec), metrics = listOf(ToolResultMetric("Speed", "${mbps.toInt()} MB/s")))
        },
        f("file_sha256sums", "SHA256SUMS Manifest Formatter", "Format hash + filename entries into standard Linux SHA256SUMS file", listOf("sha256sums", "manifest", "linux"),
            listOf(
                ToolField.TextField("hash", "SHA-256 Hex", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"),
                ToolField.TextField("fn", "Filename", "release-v2.0.apk", "release-v2.0.apk")
            ), "Format") { m ->
            val out = "${ToolExec.str(m, "hash").trim().lowercase()}  ${ToolExec.str(m, "fn").trim()}"
            ToolResultOutput("SHA256SUMS Entry", detailText = out, copyText = out)
        },
        f("file_path_norm", "POSIX ↔ Windows Path Normalizer", "Convert file paths cleanly between / and \\ separators", listOf("path", "windows", "linux", "slash"),
            listOf(
                ToolField.TextField("p", "File Path", "C:\\Users\\Ali\\Documents\\app\\build.gradle.kts", "C:\\Users\\Ali\\Documents\\app\\build.gradle.kts"),
                ToolField.ChoiceField("t", "Style", listOf("POSIX (/)", "Windows (\\)"), 0)
            ), "Normalize") { m ->
            val raw = ToolExec.str(m, "p").trim()
            val out = if (ToolExec.str(m, "t").startsWith("POSIX")) raw.replace("\\", "/").replace(Regex("/+"), "/")
            else raw.replace("/", "\\").replace(Regex("\\\\+"), "\\")
            ToolResultOutput(out, copyText = out)
        },
        f("file_block_slack", "4K Disk Cluster & Slack Size Calc", "Calculate true disk allocation size using 4KB/64KB clusters", listOf("disk", "cluster", "4k", "bytes"),
            listOf(
                ToolField.NumberField("bytes", "Logical File Bytes", "5200", "5200", false),
                ToolField.ChoiceField("blk", "Cluster Size", listOf("4096 B (4 KB)", "65536 B (64 KB)", "512 B Sector"), 0)
            ), "Calculate") { m ->
            val b = ToolExec.num(m, "bytes", 5200.0).toLong().coerceAtLeast(0L)
            val blk = ToolExec.str(m, "blk", "4096").substringBefore(" ").toLongOrNull() ?: 4096L
            val alloc = if (b == 0L) 0L else ((b + blk - 1L) / blk) * blk
            ToolResultOutput("$alloc bytes on disk", metrics = listOf(ToolResultMetric("Slack Waste", "${alloc - b} bytes")))
        },
        f("file_lf_crlf_size", "Line-Ending Size & CRLF/LF Counter", "Analyze line count and exact byte difference between LF & CRLF", listOf("crlf", "lf", "bytes", "text"),
            listOf(ToolField.TextField("txt", "Text Sample", "line 1\nline 2\nline 3", "line 1\nline 2\nline 3", false, 3)), "Analyze") { m ->
            val txt = ToolExec.str(m, "txt")
            val norm = txt.replace("\r\n", "\n")
            val breaks = norm.count { it == '\n' }
            val lfBytes = norm.toByteArray().size
            val crlfBytes = norm.replace("\n", "\r\n").toByteArray().size
            ToolResultOutput("LF: $lfBytes B · CRLF: $crlfBytes B", metrics = listOf(ToolResultMetric("Line Breaks", "$breaks")))
        }
    )
}
