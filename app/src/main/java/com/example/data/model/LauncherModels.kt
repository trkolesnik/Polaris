package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class LauncherTab(val label: String) {
    HOME("Главная"),
    APPS("Приложения"),
    WALLPAPERS("Обои"),
    SETTINGS("Настройки")
}

enum class WallpaperScaleMode(val label: String, val description: String) {
    FILL("Заполнить экран", "Изображение занимает весь экран без рамок"),
    FIT("Вписать", "Показывает изображение целиком без обрезки"),
    CROP("Обрезать по центру", "Сохраняет исходные пропорции с центрированием")
}

enum class UiScalePreset(val label: String, val scaleFactor: Float) {
    COMPACT("Компактный", 0.90f),
    STANDARD("Стандартный", 1.00f),
    LARGE("Крупный", 1.12f)
}

enum class AnimationLevel(val label: String, val description: String) {
    SMOOTH("Плавные", "Полные эффекты фокуса и мягкие переходы"),
    REDUCED("Уменьшенные", "Быстрый отклик без лишних переходов"),
    NONE("Выключены", "Максимальная скорость для слабых приставок (1–2 ГБ ОЗУ)")
}

enum class AppearanceTheme(val label: String) {
    OBSIDIAN("Глубокий обсидиан"),
    MIDNIGHT_BLUE("Полночный синий"),
    CINEMA_AMOLED("Кинотеатр OLED")
}

enum class ClockFormat(val label: String) {
    H24("24-часовой"),
    H12("12-часовой")
}

enum class AppCategory(val label: String) {
    ALL("Все"),
    MEDIA("Медиа"),
    GAMES("Игры"),
    TOOLS("Инструменты"),
    SYSTEM("Система")
}

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isSystemApp: Boolean,
    val isLeanback: Boolean,
    val accentColorArgb: Long
)

data class BuiltInWallpaper(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int
)

object BuiltInWallpapers {
    val items = listOf(
        BuiltInWallpaper(
            id = "northern_peaks",
            title = "Северные вершины",
            subtitle = "Сумеречные заснеженные хребты в 4K",
            drawableRes = R.drawable.img_wall_northern_peaks
        ),
        BuiltInWallpaper(
            id = "aurora_fjord",
            title = "Северное сияние",
            subtitle = "Спокойный фьорд и изумрудные всполохи",
            drawableRes = R.drawable.img_wall_aurora_fjord
        ),
        BuiltInWallpaper(
            id = "obsidian_waves",
            title = "Обсидиановые волны",
            subtitle = "Минималистичная геометрия тёмного стекла",
            drawableRes = R.drawable.img_wall_obsidian_waves
        ),
        BuiltInWallpaper(
            id = "alpine_dusk",
            title = "Альпийский закат",
            subtitle = "Мягкий горизонт над горной долиной",
            drawableRes = R.drawable.img_wall_alpine_dusk
        ),
        BuiltInWallpaper(
            id = "deep_space",
            title = "Глубокий космос",
            subtitle = "Тёмный градиент с фиолетово-синим свечением",
            drawableRes = R.drawable.img_wall_deep_space
        ),
        BuiltInWallpaper(
            id = "sunset_haze",
            title = "Закатная дымка",
            subtitle = "Тёплое оранжево-розовое свечение",
            drawableRes = R.drawable.img_wall_sunset_haze
        ),
        BuiltInWallpaper(
            id = "emerald_mist",
            title = "Изумрудный туман",
            subtitle = "Спокойные зелёные тона",
            drawableRes = R.drawable.img_wall_emerald_mist
        ),
        BuiltInWallpaper(
            id = "violet_nebula",
            title = "Фиолетовая туманность",
            subtitle = "Мягкое неоновое сияние",
            drawableRes = R.drawable.img_wall_violet_nebula
        ),
        BuiltInWallpaper(
            id = "ocean_depth",
            title = "Глубина океана",
            subtitle = "Тёмно-синие и бирюзовые оттенки",
            drawableRes = R.drawable.img_wall_ocean_depth
        ),
        BuiltInWallpaper(
            id = "crimson_night",
            title = "Багровая ночь",
            subtitle = "Тёмный красный с пурпурным отливом",
            drawableRes = R.drawable.img_wall_crimson_night
        ),
        BuiltInWallpaper(
            id = "graphite_glow",
            title = "Графитовое свечение",
            subtitle = "Нейтральный тёмный фон для любой палитры",
            drawableRes = R.drawable.img_wall_graphite_glow
        ),
        BuiltInWallpaper(
            id = "golden_dune",
            title = "Золотые дюны",
            subtitle = "Тёплый янтарный градиент",
            drawableRes = R.drawable.img_wall_golden_dune
        )
    )

    fun findById(id: String): BuiltInWallpaper =
        items.firstOrNull { it.id == id } ?: items.first()
}

data class WeatherInfo(
    val temperatureCelsius: Int? = null,
    val cityName: String = "",
    val conditionText: String = "",
    val weatherCode: Int = 0,
    val isLive: Boolean = false
)

data class LauncherSettingsState(
    val launcherTitle: String = "Polaris TV",
    val wallpaperId: String = "northern_peaks",
    val customWallpaperPath: String? = null,
    val wallpaperScaleMode: WallpaperScaleMode = WallpaperScaleMode.FILL,
    val wallpaperDimAmount: Float = 0.45f,
    val wallpaperBlurRadius: Float = 0f,
    val uiScalePreset: UiScalePreset = UiScalePreset.STANDARD,
    val animationLevel: AnimationLevel = AnimationLevel.SMOOTH,
    val appearanceTheme: AppearanceTheme = AppearanceTheme.OBSIDIAN,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showWeather: Boolean = true,
    val showFavoritesRow: Boolean = true,
    val showRecentRow: Boolean = true,
    val showMediaRow: Boolean = true,
    val showGamesRow: Boolean = true,
    val showToolsRow: Boolean = true,
    val clockFormat: ClockFormat = ClockFormat.H24,
    val weatherCity: String = "",
    val favoritePackages: List<String> = emptyList(),
    val recentPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val customAppOrder: List<String> = emptyList(),
    val hasInitializedDefaults: Boolean = false
)

data class DeviceCapabilities(
    val isLowRamDevice: Boolean,
    val totalRamMb: Int,
    val supportsHardwareBlur: Boolean
)
