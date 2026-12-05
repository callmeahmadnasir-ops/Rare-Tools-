package com.raremind.tools.ui.viewmodel

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.raremind.tools.data.local.HistoryRecordEntity
import com.raremind.tools.data.local.HistoryRepository
import com.raremind.tools.data.local.LocalCacheManager
import com.raremind.tools.data.local.ToolType
import com.raremind.tools.domain.FormatUtils
import com.raremind.tools.domain.QrCodeEngine
import com.raremind.tools.domain.QrColorPreset
import com.raremind.tools.domain.QrContentType
import com.raremind.tools.domain.QrErrorCorrection
import com.raremind.tools.domain.QrSavedResult
import com.raremind.tools.domain.WifiSecurity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class QrGeneratorUiState(
    val contentType: QrContentType = QrContentType.URL,
    val textInput: String = "",
    val urlInput: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: WifiSecurity = WifiSecurity.WPA,
    val emailAddress: String = "",
    val emailSubject: String = "",
    val errorCorrection: QrErrorCorrection = QrErrorCorrection.MEDIUM,
    val colorPreset: QrColorPreset = QrColorPreset.CLASSIC,
    val resolvedPayload: String = "",
    val previewBitmap: Bitmap? = null,
    val isRendering: Boolean = false,
    val isSaving: Boolean = false,
    val lastSaved: QrSavedResult? = null,
    val errorMessage: String? = null
)

class QrGeneratorViewModel(
    private val engine: QrCodeEngine,
    private val repository: HistoryRepository,
    private val cacheManager: LocalCacheManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrGeneratorUiState())
    val uiState: StateFlow<QrGeneratorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var renderJob: Job? = null
    private var pendingSafFile: File? = null

    fun selectContentType(type: QrContentType) {
        updateAndRender { it.copy(contentType = type, lastSaved = null) }
    }

    fun updateTextInput(value: String) {
        updateAndRender { it.copy(textInput = value, lastSaved = null) }
    }

    fun updateUrlInput(value: String) {
        updateAndRender { it.copy(urlInput = value, lastSaved = null) }
    }

    fun updateWifiSsid(value: String) {
        updateAndRender { it.copy(wifiSsid = value, lastSaved = null) }
    }

    fun updateWifiPassword(value: String) {
        updateAndRender { it.copy(wifiPassword = value, lastSaved = null) }
    }

    fun updateWifiSecurity(security: WifiSecurity) {
        updateAndRender { it.copy(wifiSecurity = security, lastSaved = null) }
    }

    fun updateEmailAddress(value: String) {
        updateAndRender { it.copy(emailAddress = value, lastSaved = null) }
    }

    fun updateEmailSubject(value: String) {
        updateAndRender { it.copy(emailSubject = value, lastSaved = null) }
    }

    fun updateErrorCorrection(level: QrErrorCorrection) {
        updateAndRender { it.copy(errorCorrection = level, lastSaved = null) }
    }

    fun updateColorPreset(preset: QrColorPreset) {
        updateAndRender { it.copy(colorPreset = preset, lastSaved = null) }
    }

    private fun updateAndRender(transform: (QrGeneratorUiState) -> QrGeneratorUiState) {
        _uiState.update(transform)
        val state = _uiState.value
        val payload = engine.buildPayload(
            type = state.contentType,
            textInput = state.textInput,
            urlInput = state.urlInput,
            wifiSsid = state.wifiSsid,
            wifiPassword = state.wifiPassword,
            wifiSecurity = state.wifiSecurity,
            emailAddress = state.emailAddress,
            emailSubject = state.emailSubject
        )
        _uiState.update { it.copy(resolvedPayload = payload, errorMessage = null) }

        renderJob?.cancel()
        if (payload.isBlank()) {
            _uiState.update { it.copy(previewBitmap = null, isRendering = false) }
            return
        }

        renderJob = viewModelScope.launch {
            _uiState.update { it.copy(isRendering = true) }
            delay(120L)
            engine.renderQrBitmap(
                payload = payload,
                sizePx = 768,
                errorCorrection = state.errorCorrection,
                colorPreset = state.colorPreset
            ).onSuccess { bitmap ->
                _uiState.update { it.copy(previewBitmap = bitmap, isRendering = false, errorMessage = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRendering = false,
                        errorMessage = err.message ?: "Unable to encode QR payload"
                    )
                }
            }
        }
    }

    fun saveToHistoryAndTemp(onSavedFile: ((QrSavedResult) -> Unit)? = null) {
        val state = _uiState.value
        if (state.resolvedPayload.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            engine.saveQrToTempFile(
                payload = state.resolvedPayload,
                errorCorrection = state.errorCorrection,
                colorPreset = state.colorPreset
            ).onSuccess { saved ->
                val title = buildHistoryTitle(state)
                val summary = "${state.contentType.label} · ${FormatUtils.formatBytes(saved.sizeBytes)} · EC-${state.errorCorrection.zxingLevel.name}"

                repository.addRecord(
                    HistoryRecordEntity(
                        toolType = ToolType.QR_GENERATOR.name,
                        title = title,
                        summary = summary,
                        filePath = saved.outputFile.absolutePath,
                        originalSizeBytes = saved.sizeBytes,
                        outputSizeBytes = saved.sizeBytes,
                        widthPx = saved.resolutionPx,
                        heightPx = saved.resolutionPx,
                        mimeType = "image/png",
                        extraPayload = saved.payload
                    )
                )

                _uiState.update { it.copy(isSaving = false, lastSaved = saved) }
                if (onSavedFile != null) {
                    onSavedFile(saved)
                } else {
                    _events.emit("Saved QR code to local temp cache & history")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Failed to save QR image"
                    )
                }
            }
        }
    }

    fun saveToGallery(
        onNeedSafCreateDocument: (suggestedName: String, mimeType: String) -> Unit
    ) {
        val existing = _uiState.value.lastSaved?.takeIf { it.outputFile.exists() }
        if (existing != null) {
            exportSavedToGallery(existing, onNeedSafCreateDocument)
        } else {
            saveToHistoryAndTemp { saved ->
                exportSavedToGallery(saved, onNeedSafCreateDocument)
            }
        }
    }

    private fun exportSavedToGallery(
        saved: QrSavedResult,
        onNeedSafCreateDocument: (suggestedName: String, mimeType: String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModelScope.launch {
                val ok = cacheManager.saveToGalleryQPlus(
                    sourceFile = saved.outputFile,
                    displayName = saved.displayName,
                    mimeType = "image/png"
                )
                _events.emit(if (ok) "QR PNG saved to Pictures/Rare Tools" else "Could not save QR code")
            }
        } else {
            pendingSafFile = saved.outputFile
            onNeedSafCreateDocument(saved.displayName, "image/png")
        }
    }

    fun completeSafSave(uri: Uri?) {
        val file = pendingSafFile
        pendingSafFile = null
        if (file == null || uri == null) return
        viewModelScope.launch {
            val ok = cacheManager.copyFileToUri(file, uri)
            _events.emit(if (ok) "Saved QR PNG locally" else "Could not save QR PNG")
        }
    }

    fun shareCurrentQr(onReadyIntent: (Intent) -> Unit) {
        val existing = _uiState.value.lastSaved?.takeIf { it.outputFile.exists() }
        if (existing != null) {
            cacheManager.getShareIntent(
                file = existing.outputFile,
                mimeType = "image/png",
                chooserTitle = "Share QR code"
            )?.let(onReadyIntent)
        } else {
            saveToHistoryAndTemp { saved ->
                cacheManager.getShareIntent(
                    file = saved.outputFile,
                    mimeType = "image/png",
                    chooserTitle = "Share QR code"
                )?.let(onReadyIntent)
            }
        }
    }

    private fun buildHistoryTitle(state: QrGeneratorUiState): String {
        val raw = when (state.contentType) {
            QrContentType.TEXT -> state.textInput.trim()
            QrContentType.URL -> state.urlInput.trim()
            QrContentType.WIFI -> "Wi-Fi: ${state.wifiSsid.trim()}"
            QrContentType.EMAIL -> state.emailAddress.trim()
        }
        return if (raw.length > 36) raw.take(36) + "…" else raw.ifBlank { "QR Code" }
    }

    class Factory(
        private val engine: QrCodeEngine,
        private val repository: HistoryRepository,
        private val cacheManager: LocalCacheManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QrGeneratorViewModel(engine, repository, cacheManager) as T
        }
    }
}
