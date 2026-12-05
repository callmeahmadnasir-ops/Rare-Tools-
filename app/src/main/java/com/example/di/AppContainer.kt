package com.example.di

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.HistoryRepository
import com.example.data.local.LocalCacheManager
import com.example.domain.ImageCompressorEngine
import com.example.domain.QrCodeEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val cacheManager: LocalCacheManager = LocalCacheManager(appContext)
    private val database: AppDatabase = AppDatabase.getInstance(appContext)
    val historyRepository: HistoryRepository = HistoryRepository(
        historyDao = database.historyDao(),
        cacheManager = cacheManager
    )
    val imageCompressorEngine: ImageCompressorEngine = ImageCompressorEngine(
        context = appContext,
        cacheManager = cacheManager
    )
    val qrCodeEngine: QrCodeEngine = QrCodeEngine(cacheManager = cacheManager)
}
