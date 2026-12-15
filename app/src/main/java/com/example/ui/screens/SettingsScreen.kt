package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AnimationLevel
import com.example.data.model.AppearanceTheme
import com.example.data.model.BuiltInWallpapers
import com.example.data.model.ClockFormat
import com.example.data.model.LauncherTab
import com.example.data.model.UiScalePreset
import com.example.ui.LauncherUiState
import com.example.ui.components.TvPillButton
import com.example.ui.theme.AccentSky
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FocusRingWhite
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class SettingsSection(val title: String, val subtitle: String, val icon: ImageVector) {
    WALLPAPER("Обои", "Фон рабочего стола и прозрачность", Icons.Default.Wallpaper),
    APPEARANCE("Внешний вид", "Цветовая палитра", Icons.Default.Palette),
    UI_SIZE("Размер интерфейса", "Масштаб карточек и шрифтов", Icons.Default.AspectRatio),
    ANIMATIONS("Анимации", "Плавность и режим для слабых приставок", Icons.Default.Speed),
    APPS("Приложения", "Лаунчер по умолчанию", Icons.Default.Apps),
    HOME_SCREEN("Главный экран", "Управление видимостью разделов", Icons.Default.Home),
    DATE_TIME("Дата и время", "Формат часов и погода", Icons.Default.Schedule),
    ABOUT("Информация о лаунчере", "Версия, память устройства и диагностика", Icons.Default.Info),
    RESET("Сброс настроек", "Возврат к заводскому состоянию", Icons.Default.RestartAlt)
}

@Composable
fun SettingsScreen(
    uiState: LauncherUiState,
    onNavigateTab: (LauncherTab) -> Unit,
    onUpdateAppearance: (AppearanceTheme, UiScalePreset, AnimationLevel) -> Unit,
    onUpdateHomeSections: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateClockAndWeather: (Boolean, Boolean, Boolean, ClockFormat, String) -> Unit,
    onRefreshWeather: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onResetAllSettings: () -> Unit,
    onFreeMemory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf(SettingsSection.WALLPAPER) }
    var confirmReset by remember { mutableStateOf(false) }

    val settings = uiState.settings
    val anim = settings.animationLevel

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 680.dp
        val horizontalPad = if (compact) 16.dp else 40.dp

        if (compact) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_screen"),
                contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(SettingsSection.entries) { section ->
                    SettingsCategoryCard(
                        section = section,
                        selected = selectedSection == section,
                        animationLevel = anim,
                        onClick = {
                            confirmReset = false
                            selectedSection = section
                        }
                    )
                    if (selectedSection == section) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsDetailPanel(
                            section = selectedSection,
                            uiState = uiState,
                            confirmReset = confirmReset,
                            onToggleConfirmReset = { confirmReset = it },
                            onNavigateTab = onNavigateTab,
                            onUpdateAppearance = onUpdateAppearance,
                            onUpdateHomeSections = onUpdateHomeSections,
                            onUpdateClockAndWeather = onUpdateClockAndWeather,
                            onRefreshWeather = onRefreshWeather,
                            onRefreshApps = onRefreshApps,
                            onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                            onFreeMemory = onFreeMemory,
                            onResetAllSettings = {
                                confirmReset = false
                                onResetAllSettings()
                            }
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPad, vertical = 12.dp)
                    .testTag("settings_screen"),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(SettingsSection.entries) { section ->
                        SettingsCategoryCard(
                            section = section,
                            selected = selectedSection == section,
                            animationLevel = anim,
                            onClick = {
                                confirmReset = false
                                selectedSection = section
                            }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        SettingsDetailPanel(
                            section = selectedSection,
                            uiState = uiState,
                            confirmReset = confirmReset,
                            onToggleConfirmReset = { confirmReset = it },
                            onNavigateTab = onNavigateTab,
                            onUpdateAppearance = onUpdateAppearance,
                            onUpdateHomeSections = onUpdateHomeSections,
                            onUpdateClockAndWeather = onUpdateClockAndWeather,
                            onRefreshWeather = onRefreshWeather,
                            onRefreshApps = onRefreshApps,
                            onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                            onFreeMemory = onFreeMemory,
                            onResetAllSettings = {
                                confirmReset = false
                                onResetAllSettings()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    section: SettingsSection,
    selected: Boolean,
    animationLevel: AnimationLevel,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && animationLevel != AnimationLevel.NONE) 1.03f else 1f,
        animationSpec = tween(140),
        label = "settingsCatScale"
    )

    val bg = when {
        selected -> Color.White.copy(alpha = 0.16f)
        isFocused -> Color.White.copy(alpha = 0.10f)
        else -> ObsidianGlass
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                width = when {
                    isFocused -> 2.dp
                    selected -> 1.dp
                    else -> 1.dp
                },
                color = when {
                    isFocused -> FocusRingWhite
                    selected -> AccentSky
                    else -> ObsidianGlassBorder
                },
                shape = RoundedCornerShape(16.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("settings_cat_${section.name.lowercase()}")
    ) {
        Icon(
            imageVector = section.icon,
            contentDescription = null,
            tint = if (section == SettingsSection.RESET) DangerRed else if (selected) AccentSky else TextPrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
            Text(
                text = section.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SettingsDetailPanel(
    section: SettingsSection,
    uiState: LauncherUiState,
    confirmReset: Boolean,
    onToggleConfirmReset: (Boolean) -> Unit,
    onNavigateTab: (LauncherTab) -> Unit,
    onUpdateAppearance: (AppearanceTheme, UiScalePreset, AnimationLevel) -> Unit,
    onUpdateHomeSections: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateClockAndWeather: (Boolean, Boolean, Boolean, ClockFormat, String) -> Unit,
    onRefreshWeather: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onFreeMemory: () -> Unit,
    onResetAllSettings: () -> Unit
) {
    val settings = uiState.settings
    val anim = settings.animationLevel

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianGlass)
            .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(22.dp))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        when (section) {
            SettingsSection.WALLPAPER -> {
                val activeWallLabel = if (settings.wallpaperId == "custom" && !settings.customWallpaperPath.isNullOrBlank()) {
                    "Пользовательское изображение"
                } else {
                    BuiltInWallpapers.findById(settings.wallpaperId).title
                }
                InfoRow("Текущие обои", activeWallLabel)
                InfoRow("Заполнение", settings.wallpaperScaleMode.label)
                InfoRow("Затемнение", "${(settings.wallpaperDimAmount * 100).toInt()}%")
                InfoRow("Размытие", "${settings.wallpaperBlurRadius.toInt()} dp")
                TvPillButton(
                    text = "Открыть настройку обоев",
                    icon = Icons.Default.Wallpaper,
                    filledPrimary = true,
                    animationLevel = anim,
                    onClick = { onNavigateTab(LauncherTab.WALLPAPERS) },
                    modifier = Modifier.testTag("settings_open_wallpapers")
                )
            }

            SettingsSection.APPEARANCE -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Цветовая тема интерфейса",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    AppearanceTheme.entries.forEach { theme ->
                        TvPillButton(
                            text = theme.label,
                            icon = if (settings.appearanceTheme == theme) Icons.Default.Check else null,
                            active = settings.appearanceTheme == theme,
                            animationLevel = anim,
                            onClick = {
                                onUpdateAppearance(theme, settings.uiScalePreset, settings.animationLevel)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_${theme.name.lowercase()}")
                        )
                    }
                }
            }

            SettingsSection.UI_SIZE -> {
                Text(
                    text = "Настройте размер карточек и типографики под диагональ телевизора.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                UiScalePreset.entries.forEach { preset ->
                    TvPillButton(
                        text = "${preset.label} (${(preset.scaleFactor * 100).toInt()}%)",
                        icon = if (settings.uiScalePreset == preset) Icons.Default.Check else null,
                        active = settings.uiScalePreset == preset,
                        animationLevel = anim,
                        onClick = {
                            onUpdateAppearance(settings.appearanceTheme, preset, settings.animationLevel)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scale_${preset.name.lowercase()}")
                    )
                }
            }

            SettingsSection.ANIMATIONS -> {
                Text(
                    text = "Для приставок с 1–2 ГБ оперативной памяти рекомендуется «Уменьшенные» или «Выключены».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                AnimationLevel.entries.forEach { level ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TvPillButton(
                            text = level.label,
                            icon = if (settings.animationLevel == level) Icons.Default.Check else null,
                            active = settings.animationLevel == level,
                            animationLevel = anim,
                            onClick = {
                                onUpdateAppearance(settings.appearanceTheme, settings.uiScalePreset, level)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("anim_${level.name.lowercase()}")
                        )
                        Text(
                            text = level.description,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }

            SettingsSection.APPS -> {
                InfoRow("Обнаружено приложений", uiState.allApps.size.toString())
                InfoRow("Избранных", uiState.favoriteApps.size.toString())

                TvPillButton(
                    text = "Назначить лаунчером по умолчанию",
                    icon = Icons.Default.Home,
                    filledPrimary = true,
                    animationLevel = anim,
                    onClick = onOpenDefaultLauncherSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_default_launcher_button")
                )

                TvPillButton(
                    text = "Освободить память (закрыть фоновые)",
                    icon = Icons.Default.Memory,
                    animationLevel = anim,
                    onClick = onFreeMemory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_free_memory_button")
                )

                TvPillButton(
                    text = "Открыть все приложения",
                    icon = Icons.Default.Apps,
                    animationLevel = anim,
                    onClick = { onNavigateTab(LauncherTab.APPS) },
                    modifier = Modifier.fillMaxWidth()
                )

                TvPillButton(
                    text = "Обновить список установленных приложений",
                    icon = Icons.Default.Refresh,
                    animationLevel = anim,
                    onClick = onRefreshApps,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsSection.HOME_SCREEN -> {
                Text(
                    text = "Выберите разделы, которые будут отображаться на главном экране.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                SettingsToggleRow(
                    title = "Избранные приложения",
                    checked = settings.showFavoritesRow,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateHomeSections(
                            it,
                            settings.showRecentRow,
                            settings.showMediaRow,
                            settings.showGamesRow,
                            settings.showToolsRow
                        )
                    },
                    testTag = "toggle_favorites_row"
                )
                SettingsToggleRow(
                    title = "Недавно запущенные",
                    checked = settings.showRecentRow,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateHomeSections(
                            settings.showFavoritesRow,
                            it,
                            settings.showMediaRow,
                            settings.showGamesRow,
                            settings.showToolsRow
                        )
                    },
                    testTag = "toggle_recent_row"
                )
                SettingsToggleRow(
                    title = "Категория «Медиа и кино»",
                    checked = settings.showMediaRow,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateHomeSections(
                            settings.showFavoritesRow,
                            settings.showRecentRow,
                            it,
                            settings.showGamesRow,
                            settings.showToolsRow
                        )
                    },
                    testTag = "toggle_media_row"
                )
                SettingsToggleRow(
                    title = "Категория «Игры»",
                    checked = settings.showGamesRow,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateHomeSections(
                            settings.showFavoritesRow,
                            settings.showRecentRow,
                            settings.showMediaRow,
                            it,
                            settings.showToolsRow
                        )
                    },
                    testTag = "toggle_games_row"
                )
                SettingsToggleRow(
                    title = "Категория «Инструменты»",
                    checked = settings.showToolsRow,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateHomeSections(
                            settings.showFavoritesRow,
                            settings.showRecentRow,
                            settings.showMediaRow,
                            settings.showGamesRow,
                            it
                        )
                    },
                    testTag = "toggle_tools_row"
                )
            }

            SettingsSection.DATE_TIME -> {
                var cityDraft by remember(settings.weatherCity) { mutableStateOf(settings.weatherCity) }

                SettingsToggleRow(
                    title = "Показывать часы в шапке",
                    checked = settings.showClock,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateClockAndWeather(it, settings.showDate, settings.showWeather, settings.clockFormat, settings.weatherCity)
                    },
                    testTag = "toggle_clock"
                )
                SettingsToggleRow(
                    title = "Показывать текущую дату",
                    checked = settings.showDate,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateClockAndWeather(settings.showClock, it, settings.showWeather, settings.clockFormat, settings.weatherCity)
                    },
                    testTag = "toggle_date"
                )
                SettingsToggleRow(
                    title = "Показывать погоду (Open-Meteo)",
                    checked = settings.showWeather,
                    animationLevel = anim,
                    onToggle = {
                        onUpdateClockAndWeather(settings.showClock, settings.showDate, it, settings.clockFormat, settings.weatherCity)
                    },
                    testTag = "toggle_weather"
                )

                Text(
                    text = "Формат времени",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClockFormat.entries.forEach { fmt ->
                        TvPillButton(
                            text = fmt.label,
                            active = settings.clockFormat == fmt,
                            animationLevel = anim,
                            onClick = {
                                onUpdateClockAndWeather(settings.showClock, settings.showDate, settings.showWeather, fmt, settings.weatherCity)
                            }
                        )
                    }
                }

                Text(
                    text = "Город погоды (пусто — определять автоматически)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsTextInput(
                        value = cityDraft,
                        placeholder = "Авто",
                        onValueChange = { cityDraft = it },
                        modifier = Modifier.weight(1f)
                    )
                    TvPillButton(
                        text = "Обновить",
                        icon = Icons.Default.Refresh,
                        filledPrimary = true,
                        animationLevel = anim,
                        onClick = {
                            onUpdateClockAndWeather(settings.showClock, settings.showDate, settings.showWeather, settings.clockFormat, cityDraft)
                            onRefreshWeather(cityDraft)
                        }
                    )
                }
            }

            SettingsSection.ABOUT -> {
                val caps = uiState.deviceCapabilities
                InfoRow("Версия сборки", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                InfoRow("Идентификатор пакета", BuildConfig.APPLICATION_ID)
                InfoRow("Оперативная память", "${caps.totalRamMb} МБ")
                InfoRow("Режим Low-RAM (1–2 ГБ)", if (caps.isLowRamDevice) "Активен" else "Стандартный")
                InfoRow("Аппаратное размытие (API 31+)", if (caps.supportsHardwareBlur) "Поддерживается" else "Лёгкий fallback-режим")
            }

            SettingsSection.RESET -> {
                Text(
                    text = "Сброс восстановит стандартные обои, порядок приложений, избранное и все параметры оформления.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (!confirmReset) {
                    TvPillButton(
                        text = "Сбросить все настройки",
                        icon = Icons.Default.RestartAlt,
                        animationLevel = anim,
                        onClick = { onToggleConfirmReset(true) },
                        modifier = Modifier.testTag("settings_reset_initiate")
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvPillButton(
                            text = "Подтвердить сброс",
                            icon = Icons.Default.Check,
                            filledPrimary = true,
                            animationLevel = anim,
                            onClick = onResetAllSettings,
                            modifier = Modifier.testTag("settings_reset_confirm")
                        )
                        TvPillButton(
                            text = "Отмена",
                            animationLevel = anim,
                            onClick = { onToggleConfirmReset(false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    animationLevel: AnimationLevel,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && animationLevel != AnimationLevel.NONE) 1.02f else 1f,
        animationSpec = tween(120),
        label = "toggleScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) FocusRingWhite else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onToggle(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0B0E14),
                checkedTrackColor = AccentSky,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Color(0xFF1F2737)
            )
        )
    }
}

@Composable
private fun SettingsTextInput(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
            cursorBrush = SolidColor(AccentSky),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(text = placeholder, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                }
                inner()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
    }
}
