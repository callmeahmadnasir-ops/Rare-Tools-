package com.raremind.tools

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.raremind.tools.di.AppContainer
import com.raremind.tools.ui.RareToolsApp
import com.raremind.tools.ui.theme.RareToolsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        val appContainer = AppContainer.getInstance(applicationContext)
        setContent {
            RareToolsTheme(darkTheme = false) {
                RareToolsApp(appContainer = appContainer)
            }
        }
    }
}
