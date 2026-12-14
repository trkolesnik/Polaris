package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AnimationLevel
import com.example.data.model.AppearanceTheme
import com.example.data.model.ClockFormat
import com.example.data.model.LauncherSettingsState
import com.example.data.model.UiScalePreset
import com.example.data.model.WallpaperScaleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "polaris_launcher_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAUNCHER_TITLE = stringPreferencesKey("launcher_title")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_SCALE_MODE = stringPreferencesKey("wallpaper_scale_mode")
        val WALLPAPER_DIM_AMOUNT = floatPreferencesKey("wallpaper_dim_amount")
        val WALLPAPER_BLUR_RADIUS = floatPreferencesKey("wallpaper_blur_radius")
        val UI_SCALE_PRESET = stringPreferencesKey("ui_scale_preset")
        val ANIMATION_LEVEL = stringPreferencesKey("animation_level")
        val APPEARANCE_THEME = stringPreferencesKey("appearance_theme")
        val SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather")
        val SHOW_FAVORITES_ROW = booleanPreferencesKey("show_favorites_row")
        val SHOW_RECENT_ROW = booleanPreferencesKey("show_recent_row")
        val SHOW_MEDIA_ROW = booleanPreferencesKey("show_media_row")
        val SHOW_GAMES_ROW = booleanPreferencesKey("show_games_row")
        val SHOW_TOOLS_ROW = booleanPreferencesKey("show_tools_row")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val WEATHER_CITY = stringPreferencesKey("weather_city_manual")
        val FAVORITE_PACKAGES = stringPreferencesKey("favorite_packages")
        val RECENT_PACKAGES = stringPreferencesKey("recent_packages")
        val HIDDEN_PACKAGES = stringPreferencesKey("hidden_packages")
        val CUSTOM_APP_ORDER = stringPreferencesKey("custom_app_order")
        val INITIALIZED_DEFAULTS = booleanPreferencesKey("initialized_defaults")
    }

    val settingsFlow: Flow<LauncherSettingsState> = context.launcherDataStore.data.map { prefs ->
        LauncherSettingsState(
            launcherTitle = prefs[Keys.LAUNCHER_TITLE]?.takeIf { it.isNotBlank() } ?: "Polaris TV",
            wallpaperId = prefs[Keys.WALLPAPER_ID] ?: "northern_peaks",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH],
            wallpaperScaleMode = prefs[Keys.WALLPAPER_SCALE_MODE].toEnum(WallpaperScaleMode.FILL),
            wallpaperDimAmount = (prefs[Keys.WALLPAPER_DIM_AMOUNT] ?: 0.45f).coerceIn(0f, 0.85f),
            wallpaperBlurRadius = (prefs[Keys.WALLPAPER_BLUR_RADIUS] ?: 0f).coerceIn(0f, 24f),
            uiScalePreset = prefs[Keys.UI_SCALE_PRESET].toEnum(UiScalePreset.STANDARD),
            animationLevel = prefs[Keys.ANIMATION_LEVEL].toEnum(AnimationLevel.SMOOTH),
            appearanceTheme = prefs[Keys.APPEARANCE_THEME].toEnum(AppearanceTheme.OBSIDIAN),
            showClock = prefs[Keys.SHOW_CLOCK] ?: true,
            showDate = prefs[Keys.SHOW_DATE] ?: true,
            showWeather = prefs[Keys.SHOW_WEATHER] ?: true,
            showFavoritesRow = prefs[Keys.SHOW_FAVORITES_ROW] ?: true,
            showRecentRow = prefs[Keys.SHOW_RECENT_ROW] ?: true,
            showMediaRow = prefs[Keys.SHOW_MEDIA_ROW] ?: true,
            showGamesRow = prefs[Keys.SHOW_GAMES_ROW] ?: true,
            showToolsRow = prefs[Keys.SHOW_TOOLS_ROW] ?: true,
            clockFormat = prefs[Keys.CLOCK_FORMAT].toEnum(ClockFormat.H24),
            weatherCity = prefs[Keys.WEATHER_CITY] ?: "",
            favoritePackages = decodeList(prefs[Keys.FAVORITE_PACKAGES]),
            recentPackages = decodeList(prefs[Keys.RECENT_PACKAGES]),
            hiddenPackages = decodeList(prefs[Keys.HIDDEN_PACKAGES]).toSet(),
            customAppOrder = decodeList(prefs[Keys.CUSTOM_APP_ORDER]),
            hasInitializedDefaults = prefs[Keys.INITIALIZED_DEFAULTS] ?: false
        )
    }

    suspend fun updateLauncherTitle(title: String) {
        context.launcherDataStore.edit { it[Keys.LAUNCHER_TITLE] = title.trim().ifEmpty { "Polaris TV" } }
    }

    suspend fun setBuiltInWallpaper(
        wallpaperId: String,
        scaleMode: WallpaperScaleMode,
        dimAmount: Float,
        blurRadius: Float
    ) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER_ID] = wallpaperId
            it.remove(Keys.CUSTOM_WALLPAPER_PATH)
            it[Keys.WALLPAPER_SCALE_MODE] = scaleMode.name
            it[Keys.WALLPAPER_DIM_AMOUNT] = dimAmount.coerceIn(0f, 0.85f)
            it[Keys.WALLPAPER_BLUR_RADIUS] = blurRadius.coerceIn(0f, 24f)
        }
    }

    suspend fun setCustomWallpaper(
        filePath: String,
        scaleMode: WallpaperScaleMode,
        dimAmount: Float,
        blurRadius: Float
    ) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER_ID] = "custom"
            it[Keys.CUSTOM_WALLPAPER_PATH] = filePath
            it[Keys.WALLPAPER_SCALE_MODE] = scaleMode.name
            it[Keys.WALLPAPER_DIM_AMOUNT] = dimAmount.coerceIn(0f, 0.85f)
            it[Keys.WALLPAPER_BLUR_RADIUS] = blurRadius.coerceIn(0f, 24f)
        }
    }

    suspend fun updateWallpaperAdjustments(
        scaleMode: WallpaperScaleMode,
        dimAmount: Float,
        blurRadius: Float
    ) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER_SCALE_MODE] = scaleMode.name
            it[Keys.WALLPAPER_DIM_AMOUNT] = dimAmount.coerceIn(0f, 0.85f)
            it[Keys.WALLPAPER_BLUR_RADIUS] = blurRadius.coerceIn(0f, 24f)
        }
    }

    suspend fun updateAppearance(theme: AppearanceTheme, uiScale: UiScalePreset, animation: AnimationLevel) {
        context.launcherDataStore.edit {
            it[Keys.APPEARANCE_THEME] = theme.name
            it[Keys.UI_SCALE_PRESET] = uiScale.name
            it[Keys.ANIMATION_LEVEL] = animation.name
        }
    }

    suspend fun updateHomeSections(
        showFavorites: Boolean,
        showRecent: Boolean,
        showMedia: Boolean,
        showGames: Boolean,
        showTools: Boolean
    ) {
        context.launcherDataStore.edit {
            it[Keys.SHOW_FAVORITES_ROW] = showFavorites
            it[Keys.SHOW_RECENT_ROW] = showRecent
            it[Keys.SHOW_MEDIA_ROW] = showMedia
            it[Keys.SHOW_GAMES_ROW] = showGames
            it[Keys.SHOW_TOOLS_ROW] = showTools
        }
    }

    suspend fun updateClockAndWeather(
        showClock: Boolean,
        showDate: Boolean,
        showWeather: Boolean,
        clockFormat: ClockFormat,
        weatherCity: String
    ) {
        context.launcherDataStore.edit {
            it[Keys.SHOW_CLOCK] = showClock
            it[Keys.SHOW_DATE] = showDate
            it[Keys.SHOW_WEATHER] = showWeather
            it[Keys.CLOCK_FORMAT] = clockFormat.name
            it[Keys.WEATHER_CITY] = weatherCity.trim()
        }
    }

    suspend fun setFavorites(packages: List<String>) {
        context.launcherDataStore.edit {
            it[Keys.FAVORITE_PACKAGES] = encodeList(packages.distinct())
            it[Keys.INITIALIZED_DEFAULTS] = true
        }
    }

    suspend fun setRecent(packages: List<String>) {
        context.launcherDataStore.edit {
            it[Keys.RECENT_PACKAGES] = encodeList(packages.distinct().take(12))
        }
    }

    suspend fun setHiddenPackages(packages: Set<String>) {
        context.launcherDataStore.edit {
            it[Keys.HIDDEN_PACKAGES] = encodeList(packages.toList())
        }
    }

    suspend fun setCustomAppOrder(packages: List<String>) {
        context.launcherDataStore.edit {
            it[Keys.CUSTOM_APP_ORDER] = encodeList(packages.distinct())
        }
    }

    suspend fun markDefaultsInitialized() {
        context.launcherDataStore.edit {
            it[Keys.INITIALIZED_DEFAULTS] = true
        }
    }

    suspend fun resetAllSettings(isLowRam: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs.clear()
            if (isLowRam) {
                prefs[Keys.ANIMATION_LEVEL] = AnimationLevel.REDUCED.name
            }
        }
    }

    private fun encodeList(items: List<String>): String =
        items.filter { it.isNotBlank() }.joinToString(SEPARATOR)

    private fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotBlank() }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T {
        if (this == null) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }

    companion object {
        private const val SEPARATOR = "|#|"
    }
}
