package com.raremind.tools.domain.tools

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.DecimalFormat
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.math.roundToLong

internal object ToolExec {
    private val dec2 = DecimalFormat("#,##0.##")
    private val dec4 = DecimalFormat("#,##0.####")
    private val rng = SecureRandom()

    fun num(inputs: Map<String, String>, key: String, default: Double = 0.0): Double {
        return inputs[key]?.trim()?.replace(",", "")?.toDoubleOrNull() ?: default
    }

    fun numOrNull(inputs: Map<String, String>, key: String): Double? {
        return inputs[key]?.trim()?.replace(",", "")?.toDoubleOrNull()
    }

    fun intVal(inputs: Map<String, String>, key: String, default: Int = 0): Int {
        return inputs[key]?.trim()?.replace(",", "")?.toDoubleOrNull()?.toInt() ?: default
    }

    fun str(inputs: Map<String, String>, key: String, default: String = ""): String {
        return inputs[key]?.takeIf { it.isNotEmpty() } ?: default
    }

    fun numList(raw: String): List<Double> {
        return raw.split(",", "\n", ";", " ")
            .mapNotNull { it.trim().toDoubleOrNull() }
    }

    fun lines(raw: String): List<String> {
        return raw.replace("\r\n", "\n").split("\n")
    }

    fun fmt(value: Double, decimals: Int = 2): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        return when {
            decimals <= 2 -> dec2.format(value)
            decimals <= 4 -> dec4.format(value)
            else -> String.format(Locale.US, "%.${decimals}f", value)
        }
    }

    fun err(msg: String): ToolResultOutput = ToolResultOutput(headline = msg, isError = true)

    fun hashHex(algorithm: String, input: String): String {
        val bytes = MessageDigest.getInstance(algorithm).digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun aesEncryptBase64(plainText: String, password: String): String {
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveAesKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(salt.size + iv.size + ct.size)
        System.arraycopy(salt, 0, combined, 0, salt.size)
        System.arraycopy(iv, 0, combined, salt.size, iv.size)
        System.arraycopy(ct, 0, combined, salt.size + iv.size, ct.size)
        return java.util.Base64.getEncoder().encodeToString(combined)
    }

    fun aesDecryptBase64(cipherBase64: String, password: String): String {
        val all = java.util.Base64.getDecoder().decode(cipherBase64.trim())
        require(all.size > 28) { "Invalid encrypted payload" }
        val salt = all.copyOfRange(0, 16)
        val iv = all.copyOfRange(16, 28)
        val ct = all.copyOfRange(28, all.size)
        val key = deriveAesKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    private fun deriveAesKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 10_000, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    fun gcd(a: Long, b: Long): Long {
        var x = abs(a)
        var y = abs(b)
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0L) 1L else x
    }

    fun lcm(a: Long, b: Long): Long {
        if (a == 0L || b == 0L) return 0L
        return abs((a / gcd(a, b)) * b)
    }

    fun parseHexColor(raw: String): Int? {
        val cleaned = raw.trim().removePrefix("#")
        return when (cleaned.length) {
            3 -> {
                val expanded = cleaned.map { "$it$it" }.joinToString("")
                ("FF$expanded").toLongOrNull(16)?.toInt()
            }
            6 -> ("FF$cleaned").toLongOrNull(16)?.toInt()
            8 -> cleaned.toLongOrNull(16)?.toInt()
            else -> null
        }
    }

    fun colorHex6(rgbInt: Int): String = "#%06X".format(rgbInt and 0xFFFFFF)

    fun formatDurationSeconds(totalSeconds: Long): String {
        val sec = totalSeconds.coerceAtLeast(0L)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}
