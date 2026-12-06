package com.raremind.tools.di

import android.content.Context
import com.raremind.tools.data.local.AppDatabase
import com.raremind.tools.data.local.HistoryRepository
import com.raremind.tools.data.local.LocalCacheManager
import com.raremind.tools.data.network.NetworkConnectivityObserver
import com.raremind.tools.domain.ImageCompressorEngine
import com.raremind.tools.domain.NativeFileCryptoEngine
import com.raremind.tools.domain.NativeImageEngine
import com.raremind.tools.domain.NativePdfEngine
import com.raremind.tools.domain.QrCodeEngine

class AppContainer private constructor(context: Context) {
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
    val nativeImageEngine: NativeImageEngine = NativeImageEngine(
        context = appContext,
        cacheManager = cacheManager
    )
    val nativePdfEngine: NativePdfEngine = NativePdfEngine(
        context = appContext,
        cacheManager = cacheManager
    )
    val nativeFileCryptoEngine: NativeFileCryptoEngine = NativeFileCryptoEngine(
        context = appContext,
        cacheManager = cacheManager
    )

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }
    }
}
