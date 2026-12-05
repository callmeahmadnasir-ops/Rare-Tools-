package com.raremind.tools.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class HistoryRepository(
    private val historyDao: HistoryDao,
    private val cacheManager: LocalCacheManager
) {
    val allHistory: Flow<List<HistoryRecordEntity>> = historyDao.observeAll()
    val cacheStats: StateFlow<CacheStats> = cacheManager.cacheStats

    suspend fun refreshCacheStats(): CacheStats = cacheManager.refreshStats()

    suspend fun addRecord(record: HistoryRecordEntity): Long {
        val id = historyDao.insert(record)
        cacheManager.refreshStats()
        return id
    }

    suspend fun deleteRecord(record: HistoryRecordEntity) {
        cacheManager.deleteTempFile(record.filePath)
        historyDao.deleteById(record.id)
    }

    suspend fun clearCache(alsoClearHistory: Boolean): Long {
        val freedBytes = cacheManager.clearAllCache()
        if (alsoClearHistory) {
            historyDao.clearAll()
        }
        return freedBytes
    }
}
