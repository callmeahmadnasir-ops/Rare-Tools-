package com.raremind.tools.domain

import android.graphics.Bitmap
import com.raremind.tools.data.local.LocalCacheManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class QrContentType(val label: String) {
    TEXT("Text"),
    URL("URL"),
    WIFI("Wi-Fi"),
    EMAIL("Email")
}

enum class QrErrorCorrection(val label: String, val zxingLevel: ErrorCorrectionLevel) {
    LOW("L · 7%", ErrorCorrectionLevel.L),
    MEDIUM("M · 15%", ErrorCorrectionLevel.M),
    QUARTILE("Q · 25%", ErrorCorrectionLevel.Q),
    HIGH("H · 30%", ErrorCorrectionLevel.H)
}

enum class QrColorPreset(
    val label: String,
    val foregroundArgb: Int,
    val backgroundArgb: Int
) {
    CLASSIC("Classic", 0xFF121619.toInt(), 0xFFFFFFFF.toInt()),
    TEAL("Forest", 0xFF0A4F4F.toInt(), 0xFFF6F7F4.toInt()),
    NAVY("Midnight", 0xFF13293D.toInt(), 0xFFFFFFFF.toInt()),
    TERRACOTTA("Clay", 0xFF8C320E.toInt(), 0xFFFFF8F2.toInt())
}

enum class WifiSecurity(val label: String, val code: String) {
    WPA("WPA/WPA2", "WPA"),
    WEP("WEP", "WEP"),
    NONE("Open", "nopass")
}

data class QrSavedResult(
    val outputFile: File,
    val displayName: String,
    val sizeBytes: Long,
    val resolutionPx: Int,
    val payload: String
)

class QrCodeEngine(private val cacheManager: LocalCacheManager) {

    fun buildPayload(
        type: QrContentType,
        textInput: String,
        urlInput: String,
        wifiSsid: String,
        wifiPassword: String,
        wifiSecurity: WifiSecurity,
        emailAddress: String,
        emailSubject: String
    ): String {
        return when (type) {
            QrContentType.TEXT -> textInput.trim()
            QrContentType.URL -> {
                val clean = urlInput.trim()
                if (clean.isEmpty()) "" else {
                    if (clean.startsWith("http://", ignoreCase = true) ||
                        clean.startsWith("https://", ignoreCase = true)
                    ) {
                        clean
                    } else {
                        "https://$clean"
                    }
                }
            }
            QrContentType.WIFI -> {
                val ssid = escapeWifiField(wifiSsid.trim())
                if (ssid.isEmpty()) "" else {
                    val pass = escapeWifiField(wifiPassword)
                    if (wifiSecurity == WifiSecurity.NONE) {
                        "WIFI:T:nopass;S:$ssid;;"
                    } else {
                        "WIFI:T:${wifiSecurity.code};S:$ssid;P:$pass;;"
                    }
                }
            }
            QrContentType.EMAIL -> {
                val email = emailAddress.trim()
                if (email.isEmpty()) "" else {
                    val subj = emailSubject.trim()
                    if (subj.isEmpty()) "mailto:$email" else "mailto:$email?subject=${encodeMailQuery(subj)}"
                }
            }
        }
    }

    suspend fun renderQrBitmap(
        payload: String,
        sizePx: Int = 768,
        errorCorrection: QrErrorCorrection = QrErrorCorrection.MEDIUM,
        colorPreset: QrColorPreset = QrColorPreset.CLASSIC
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            require(payload.isNotBlank()) { "Payload cannot be empty" }
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to errorCorrection.zxingLevel,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(
                payload,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val fg = colorPreset.foregroundArgb
            val bg = colorPreset.backgroundArgb

            for (y in 0 until height) {
                val rowOffset = y * width
                for (x in 0 until width) {
                    pixels[rowOffset + x] = if (matrix.get(x, y)) fg else bg
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }
    }

    suspend fun saveQrToTempFile(
        payload: String,
        errorCorrection: QrErrorCorrection,
        colorPreset: QrColorPreset,
        exportResolutionPx: Int = 1024
    ): Result<QrSavedResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderQrBitmap(
                payload = payload,
                sizePx = exportResolutionPx,
                errorCorrection = errorCorrection,
                colorPreset = colorPreset
            ).getOrThrow()

            val file = cacheManager.createQrTempFile()
            try {
                FileOutputStream(file).use { fos ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    if (!ok) error("Failed to encode QR PNG")
                    fos.flush()
                }
                QrSavedResult(
                    outputFile = file,
                    displayName = file.name,
                    sizeBytes = file.length(),
                    resolutionPx = exportResolutionPx,
                    payload = payload
                )
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun escapeWifiField(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
    }

    private fun encodeMailQuery(value: String): String {
        return value.replace(" ", "%20")
    }
}
