package com.raremind.tools.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.raremind.tools.R
import com.raremind.tools.di.AppContainer
import com.raremind.tools.domain.tools.ToolKind
import com.raremind.tools.domain.tools.UtilityToolDef
import com.raremind.tools.ui.components.ClearCacheDialog
import com.raremind.tools.ui.components.HistoryDetailSheet
import com.raremind.tools.ui.navigation.GenericToolRoute
import com.raremind.tools.ui.navigation.HistoryRoute
import com.raremind.tools.ui.navigation.HomeRoute
import com.raremind.tools.ui.navigation.ImageCompressorRoute
import com.raremind.tools.ui.navigation.NativeStudioRoute
import com.raremind.tools.ui.navigation.QrGeneratorRoute
import com.raremind.tools.ui.navigation.SettingsRoute
import com.raremind.tools.ui.navigation.ToolsRoute
import com.raremind.tools.ui.screens.HistoryScreen
import com.raremind.tools.ui.screens.HomeScreen
import com.raremind.tools.ui.screens.ImageCompressorScreen
import com.raremind.tools.ui.screens.NativeStudioScreen
import com.raremind.tools.ui.screens.OfflineGateScreen
import com.raremind.tools.ui.screens.QrGeneratorScreen
import com.raremind.tools.ui.screens.SettingsScreen
import com.raremind.tools.ui.screens.ToolsScreen
import com.raremind.tools.ui.screens.UniversalToolScreen
import com.raremind.tools.ui.viewmodel.ImageCompressorViewModel
import com.raremind.tools.ui.viewmodel.MainViewModel
import com.raremind.tools.ui.viewmodel.QrGeneratorViewModel
import androidx.navigation.toRoute

private data class TopLevelTab(
    val labelRes: Int,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun NavBackStackEntry.isTopLevelRoute(): Boolean {
    return destination.hasRoute<HomeRoute>() ||
        destination.hasRoute<ToolsRoute>() ||
        destination.hasRoute<HistoryRoute>()
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.snappyEnterTransition(): EnterTransition {
    return if (initialState.isTopLevelRoute() && targetState.isTopLevelRoute()) {
        fadeIn(animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing))
    } else {
        slideInHorizontally(
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> fullWidth / 6 }
        ) + fadeIn(animationSpec = tween(durationMillis = 170))
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.snappyExitTransition(): ExitTransition {
    return if (initialState.isTopLevelRoute() && targetState.isTopLevelRoute()) {
        fadeOut(animationSpec = tween(durationMillis = 100))
    } else {
        fadeOut(animationSpec = tween(durationMillis = 140))
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.snappyPopEnterTransition(): EnterTransition {
    return fadeIn(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.snappyPopExitTransition(): ExitTransition {
    return if (initialState.isTopLevelRoute() && targetState.isTopLevelRoute()) {
        fadeOut(animationSpec = tween(durationMillis = 100))
    } else {
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> fullWidth / 6 }
        ) + fadeOut(animationSpec = tween(durationMillis = 150))
    }
}

@Composable
fun RareToolsApp(appContainer: AppContainer) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val networkObserver = appContainer.networkObserver

    DisposableEffect(lifecycleOwner, networkObserver) {
        networkObserver.startObserving()
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                networkObserver.refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            networkObserver.stopObserving()
        }
    }

    val isOnline by networkObserver.isOnline.collectAsStateWithLifecycle()

    if (!isOnline) {
        OfflineGateScreen(
            onRetryCheck = { networkObserver.refreshStatus() }
        )
        return
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory(
            repository = appContainer.historyRepository,
            cacheManager = appContainer.cacheManager
        )
    )

    LaunchedEffect(mainViewModel) {
        mainViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val topLevelTabs = remember {
        listOf(
            TopLevelTab(
                labelRes = R.string.nav_home,
                route = HomeRoute,
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_home_tab"
            ),
            TopLevelTab(
                labelRes = R.string.nav_tools,
                route = ToolsRoute,
                selectedIcon = Icons.Filled.Build,
                unselectedIcon = Icons.Outlined.Build,
                testTag = "nav_tools_tab"
            ),
            TopLevelTab(
                labelRes = R.string.nav_history,
                route = HistoryRoute,
                selectedIcon = Icons.Filled.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_history_tab"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelDestination = currentDestination == null ||
        currentDestination.hasRoute<HomeRoute>() ||
        currentDestination.hasRoute<ToolsRoute>() ||
        currentDestination.hasRoute<HistoryRoute>()

    val navigateToTab: (Any) -> Unit = remember(navController) {
        { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openTool: (UtilityToolDef) -> Unit = remember(navController) {
        { tool ->
            when (tool.kind) {
                ToolKind.IMAGE_COMPRESSOR_NATIVE -> navController.navigate(ImageCompressorRoute)
                ToolKind.QR_GENERATOR_NATIVE -> navController.navigate(QrGeneratorRoute)
                ToolKind.NATIVE_IMAGE_OP,
                ToolKind.NATIVE_PDF_OP,
                ToolKind.NATIVE_FILE_OP,
                ToolKind.NATIVE_MEDIA_OP -> navController.navigate(NativeStudioRoute(tool.id))
                else -> navController.navigate(GenericToolRoute(tool.id))
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && isTopLevelDestination) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = when (tab.route) {
                            is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true || currentDestination == null
                            is ToolsRoute -> currentDestination?.hasRoute<ToolsRoute>() == true
                            is HistoryRoute -> currentDestination?.hasRoute<HistoryRoute>() == true
                            else -> false
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            modifier = Modifier.testTag(tab.testTag),
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (useNavigationRail && isTopLevelDestination) {
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End
                    )
                } else {
                    WindowInsets.safeDrawing
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && isTopLevelDestination) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                topLevelTabs.forEach { tab ->
                                    val selected = when (tab.route) {
                                        is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true || currentDestination == null
                                        is ToolsRoute -> currentDestination?.hasRoute<ToolsRoute>() == true
                                        is HistoryRoute -> currentDestination?.hasRoute<HistoryRoute>() == true
                                        else -> false
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.testTag),
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    enterTransition = { snappyEnterTransition() },
                    exitTransition = { snappyExitTransition() },
                    popEnterTransition = { snappyPopEnterTransition() },
                    popExitTransition = { snappyPopExitTransition() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable<HomeRoute> {
                        val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
                        val historyItems by mainViewModel.historyItems.collectAsStateWithLifecycle()
                        val existingFilePaths by mainViewModel.existingFilePaths.collectAsStateWithLifecycle()

                        HomeScreen(
                            searchQuery = searchQuery,
                            onSearchQueryChange = mainViewModel::updateSearchQuery,
                            categories = mainViewModel.categories,
                            historyItems = historyItems,
                            existingFilePaths = existingFilePaths,
                            onSelectCategory = { cat ->
                                mainViewModel.selectCategory(cat)
                                mainViewModel.updateToolsSearchQuery("")
                                navigateToTab(ToolsRoute)
                            },
                            onOpenTool = openTool,
                            onOpenCompressor = { navController.navigate(ImageCompressorRoute) },
                            onOpenQrGenerator = { navController.navigate(QrGeneratorRoute) },
                            onOpenMenu = { navController.navigate(SettingsRoute) },
                            onViewAllHistory = { navigateToTab(HistoryRoute) },
                            onOpenAllSearchInTools = { q ->
                                mainViewModel.selectCategory(null)
                                mainViewModel.updateToolsSearchQuery(q)
                                navigateToTab(ToolsRoute)
                            },
                            onHistoryItemClick = mainViewModel::selectRecord,
                            onDeleteHistoryItem = mainViewModel::deleteRecord
                        )
                    }

                    composable<ToolsRoute> {
                        val selectedCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
                        val toolsSearchQuery by mainViewModel.toolsSearchQuery.collectAsStateWithLifecycle()

                        ToolsScreen(
                            categories = mainViewModel.categories,
                            selectedCategory = selectedCategory,
                            onSelectCategory = mainViewModel::selectCategory,
                            searchQuery = toolsSearchQuery,
                            onSearchQueryChange = mainViewModel::updateToolsSearchQuery,
                            onOpenTool = openTool,
                            onOpenMenu = { navController.navigate(SettingsRoute) }
                        )
                    }

                    composable<HistoryRoute> {
                        val historyItems by mainViewModel.historyItems.collectAsStateWithLifecycle()
                        val historyFilter by mainViewModel.historyFilter.collectAsStateWithLifecycle()
                        val cacheStats by mainViewModel.cacheStats.collectAsStateWithLifecycle()
                        val existingFilePaths by mainViewModel.existingFilePaths.collectAsStateWithLifecycle()

                        HistoryScreen(
                            historyItems = historyItems,
                            activeFilter = historyFilter,
                            onFilterChange = mainViewModel::updateHistoryFilter,
                            cacheStats = cacheStats,
                            existingFilePaths = existingFilePaths,
                            onItemClick = mainViewModel::selectRecord,
                            onDeleteItem = mainViewModel::deleteRecord,
                            onClearCacheClick = mainViewModel::openClearCacheDialog,
                            onOpenCompressor = { navController.navigate(ImageCompressorRoute) },
                            onOpenQrGenerator = { navController.navigate(QrGeneratorRoute) }
                        )
                    }

                    composable<ImageCompressorRoute> {
                        val compressorViewModel: ImageCompressorViewModel = viewModel(
                            factory = ImageCompressorViewModel.Factory(
                                engine = appContainer.imageCompressorEngine,
                                repository = appContainer.historyRepository,
                                cacheManager = appContainer.cacheManager
                            )
                        )
                        ImageCompressorScreen(
                            viewModel = compressorViewModel,
                            onNavigateBack = {
                                mainViewModel.refreshCacheStats()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<QrGeneratorRoute> {
                        val qrViewModel: QrGeneratorViewModel = viewModel(
                            factory = QrGeneratorViewModel.Factory(
                                engine = appContainer.qrCodeEngine,
                                repository = appContainer.historyRepository,
                                cacheManager = appContainer.cacheManager
                            )
                        )
                        QrGeneratorScreen(
                            viewModel = qrViewModel,
                            onNavigateBack = {
                                mainViewModel.refreshCacheStats()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        val cacheStats by mainViewModel.cacheStats.collectAsStateWithLifecycle()
                        SettingsScreen(
                            cacheStats = cacheStats,
                            onClearCacheClick = mainViewModel::openClearCacheDialog,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable<GenericToolRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<GenericToolRoute>()
                        UniversalToolScreen(
                            toolId = route.toolId,
                            onNavigateBack = { navController.popBackStack() },
                            onShowMessage = mainViewModel::postMessage
                        )
                    }

                    composable<NativeStudioRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<NativeStudioRoute>()
                        NativeStudioScreen(
                            toolId = route.toolId,
                            appContainer = appContainer,
                            onNavigateBack = {
                                mainViewModel.refreshCacheStats()
                                navController.popBackStack()
                            },
                            onShowMessage = mainViewModel::postMessage
                        )
                    }
                }
            }
        }
    }

    ClearCacheDialogHost(mainViewModel = mainViewModel)
    HistoryDetailSheetHost(mainViewModel = mainViewModel)
}

@Composable
private fun ClearCacheDialogHost(mainViewModel: MainViewModel) {
    val showClearCacheDialog by mainViewModel.showClearCacheDialog.collectAsStateWithLifecycle()
    if (!showClearCacheDialog) return

    val cacheStats by mainViewModel.cacheStats.collectAsStateWithLifecycle()
    val historyItems by mainViewModel.historyItems.collectAsStateWithLifecycle()
    ClearCacheDialog(
        cacheStats = cacheStats,
        hasHistoryItems = historyItems.isNotEmpty(),
        onDismiss = mainViewModel::dismissClearCacheDialog,
        onConfirm = mainViewModel::confirmClearCache
    )
}

@Composable
private fun HistoryDetailSheetHost(mainViewModel: MainViewModel) {
    val selectedRecord by mainViewModel.selectedRecord.collectAsStateWithLifecycle()
    val detailRecord = selectedRecord ?: return

    val context = LocalContext.current
    val existingFilePaths by mainViewModel.existingFilePaths.collectAsStateWithLifecycle()
    val historySafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/*"),
        onResult = { uri -> mainViewModel.completeSafSave(uri) }
    )

    HistoryDetailSheet(
        record = detailRecord,
        fileExists = detailRecord.filePath in existingFilePaths,
        onDismiss = { mainViewModel.selectRecord(null) },
        onSaveToGallery = {
            mainViewModel.saveRecordToGallery(detailRecord) { suggestedName, _ ->
                historySafLauncher.launch(suggestedName)
            }
        },
        onShare = {
            mainViewModel.buildShareIntent(detailRecord)?.let { intent ->
                context.startActivity(intent)
            }
        },
        onDelete = { mainViewModel.deleteRecord(detailRecord) }
    )
}
