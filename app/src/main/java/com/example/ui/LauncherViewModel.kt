package com.example.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AnimationLevel
import com.example.data.model.AppCategory
import com.example.data.model.AppearanceTheme
import com.example.data.model.BuiltInWallpapers
import com.example.data.model.ClockFormat
import com.example.data.model.DeviceCapabilities
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherSettingsState
import com.example.data.model.LauncherTab
import com.example.data.model.UiScalePreset
import com.example.data.model.WallpaperScaleMode
import com.example.data.model.WeatherInfo
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.LauncherPreferencesRepository
import com.example.data.repository.WallpaperImportResult
import com.example.data.repository.WallpaperStorageManager
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WallpaperDraft(
    val wallpaperId: String = "northern_peaks",
    val previewCustomPath: String? = null,
    val scaleMode: WallpaperScaleMode = WallpaperScaleMode.FILL,
    val dimAmount: Float = 0.45f,
    val blurRadius: Float = 0f,
    val isPreviewActive: Boolean = false
)

data class LauncherUiState(
    val activeTab: LauncherTab = LauncherTab.HOME,
    val settings: LauncherSettingsState = LauncherSettingsState(),
    val allApps: List<InstalledApp> = emptyList(),
    val isLoadingApps: Boolean = true,
    val weather: WeatherInfo = WeatherInfo(),
    val formattedTime: String = "",
    val formattedDate: String = "",
    val focusedAppPackage: String? = null,
    val lastLaunchedPackage: String? = null,
    val focusRestoreTick: Int = 0,
    val isReorderMode: Boolean = false,
    val selectedCategory: AppCategory = AppCategory.ALL,
    val appsSearchQuery: String = "",
    val contextMenuApp: InstalledApp? = null,
    val wallpaperDraft: WallpaperDraft = WallpaperDraft(),
    val statusMessage: String? = null,
    val deviceCapabilities: DeviceCapabilities = DeviceCapabilities(false, 2048, false)
) {
    val visibleApps: List<InstalledApp>
        get() {
            val visible = allApps
            if (settings.customAppOrder.isEmpty()) return visible
            val orderIndex = settings.customAppOrder.withIndex().associate { it.value to it.index }
            return visible.sortedWith(
                compareBy<InstalledApp> { orderIndex[it.packageName] ?: Int.MAX_VALUE }
                    .thenBy { it.label.lowercase() }
            )
        }

    val favoriteApps: List<InstalledApp>
        get() {
            val appByPkg = visibleApps.associateBy { it.packageName }
            return settings.favoritePackages.mapNotNull { appByPkg[it] }
        }

    val recentApps: List<InstalledApp>
        get() {
            val appByPkg = visibleApps.associateBy { it.packageName }
            return settings.recentPackages.mapNotNull { appByPkg[it] }
        }

    val mediaApps: List<InstalledApp>
        get() = visibleApps.filter { it.category == AppCategory.MEDIA }

    val gameApps: List<InstalledApp>
        get() = visibleApps.filter { it.category == AppCategory.GAMES }

    val toolApps: List<InstalledApp>
        get() = visibleApps.filter { it.category == AppCategory.TOOLS || it.category == AppCategory.SYSTEM }

    val focusedApp: InstalledApp?
        get() = visibleApps.firstOrNull { it.packageName == focusedAppPackage }
            ?: favoriteApps.firstOrNull()
            ?: visibleApps.firstOrNull()
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    private val appsRepo = InstalledAppsRepository(application)
    private val wallpaperStorage = WallpaperStorageManager(application)
    private val weatherRepo = WeatherRepository()

    private val _uiState = MutableStateFlow(
        LauncherUiState(deviceCapabilities = appsRepo.getDeviceCapabilities())
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        refreshInstalledApps()
        startClockTicker()
        startWeatherTicker()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            var lastCityFetched: String? = null
            prefsRepo.settingsFlow.collect { settings ->
                val adjustedSettings = if (!settings.hasInitializedDefaults && _uiState.value.deviceCapabilities.isLowRamDevice) {
                    settings.copy(animationLevel = AnimationLevel.REDUCED)
                } else {
                    settings
                }

                _uiState.update { current ->
                    val draft = if (!current.wallpaperDraft.isPreviewActive) {
                        WallpaperDraft(
                            wallpaperId = adjustedSettings.wallpaperId,
                            previewCustomPath = adjustedSettings.customWallpaperPath,
                            scaleMode = adjustedSettings.wallpaperScaleMode,
                            dimAmount = adjustedSettings.wallpaperDimAmount,
                            blurRadius = adjustedSettings.wallpaperBlurRadius,
                            isPreviewActive = false
                        )
                    } else {
                        current.wallpaperDraft
                    }
                    current.copy(settings = adjustedSettings, wallpaperDraft = draft)
                }

                updateFormattedDateTime(adjustedSettings.clockFormat)

                if (adjustedSettings.showWeather && lastCityFetched != adjustedSettings.weatherCity) {
                    lastCityFetched = adjustedSettings.weatherCity
                    refreshWeather(adjustedSettings.weatherCity)
                }
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            appsRepo.clearIconCache()
            val apps = appsRepo.loadInstalledApps()
            val settings = prefsRepo.settingsFlow.first()
            if (!settings.hasInitializedDefaults && apps.isNotEmpty()) {
                val defaultFavorites = apps.take(5).map { it.packageName }
                prefsRepo.setFavorites(defaultFavorites)
            }
            _uiState.update {
                it.copy(
                    allApps = apps,
                    isLoadingApps = false,
                    focusedAppPackage = it.focusedAppPackage ?: apps.firstOrNull()?.packageName
                )
            }
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = appsRepo.getAppIcon(packageName)

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                updateFormattedDateTime(_uiState.value.settings.clockFormat)
                delay(15_000L)
            }
        }
    }

    private fun startWeatherTicker() {
        viewModelScope.launch {
            while (isActive) {
                // Пока сеть не поднялась после включения приставки, пробуем чаще
                delay(if (_uiState.value.weather.isLive) 30 * 60_000L else 60_000L)
                if (_uiState.value.settings.showWeather) refreshWeather()
            }
        }
    }

    private fun updateFormattedDateTime(format: ClockFormat) {
        val now = Date()
        val ruLocale = Locale("ru", "RU")
        val timePattern = if (format == ClockFormat.H24) "HH:mm" else "hh:mm a"
        val timeStr = SimpleDateFormat(timePattern, ruLocale).format(now)
        val rawDate = SimpleDateFormat("EEEE, d MMMM", ruLocale).format(now)
        val dateStr = rawDate.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ruLocale) else it.toString() }
        _uiState.update { it.copy(formattedTime = timeStr, formattedDate = dateStr) }
    }

    fun refreshWeather(city: String = _uiState.value.settings.weatherCity) {
        viewModelScope.launch {
            val info = weatherRepo.fetchWeather(city)
            _uiState.update { it.copy(weather = info) }
        }
    }

    fun selectTab(tab: LauncherTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isReorderMode = false,
                contextMenuApp = null
            )
        }
    }

    fun handleBackPressed(): Boolean {
        val state = _uiState.value
        return when {
            state.contextMenuApp != null -> {
                _uiState.update { it.copy(contextMenuApp = null) }
                true
            }
            state.isReorderMode -> {
                _uiState.update { it.copy(isReorderMode = false) }
                true
            }
            state.wallpaperDraft.isPreviewActive -> {
                cancelWallpaperPreview()
                true
            }
            state.activeTab != LauncherTab.HOME -> {
                _uiState.update { it.copy(activeTab = LauncherTab.HOME) }
                true
            }
            else -> false
        }
    }

    fun onResumeFromApp() {
        _uiState.update { it.copy(focusRestoreTick = it.focusRestoreTick + 1) }
    }

    fun onAppFocused(packageName: String) {
        _uiState.update { it.copy(focusedAppPackage = packageName) }
    }

    fun launchApp(app: InstalledApp) {
        val launched = appsRepo.launchApp(app)
        if (launched) {
            _uiState.update {
                it.copy(
                    lastLaunchedPackage = app.packageName,
                    focusedAppPackage = app.packageName
                )
            }
            viewModelScope.launch {
                val updatedRecent = listOf(app.packageName) +
                    _uiState.value.settings.recentPackages.filter { it != app.packageName }
                prefsRepo.setRecent(updatedRecent)
            }
        } else {
            showStatus("Не удалось запустить ${app.label}")
        }
    }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.settings.favoritePackages
            val updated = if (packageName in current) {
                current - packageName
            } else {
                current + packageName
            }
            prefsRepo.setFavorites(updated)
            val appName = _uiState.value.allApps.firstOrNull { it.packageName == packageName }?.label ?: ""
            showStatus(
                if (packageName in updated) "Добавлено в избранное: $appName"
                else "Убрано из избранного: $appName"
            )
        }
    }

    fun toggleReorderMode() {
        _uiState.update { it.copy(isReorderMode = !it.isReorderMode) }
    }

    fun moveFavoriteApp(packageName: String, delta: Int) {
        viewModelScope.launch {
            val list = _uiState.value.settings.favoritePackages.toMutableList()
            val idx = list.indexOf(packageName)
            if (idx == -1) return@launch
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (targetIdx == idx) return@launch
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            prefsRepo.setFavorites(list)
        }
    }

    fun moveAppInCustomOrder(packageName: String, delta: Int) {
        viewModelScope.launch {
            val list = _uiState.value.visibleApps.map { it.packageName }.toMutableList()
            val idx = list.indexOf(packageName)
            if (idx == -1) return@launch
            val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
            if (targetIdx == idx) return@launch
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            prefsRepo.setCustomAppOrder(list)
        }
    }

    fun openContextMenu(app: InstalledApp) {
        _uiState.update { it.copy(contextMenuApp = app) }
    }

    fun closeContextMenu() {
        _uiState.update { it.copy(contextMenuApp = null) }
    }

    fun uninstallApp(packageName: String) {
        if (!appsRepo.uninstallApp(packageName)) showStatus("Не удалось открыть удаление")
        closeContextMenu()
    }

    fun freeMemory() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.Default) { appsRepo.freeMemory() }
            showStatus(if (freed > 0) "Освобождено примерно $freed МБ" else "Фоновые процессы уже закрыты")
        }
    }

    fun openSystemAppInfo(packageName: String) {
        if (!appsRepo.openSystemAppInfo(packageName)) {
            showStatus("Не удалось открыть системные сведения")
        }
        closeContextMenu()
    }

    fun setAppsCategory(category: AppCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setAppsSearchQuery(query: String) {
        _uiState.update { it.copy(appsSearchQuery = query) }
    }

    // --- Wallpaper preview & persistence ---

    fun importCustomWallpaperForPreview(uri: Uri) {
        viewModelScope.launch {
            when (val result = wallpaperStorage.stageWallpaperFromUri(uri)) {
                is WallpaperImportResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            wallpaperDraft = state.wallpaperDraft.copy(
                                wallpaperId = "custom",
                                previewCustomPath = result.filePath,
                                isPreviewActive = true
                            )
                        )
                    }
                    showStatus("Предпросмотр загружен. Нажмите «Применить обои»")
                }
                is WallpaperImportResult.Error -> {
                    showStatus(result.message)
                }
            }
        }
    }

    fun previewBuiltInWallpaper(wallpaperId: String) {
        _uiState.update { state ->
            state.copy(
                wallpaperDraft = state.wallpaperDraft.copy(
                    wallpaperId = wallpaperId,
                    previewCustomPath = null,
                    isPreviewActive = true
                )
            )
        }
    }

    fun updateWallpaperDraftAdjustments(
        scaleMode: WallpaperScaleMode = _uiState.value.wallpaperDraft.scaleMode,
        dimAmount: Float = _uiState.value.wallpaperDraft.dimAmount,
        blurRadius: Float = _uiState.value.wallpaperDraft.blurRadius
    ) {
        _uiState.update { state ->
            state.copy(
                wallpaperDraft = state.wallpaperDraft.copy(
                    scaleMode = scaleMode,
                    dimAmount = dimAmount.coerceIn(0f, 0.85f),
                    blurRadius = blurRadius.coerceIn(0f, 24f),
                    isPreviewActive = true
                )
            )
        }
    }

    fun applyWallpaperDraft() {
        viewModelScope.launch {
            val draft = _uiState.value.wallpaperDraft
            if (draft.wallpaperId == "custom" && draft.previewCustomPath != null) {
                val activePath = if (draft.previewCustomPath.contains("preview_wallpaper")) {
                    wallpaperStorage.commitStagedWallpaper() ?: draft.previewCustomPath
                } else {
                    draft.previewCustomPath
                }
                prefsRepo.setCustomWallpaper(
                    filePath = activePath,
                    scaleMode = draft.scaleMode,
                    dimAmount = draft.dimAmount,
                    blurRadius = draft.blurRadius
                )
            } else {
                prefsRepo.setBuiltInWallpaper(
                    wallpaperId = BuiltInWallpapers.findById(draft.wallpaperId).id,
                    scaleMode = draft.scaleMode,
                    dimAmount = draft.dimAmount,
                    blurRadius = draft.blurRadius
                )
            }
            _uiState.update {
                it.copy(wallpaperDraft = it.wallpaperDraft.copy(isPreviewActive = false))
            }
            showStatus("Обои применены и сохранены")
        }
    }

    fun cancelWallpaperPreview() {
        val settings = _uiState.value.settings
        _uiState.update {
            it.copy(
                wallpaperDraft = WallpaperDraft(
                    wallpaperId = settings.wallpaperId,
                    previewCustomPath = settings.customWallpaperPath,
                    scaleMode = settings.wallpaperScaleMode,
                    dimAmount = settings.wallpaperDimAmount,
                    blurRadius = settings.wallpaperBlurRadius,
                    isPreviewActive = false
                )
            )
        }
    }

    fun resetWallpaperToDefault() {
        viewModelScope.launch {
            wallpaperStorage.clearCustomWallpapers()
            prefsRepo.setBuiltInWallpaper(
                wallpaperId = "northern_peaks",
                scaleMode = WallpaperScaleMode.FILL,
                dimAmount = 0.45f,
                blurRadius = 0f
            )
            _uiState.update {
                it.copy(
                    wallpaperDraft = WallpaperDraft(
                        wallpaperId = "northern_peaks",
                        previewCustomPath = null,
                        scaleMode = WallpaperScaleMode.FILL,
                        dimAmount = 0.45f,
                        blurRadius = 0f,
                        isPreviewActive = false
                    )
                )
            }
            showStatus("Обои сброшены к стандартным")
        }
    }

    // --- Settings updates ---

    fun updateAppearance(
        theme: AppearanceTheme = _uiState.value.settings.appearanceTheme,
        uiScale: UiScalePreset = _uiState.value.settings.uiScalePreset,
        animation: AnimationLevel = _uiState.value.settings.animationLevel
    ) {
        viewModelScope.launch {
            prefsRepo.updateAppearance(theme, uiScale, animation)
        }
    }

    fun updateHomeSections(
        showFavorites: Boolean = _uiState.value.settings.showFavoritesRow,
        showRecent: Boolean = _uiState.value.settings.showRecentRow,
        showMedia: Boolean = _uiState.value.settings.showMediaRow,
        showGames: Boolean = _uiState.value.settings.showGamesRow,
        showTools: Boolean = _uiState.value.settings.showToolsRow
    ) {
        viewModelScope.launch {
            prefsRepo.updateHomeSections(showFavorites, showRecent, showMedia, showGames, showTools)
        }
    }

    fun updateClockAndWeather(
        showClock: Boolean = _uiState.value.settings.showClock,
        showDate: Boolean = _uiState.value.settings.showDate,
        showWeather: Boolean = _uiState.value.settings.showWeather,
        clockFormat: ClockFormat = _uiState.value.settings.clockFormat,
        weatherCity: String = _uiState.value.settings.weatherCity
    ) {
        viewModelScope.launch {
            prefsRepo.updateClockAndWeather(showClock, showDate, showWeather, clockFormat, weatherCity)
        }
    }

    fun openSystemSettings() {
        if (!appsRepo.openSystemSettings()) {
            showStatus("Не удалось открыть настройки телевизора")
        }
    }

    fun openDefaultLauncherSettings() {
        if (!appsRepo.openDefaultHomeSettings()) {
            showStatus("Откройте Настройки системы → Приложения → Приложение по умолчанию")
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            wallpaperStorage.clearCustomWallpapers()
            appsRepo.clearIconCache()
            prefsRepo.resetAllSettings(_uiState.value.deviceCapabilities.isLowRamDevice)
            showStatus("Настройки лаунчера сброшены")
        }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
