package com.raremind.tools.ui.viewmodel

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.raremind.tools.data.local.CacheStats
import com.raremind.tools.data.local.HistoryRecordEntity
import com.raremind.tools.data.local.HistoryRepository
import com.raremind.tools.data.local.LocalCacheManager
import com.raremind.tools.domain.FormatUtils
import com.raremind.tools.domain.tools.ToolCatalog
import com.raremind.tools.domain.tools.ToolCategory
import com.raremind.tools.domain.tools.UtilityToolDef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class HistoryFilter {
    ALL,
    COMPRESSED,
    QR_CODES
}

class MainViewModel(
    private val repository: HistoryRepository,
    val cacheManager: LocalCacheManager
) : ViewModel() {

    val categories: List<ToolCategory> = ToolCatalog.categories
    val allTools: List<UtilityToolDef> = ToolCatalog.allTools

    val historyItems: StateFlow<List<HistoryRecordEntity>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val cacheStats: StateFlow<CacheStats> = repository.cacheStats

    val existingFilePaths: StateFlow<Set<String>> = combine(historyItems, cacheStats) { items, _ ->
        items.asSequence()
            .map { it.filePath }
            .filter { cacheManager.fileExists(it) }
            .toSet()
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptySet()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ToolCategory?>(null)
    val selectedCategory: StateFlow<ToolCategory?> = _selectedCategory.asStateFlow()

    private val _toolsSearchQuery = MutableStateFlow("")
    val toolsSearchQuery: StateFlow<String> = _toolsSearchQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _showClearCacheDialog = MutableStateFlow(false)
    val showClearCacheDialog: StateFlow<Boolean> = _showClearCacheDialog.asStateFlow()

    private val _selectedRecord = MutableStateFlow<HistoryRecordEntity?>(null)
    val selectedRecord: StateFlow<HistoryRecordEntity?> = _selectedRecord.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var pendingSafFile: File? = null

    init {
        refreshCacheStats()
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            repository.refreshCacheStats()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ToolCategory?) {
        _selectedCategory.value = category
    }

    fun updateToolsSearchQuery(query: String) {
        _toolsSearchQuery.value = query
    }

    fun updateHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun openClearCacheDialog() {
        refreshCacheStats()
        _showClearCacheDialog.value = true
    }

    fun dismissClearCacheDialog() {
        _showClearCacheDialog.value = false
    }

    fun confirmClearCache(alsoClearHistory: Boolean) {
        _showClearCacheDialog.value = false
        viewModelScope.launch {
            val freed = repository.clearCache(alsoClearHistory)
            _selectedRecord.value = null
            val freedText = if (freed > 0L) " (${FormatUtils.formatBytes(freed)} freed)" else ""
            _snackbarEvents.emit("Local temporary cache cleared$freedText")
        }
    }

    fun selectRecord(record: HistoryRecordEntity?) {
        _selectedRecord.value = record
    }

    fun deleteRecord(record: HistoryRecordEntity) {
        viewModelScope.launch {
            repository.deleteRecord(record)
            if (_selectedRecord.value?.id == record.id) {
                _selectedRecord.value = null
            }
            _snackbarEvents.emit("Deleted from local history and temp cache")
        }
    }

    fun fileExists(path: String): Boolean = cacheManager.fileExists(path)

    fun saveRecordToGallery(
        record: HistoryRecordEntity,
        onNeedSafCreateDocument: (suggestedName: String, mimeType: String) -> Unit
    ) {
        val file = File(record.filePath)
        if (!file.exists()) {
            viewModelScope.launch { _snackbarEvents.emit("Temporary file no longer exists") }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            viewModelScope.launch {
                val ok = cacheManager.saveToGalleryQPlus(file, record.title, record.mimeType)
                _snackbarEvents.emit(
                    if (ok) "Saved to Pictures/Rare Tools" else "Could not save file"
                )
            }
        } else {
            pendingSafFile = file
            onNeedSafCreateDocument(record.title, record.mimeType)
        }
    }

    fun completeSafSave(targetUri: Uri?) {
        val file = pendingSafFile
        pendingSafFile = null
        if (file == null || targetUri == null) return
        viewModelScope.launch {
            val ok = cacheManager.copyFileToUri(file, targetUri)
            _snackbarEvents.emit(if (ok) "Saved file locally" else "Could not save file")
        }
    }

    fun buildShareIntent(record: HistoryRecordEntity): Intent? {
        return cacheManager.getShareIntent(
            file = File(record.filePath),
            mimeType = record.mimeType,
            chooserTitle = "Share ${record.title}"
        )
    }

    fun postMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(message)
        }
    }

    class Factory(
        private val repository: HistoryRepository,
        private val cacheManager: LocalCacheManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, cacheManager) as T
        }
    }
}
