package com.example

import android.content.BroadcastReceiver
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.app.role.RoleManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LauncherTab
import com.example.ui.LauncherUiState
import com.example.ui.LauncherViewModel
import com.example.ui.components.AppContextDialog
import com.example.ui.components.LauncherTopBar
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpapersScreen
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.PolarisTvTheme
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private var packageReceiverRegistered = false

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshInstalledApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        registerPackageReceiver()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            PolarisTvApp(
                uiState = uiState,
                viewModel = viewModel
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeFromApp()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (packageReceiverRegistered) {
            runCatching { unregisterReceiver(packageChangeReceiver) }
            packageReceiverRegistered = false
        }
    }

    private fun registerPackageReceiver() {
        if (packageReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(packageChangeReceiver, filter)
        }
        packageReceiverRegistered = true
    }
}

@Composable
fun PolarisTvApp(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel
) {
    BackHandler {
        viewModel.handleBackPressed()
    }

    val context = LocalContext.current
    val homeRoleRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) viewModel.openDefaultLauncherSettings()
    }
    val requestDefaultLauncher: () -> Unit = {
        val roleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)
        } else null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager != null &&
            roleManager.isRoleAvailable(RoleManager.ROLE_HOME)
        ) {
            if (roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                viewModel.showStatus("Уже назначен лаунчером по умолчанию")
            } else {
                runCatching {
                    homeRoleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                }.onFailure { viewModel.openDefaultLauncherSettings() }
            }
        } else {
            viewModel.openDefaultLauncherSettings()
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(3000L)
            viewModel.clearStatus()
        }
    }

    val activeWallpaperId = if (uiState.activeTab == LauncherTab.WALLPAPERS) {
        uiState.wallpaperDraft.wallpaperId
    } else {
        uiState.settings.wallpaperId
    }
    val activeCustomPath = if (uiState.activeTab == LauncherTab.WALLPAPERS) {
        uiState.wallpaperDraft.previewCustomPath
    } else {
        uiState.settings.customWallpaperPath
    }
    val activeScaleMode = if (uiState.activeTab == LauncherTab.WALLPAPERS) {
        uiState.wallpaperDraft.scaleMode
    } else {
        uiState.settings.wallpaperScaleMode
    }
    val activeDim = if (uiState.activeTab == LauncherTab.WALLPAPERS) {
        uiState.wallpaperDraft.dimAmount
    } else {
        uiState.settings.wallpaperDimAmount
    }
    val activeBlur = if (uiState.activeTab == LauncherTab.WALLPAPERS) {
        uiState.wallpaperDraft.blurRadius
    } else {
        uiState.settings.wallpaperBlurRadius
    }

    PolarisTvTheme(
        appearanceTheme = uiState.settings.appearanceTheme,
        uiScale = uiState.settings.uiScalePreset.scaleFactor
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                WallpaperBackdrop(
                    wallpaperId = activeWallpaperId,
                    customWallpaperPath = activeCustomPath,
                    scaleMode = activeScaleMode,
                    dimAmount = activeDim,
                    blurRadius = activeBlur,
                    supportsHardwareBlur = uiState.deviceCapabilities.supportsHardwareBlur,
                    isLowRam = uiState.deviceCapabilities.isLowRamDevice
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    val compact = maxWidth < 680.dp

                    Column(modifier = Modifier.fillMaxSize()) {
                        LauncherTopBar(
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            activeTab = uiState.activeTab,
                            onSelectTab = viewModel::selectTab,
                            formattedTime = uiState.formattedTime,
                            formattedDate = uiState.formattedDate,
                            weather = uiState.weather,
                            showClock = uiState.settings.showClock,
                            showDate = uiState.settings.showDate,
                            showWeather = uiState.settings.showWeather,
                            animationLevel = uiState.settings.animationLevel,
                            compactMode = compact
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            when (uiState.activeTab) {
                                LauncherTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    loadIcon = viewModel::loadAppIcon,
                                    onLaunchApp = viewModel::launchApp,
                                    onAppFocused = viewModel::onAppFocused,
                                    onOpenContextMenu = viewModel::openContextMenu,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onToggleReorderMode = viewModel::toggleReorderMode,
                                    onMoveFavorite = viewModel::moveFavoriteApp,
                                    onMoveCustomOrder = viewModel::moveAppInCustomOrder,
                                    onNavigateTab = viewModel::selectTab
                                )

                                LauncherTab.APPS -> AppsScreen(
                                    uiState = uiState,
                                    loadIcon = viewModel::loadAppIcon,
                                    onSelectCategory = viewModel::setAppsCategory,
                                    onSearchQueryChange = viewModel::setAppsSearchQuery,
                                    onRefreshApps = viewModel::refreshInstalledApps,
                                    onToggleReorderMode = viewModel::toggleReorderMode,
                                    onLaunchApp = viewModel::launchApp,
                                    onAppFocused = viewModel::onAppFocused,
                                    onOpenContextMenu = viewModel::openContextMenu,
                                    onMoveApp = viewModel::moveAppInCustomOrder
                                )

                                LauncherTab.WALLPAPERS -> WallpapersScreen(
                                    uiState = uiState,
                                    onImportCustomUri = viewModel::importCustomWallpaperForPreview,
                                    onSelectBuiltIn = viewModel::previewBuiltInWallpaper,
                                    onUpdateAdjustments = { mode, dim, blur ->
                                        viewModel.updateWallpaperDraftAdjustments(mode, dim, blur)
                                    },
                                    onApply = viewModel::applyWallpaperDraft,
                                    onCancelPreview = viewModel::cancelWallpaperPreview,
                                    onResetDefault = viewModel::resetWallpaperToDefault,
                                    onPickerUnavailable = viewModel::showStatus
                                )

                                LauncherTab.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onNavigateTab = viewModel::selectTab,
                                    onUpdateAppearance = viewModel::updateAppearance,
                                    onUpdateHomeSections = viewModel::updateHomeSections,
                                    onUpdateClockAndWeather = viewModel::updateClockAndWeather,
                                    onRefreshWeather = viewModel::refreshWeather,
                                    onRefreshApps = viewModel::refreshInstalledApps,
                                    onOpenDefaultLauncherSettings = requestDefaultLauncher,
                                    onResetAllSettings = viewModel::resetAllSettings,
                                    onFreeMemory = viewModel::freeMemory
                                )
                            }
                        }
                    }
                }

                uiState.contextMenuApp?.let { selectedApp ->
                    val isFav = selectedApp.packageName in uiState.settings.favoritePackages
                    val isHidden = selectedApp.packageName in uiState.settings.hiddenPackages
                    AppContextDialog(
                        app = selectedApp,
                        isFavorite = isFav,
                        isHidden = isHidden,
                        animationLevel = uiState.settings.animationLevel,
                        onDismiss = viewModel::closeContextMenu,
                        onLaunch = { viewModel.launchApp(selectedApp) },
                        onToggleFavorite = { viewModel.toggleFavorite(selectedApp.packageName) },
                        onMoveLeft = {
                            if (isFav) viewModel.moveFavoriteApp(selectedApp.packageName, -1)
                            else viewModel.moveAppInCustomOrder(selectedApp.packageName, -1)
                        },
                        onMoveRight = {
                            if (isFav) viewModel.moveFavoriteApp(selectedApp.packageName, +1)
                            else viewModel.moveAppInCustomOrder(selectedApp.packageName, +1)
                        },
                        onOpenSystemInfo = { viewModel.openSystemAppInfo(selectedApp.packageName) },
                        onUninstall = { viewModel.uninstallApp(selectedApp.packageName) }
                    )
                }

                AnimatedVisibility(
                    visible = uiState.statusMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets(bottom = 24.dp))
                        .navigationBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xE6141B29))
                            .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("status_toast")
                    ) {
                        Text(
                            text = uiState.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}
