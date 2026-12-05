package com.raremind.tools.di

import android.content.Context
import com.raremind.tools.data.local.AppDatabase
import com.raremind.tools.data.local.HistoryRepository
import com.raremind.tools.data.local.LocalCacheManager
import com.raremind.tools.data.network.NetworkConnectivityObserver
import com.raremind.tools.domain.ImageCompressorEngine
import com.raremind.tools.domain.QrCodeEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val networkObserver: NetworkConnectivityObserver = NetworkConnectivityObserver(appContext)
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
