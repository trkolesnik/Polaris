package com.example.ui.components

import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.runtime.rememberCoroutineScope
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.model.AnimationLevel
import com.example.data.model.BuiltInWallpapers
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherTab
import com.example.data.model.WallpaperScaleMode
import com.example.data.model.WeatherInfo
import com.example.ui.theme.AccentSky
import com.example.ui.theme.FocusRingWhite
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperPath: String?,
    scaleMode: WallpaperScaleMode,
    dimAmount: Float,
    blurRadius: Float,
    supportsHardwareBlur: Boolean,
    isLowRam: Boolean,
    modifier: Modifier = Modifier
) {
    val contentScale = when (scaleMode) {
        WallpaperScaleMode.FILL -> ContentScale.Crop
        WallpaperScaleMode.FIT -> ContentScale.Fit
        WallpaperScaleMode.CROP -> ContentScale.FillBounds
    }

    val blurModifier = if (blurRadius > 0.5f && supportsHardwareBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(blurRadius.dp)
    } else {
        Modifier
    }

    // Soft fallback dimming boost when hardware blur is requested on older APIs / low-RAM devices
    val effectiveDim = if (blurRadius > 0.5f && (!supportsHardwareBlur || Build.VERSION.SDK_INT < Build.VERSION_CODES.S)) {
        (dimAmount + (blurRadius / 24f) * 0.25f).coerceIn(0f, 0.90f)
    } else {
        dimAmount.coerceIn(0f, 0.85f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val customFile = customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
        if (wallpaperId == "custom" && customFile != null) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(customFile)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .crossfade(!isLowRam)
                    .build(),
                contentDescription = "Пользовательские обои",
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
        } else {
            val builtIn = BuiltInWallpapers.findById(wallpaperId)
            Image(
                painter = painterResource(id = builtIn.drawableRes),
                contentDescription = builtIn.title,
                contentScale = contentScale,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
        }

        // User-configured dim overlay + subtle top/bottom readability vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = (effectiveDim + 0.12f).coerceAtMost(0.92f)),
                            Color.Black.copy(alpha = effectiveDim),
                            MaterialTheme.colorScheme.background.copy(alpha = (effectiveDim + 0.22f).coerceAtMost(0.95f))
                        )
                    )
                )
        )
    }
}

@Composable
fun LauncherTopBar(
    onOpenSystemSettings: () -> Unit,
    activeTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
    formattedTime: String,
    formattedDate: String,
    weather: WeatherInfo,
    showClock: Boolean,
    showDate: Boolean,
    showWeather: Boolean,
    animationLevel: AnimationLevel,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compactMode) 16.dp else 40.dp,
                vertical = if (compactMode) 12.dp else 18.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactMode) 12.dp else 32.dp)
        ) {
            if (showClock && formattedTime.isNotEmpty()) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    modifier = Modifier.testTag("top_clock")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 16.dp)
            ) {
                LauncherTab.entries.forEach { tab ->
                    TopNavTabItem(
                        label = tab.label,
                        icon = when (tab) {
                            LauncherTab.HOME -> Icons.Default.Home
                            LauncherTab.APPS -> Icons.Default.Apps
                            LauncherTab.WALLPAPERS -> Icons.Default.Wallpaper
                            LauncherTab.SETTINGS -> Icons.Default.Settings
                        },
                        selected = tab == activeTab,
                        animationLevel = animationLevel,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                    )
                }
                val isOnline = rememberIsOnline()
                TopNavTabItem(
                    label = if (isOnline) "Настройки телевизора" else "Нет подключения к сети",
                    icon = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                    iconTint = if (isOnline) null else Color(0xFFFF4D4D),
                    selected = false,
                    animationLevel = animationLevel,
                    onClick = onOpenSystemSettings,
                    modifier = Modifier.testTag("system_settings_button")
                )
            }
        }

        if (!compactMode && (showWeather || showDate)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showWeather && weather.temperatureCelsius != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (weather.weatherCode == 0) Icons.Default.WbSunny else Icons.Default.Cloud,
                            contentDescription = "Погода",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        val weatherLabel = listOf("${weather.temperatureCelsius}°C", weather.cityName)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Text(
                            text = weatherLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }

                if (showDate && formattedDate.isNotEmpty()) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }

            }
        }
    }
}

@Composable
private fun TopNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    animationLevel: AnimationLevel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = when {
            animationLevel == AnimationLevel.NONE -> 1f
            isFocused -> 1.06f
            else -> 1f
        },
        animationSpec = tween(durationMillis = if (animationLevel == AnimationLevel.SMOOTH) 160 else 80),
        label = "tabScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (isFocused) 1.5.dp else 0.dp,
                color = if (isFocused) FocusRingWhite else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint ?: if (selected || isFocused) TextPrimary else TextSecondary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 28.dp else 0.dp)
                .height(2.dp)
                .background(if (selected) TextPrimary else Color.Transparent, CircleShape)
        )
    }
}

@Composable
fun TvPillButton(
    text: String,
    onClick: () -> Unit,
    animationLevel: AnimationLevel,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = TextPrimary,
    filledPrimary: Boolean = false,
    active: Boolean = false,
    iconOnly: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    val targetScale = when {
        animationLevel == AnimationLevel.NONE -> 1f
        isFocused -> 1.05f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = if (animationLevel == AnimationLevel.SMOOTH) 160 else 70),
        label = "pillScale"
    )

    val bg = when {
        filledPrimary -> Color.White
        active -> AccentSky.copy(alpha = 0.24f)
        isFocused -> Color(0xE6263042)
        else -> ObsidianGlass
    }
    val fg = if (filledPrimary) Color(0xFF0B0E14) else TextPrimary
    val borderColor = when {
        isFocused -> FocusRingWhite
        active -> AccentSky
        filledPrimary -> Color.Transparent
        else -> ObsidianGlassBorder
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (filledPrimary) Color.Black else Color.White),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = if (iconOnly) text else null,
                tint = if (filledPrimary) Color(0xFF0B0E14) else iconTint,
                modifier = Modifier.size(if (iconOnly) 22.dp else 16.dp)
            )
        }
        if (!iconOnly || icon == null) Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun TvAppTileCard(
    app: InstalledApp,
    isFavorite: Boolean,
    isHidden: Boolean,
    isReorderMode: Boolean,
    animationLevel: AnimationLevel,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunch: () -> Unit,
    onFocused: () -> Unit,
    onOpenMenu: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    focusRequester: FocusRequester? = null,
    cardWidth: Dp = 208.dp,
    cardHeight: Dp = 122.dp,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val holdScope = rememberCoroutineScope()
    var holdJob by remember { mutableStateOf<Job?>(null) }
    var okPressed by remember { mutableStateOf(false) }
    var holdFired by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = when {
            animationLevel == AnimationLevel.NONE -> 1f
            isFocused -> 1.06f
            else -> 1f
        },
        animationSpec = tween(durationMillis = if (animationLevel == AnimationLevel.SMOOTH) 170 else 70),
        label = "cardScale"
    )

    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = loadIcon(app.packageName)
    }

    val baseAccent = Color(app.accentColorArgb)
    val cardBrush = Brush.linearGradient(
        colors = listOf(
            baseAccent.copy(alpha = 0.95f),
            Color(0xFF0B0F17)
        )
    )

    Column(
        modifier = modifier.width(cardWidth),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .scale(scale)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .clip(RoundedCornerShape(18.dp))
                .background(cardBrush)
                .border(
                    width = if (isFocused) 2.5.dp else 1.dp,
                    color = if (isFocused) FocusRingWhite else ObsidianGlassBorder,
                    shape = RoundedCornerShape(18.dp)
                )
                .onFocusChanged { state ->
                    isFocused = state.isFocused
                    if (state.isFocused) onFocused()
                    else {
                        holdJob?.cancel()
                        okPressed = false
                        holdFired = false
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    val isOk = keyEvent.key == Key.DirectionCenter ||
                        keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                    if (isOk) {
                        // Короткое нажатие открывает, удержание 3 секунды вызывает меню
                        if (keyEvent.type == KeyEventType.KeyDown) {
                            // Часть пультов шлёт повторы как новые нажатия, поэтому смотрим на флаги
                            if (!okPressed && !holdFired) {
                                okPressed = true
                                holdJob?.cancel()
                                holdJob = holdScope.launch {
                                    delay(3000L)
                                    okPressed = false
                                    holdFired = true
                                    onOpenMenu()
                                }
                            }
                        } else if (keyEvent.type == KeyEventType.KeyUp) {
                            holdJob?.cancel()
                            val shortPress = okPressed
                            okPressed = false
                            holdFired = false
                            if (shortPress) onLaunch()
                        }
                        true
                    } else if (keyEvent.type == KeyEventType.KeyDown) {
                        when {
                            isReorderMode && keyEvent.key == Key.DirectionLeft -> {
                                onMoveLeft()
                                true
                            }
                            isReorderMode && keyEvent.key == Key.DirectionRight -> {
                                onMoveRight()
                                true
                            }
                            keyEvent.key == Key.Menu || keyEvent.key == Key.Info -> {
                                onOpenMenu()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White),
                    onClick = onLaunch
                )
        ) {
            val image = iconBitmap
            if (image != null && image.width > image.height * 1.3f) {
                Image(
                    bitmap = image,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = app.label,
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Center)
                )
            }

            if (isFavorite) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "В избранном",
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(11.dp)
                )
            }

            if (isHidden) {
                Icon(
                    imageVector = Icons.Default.VisibilityOff,
                    contentDescription = "Скрыто",
                    tint = TextSecondary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(16.dp)
                )
            }

            if (isReorderMode && isFocused) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Влево",
                        tint = Color.White,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onMoveLeft() }
                    )
                    Text(
                        text = "◀ ▶",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentSky
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Вправо",
                        tint = Color.White,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onMoveRight() }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isFocused) TextPrimary else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AppContextDialog(
    app: InstalledApp,
    isFavorite: Boolean,
    isHidden: Boolean,
    animationLevel: AnimationLevel,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onOpenSystemInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    var armed by remember { mutableStateOf(false) }
    val openedAt = remember { android.os.SystemClock.uptimeMillis() }
    var lastOkEvent by remember { mutableStateOf(android.os.SystemClock.uptimeMillis()) }
    LaunchedEffect(app.packageName) {
        runCatching { firstFocus.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ObsidianGlassBorder),
            modifier = Modifier
                .widthIn(min = 320.dp, max = 440.dp)
                .testTag("app_context_dialog")
                .onPreviewKeyEvent { event ->
                    val isOk = event.key == Key.DirectionCenter ||
                        event.key == Key.Enter || event.key == Key.NumPadEnter
                    if (isOk) {
                        val now = android.os.SystemClock.uptimeMillis()
                        // Зажатая кнопка шлёт события каждые ~50–100 мс; новое нажатие после паузы
                        if (event.type == KeyEventType.KeyDown && !armed &&
                            now - lastOkEvent > 350 && now - openedAt > 700
                        ) armed = true
                        lastOkEvent = now
                    }
                    isOk && !armed
                }
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.category.label} · ${app.packageName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                ContextActionRow(
                    icon = Icons.Default.Launch,
                    label = "Открыть приложение",
                    animationLevel = animationLevel,
                    onClick = {
                        onDismiss()
                        onLaunch()
                    },
                    modifier = Modifier.focusRequester(firstFocus)
                )

                ContextActionRow(
                    icon = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    iconTint = if (isFavorite) StarGold else TextPrimary,
                    label = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
                    animationLevel = animationLevel,
                    onClick = {
                        onToggleFavorite()
                        onDismiss()
                    }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ContextActionRow(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        label = "Сдвинуть влево",
                        animationLevel = animationLevel,
                        onClick = onMoveLeft,
                        modifier = Modifier.weight(1f)
                    )
                    ContextActionRow(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        label = "Вправо",
                        animationLevel = animationLevel,
                        onClick = onMoveRight,
                        modifier = Modifier.weight(1f)
                    )
                }

                ContextActionRow(
                    icon = Icons.Default.Info,
                    label = "О приложении (система)",
                    animationLevel = animationLevel,
                    onClick = onOpenSystemInfo
                )

                if (!app.isSystemApp) {
                    ContextActionRow(
                        icon = Icons.Default.Delete,
                        iconTint = Color(0xFFFF6B6B),
                        label = "Удалить приложение",
                        animationLevel = animationLevel,
                        onClick = onUninstall
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    animationLevel: AnimationLevel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = TextPrimary
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && animationLevel != AnimationLevel.NONE) 1.02f else 1f,
        animationSpec = tween(120),
        label = "ctxRowScale"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) FocusRingWhite else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


/** true, пока у приставки есть интернет по Wi-Fi или кабелю; обновляется сразу при изменении сети. */
@Composable
private fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    var online by remember { mutableStateOf(true) }
    DisposableEffect(context) {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        if (cm == null) {
            onDispose { }
        } else {
            fun check(): Boolean {
                val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                return caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                    caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
            online = runCatching { check() }.getOrDefault(true)
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val callback = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) { handler.post { online = runCatching { check() }.getOrDefault(true) } }
                override fun onLost(network: android.net.Network) { handler.post { online = runCatching { check() }.getOrDefault(false) } }
                override fun onCapabilitiesChanged(network: android.net.Network, caps: android.net.NetworkCapabilities) { handler.post { online = runCatching { check() }.getOrDefault(true) } }
            }
            val registered = runCatching { cm.registerDefaultNetworkCallback(callback) }.isSuccess
            onDispose { if (registered) runCatching { cm.unregisterNetworkCallback(callback) } }
        }
    }
    return online
}
