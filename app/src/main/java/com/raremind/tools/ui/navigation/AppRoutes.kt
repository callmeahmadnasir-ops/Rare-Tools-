package com.raremind.tools.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object ToolsRoute

@Serializable
object HistoryRoute

@Serializable
object ImageCompressorRoute

@Serializable
object QrGeneratorRoute

@Serializable
object SettingsRoute

@Serializable
data class GenericToolRoute(val toolId: String)

@Serializable
data class NativeStudioRoute(val toolId: String)


