package com.raremind.tools.ui.viewmodel

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.raremind.tools.data.local.HistoryRecordEntity
import com.raremind.tools.data.local.HistoryRepository
import com.raremind.tools.data.local.LocalCacheManager
import com.raremind.tools.data.local.ToolType
import com.raremind.tools.domain.CompressionConfig
import com.raremind.tools.domain.CompressionFormat
import com.raremind.tools.domain.CompressionResult
import com.raremind.tools.domain.FormatUtils
import com.raremind.tools.domain.ImageCompressorEngine
import com.raremind.tools.domain.MaxDimensionPreset
import com.raremind.tools.domain.SourceImageMeta
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class ImageCompressorUiState(
    val sourceImage: SourceImageMeta? = null,
    val config: CompressionConfig = CompressionConfig(),
    val isLoadingImage: Boolean = false,
    val isCompressing: Boolean = false,
    val result: CompressionResult? = null,
    val errorMessage: String? = null
)

class ImageCompressorViewModel(
    private val engine: ImageCompressorEngine,
    private val repository: HistoryRepository,
    private val cacheManager: LocalCacheManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImageCompressorUiState())
    val uiState: StateFlow<ImageCompressorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var pendingSafFile: File? = null

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingImage = true, errorMessage = null, result = null) }
            engine.inspectImage(uri)
                .onSuccess { meta ->
                    _uiState.update {
                        it.copy(
                            sourceImage = meta,
                            isLoadingImage = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            sourceImage = null,
                            isLoadingImage = false,
                            errorMessage = err.message
                                ?: "Unable to open this photo. If it is stored on Google Photos or Google Drive, please download it to your device first and select it again."
                        )
                    }
                }
        }
    }

    fun updateFormat(format: CompressionFormat) {
        _uiState.update { it.copy(config = it.config.copy(format = format), result = null) }
    }

    fun updateQuality(quality: Int) {
        _uiState.update { it.copy(config = it.config.copy(quality = quality.coerceIn(10, 100))) }
    }

    fun updateMaxDimension(preset: MaxDimensionPreset) {
        _uiState.update { it.copy(config = it.config.copy(maxDimension = preset), result = null) }
    }

    fun compressSelectedImage() {
        val source = _uiState.value.sourceImage ?: return
        val config = _uiState.value.config

        viewModelScope.launch {
            _uiState.update { it.copy(isCompressing = true, errorMessage = null) }
            engine.compress(source, config)
                .onSuccess { res ->
                    val savedPct = FormatUtils.savingsPercent(res.originalSizeBytes, res.compressedSizeBytes)
                    val deltaText = if (savedPct >= 0) "-${savedPct}%" else "+${-savedPct}%"
                    val summary = "${FormatUtils.formatBytes(res.originalSizeBytes)} → ${FormatUtils.formatBytes(res.compressedSizeBytes)} · $deltaText"

                    repository.addRecord(
                        HistoryRecordEntity(
                            toolType = ToolType.IMAGE_COMPRESSOR.name,
                            title = res.displayName,
                            summary = summary,
                            filePath = res.outputFile.absolutePath,
                            originalSizeBytes = res.originalSizeBytes,
                            outputSizeBytes = res.compressedSizeBytes,
                            widthPx = res.outputWidth,
                            heightPx = res.outputHeight,
                            mimeType = res.format.mimeType,
                            extraPayload = "${res.format.label} · Q${res.quality}"
                        )
                    )

                    _uiState.update {
                        it.copy(
                            isCompressing = false,
                            result = res,
                            errorMessage = null
                        )
                    }
                    _events.emit("Compressed locally to ${FormatUtils.formatBytes(res.compressedSizeBytes)}")
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isCompressing = false,
                            errorMessage = err.message ?: "Compression failed"
                        )
                    }
                }
        }
    }

    fun saveResultToGallery(
        onNeedSafCreateDocument: (suggestedName: String, mimeType: String) -> Unit
    ) {
        val result = _uiState.value.result ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModelScope.launch {
                val ok = cacheManager.saveToGalleryQPlus(
                    sourceFile = result.outputFile,
                    displayName = result.displayName,
                    mimeType = result.format.mimeType
                )
                _events.emit(if (ok) "Saved to Pictures/Rare Tools" else "Could not save photo")
            }
        } else {
            pendingSafFile = result.outputFile
            onNeedSafCreateDocument(result.displayName, result.format.mimeType)
        }
    }

    fun completeSafSave(uri: Uri?) {
        val file = pendingSafFile
        pendingSafFile = null
        if (file == null || uri == null) return
        viewModelScope.launch {
            val ok = cacheManager.copyFileToUri(file, uri)
            _events.emit(if (ok) "Saved compressed image" else "Could not save photo")
        }
    }

    fun buildShareIntent(): Intent? {
        val result = _uiState.value.result ?: return null
        return cacheManager.getShareIntent(
            file = result.outputFile,
            mimeType = result.format.mimeType,
            chooserTitle = "Share compressed photo"
        )
    }

    class Factory(
        private val engine: ImageCompressorEngine,
        private val repository: HistoryRepository,
        private val cacheManager: LocalCacheManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ImageCompressorViewModel(engine, repository, cacheManager) as T
        }
    }
}
