package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnimationLevel
import com.example.data.model.BuiltInWallpaper
import com.example.data.model.BuiltInWallpapers
import com.example.data.model.WallpaperScaleMode
import com.example.ui.LauncherUiState
import com.example.ui.components.TvPillButton
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.AccentSky
import com.example.ui.theme.FocusRingWhite
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun WallpapersScreen(
    uiState: LauncherUiState,
    onImportCustomUri: (Uri) -> Unit,
    onSelectBuiltIn: (String) -> Unit,
    onUpdateAdjustments: (WallpaperScaleMode, Float, Float) -> Unit,
    onApply: () -> Unit,
    onCancelPreview: () -> Unit,
    onResetDefault: () -> Unit,
    onPickerUnavailable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val draft = uiState.wallpaperDraft
    val anim = uiState.settings.animationLevel

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCustomUri(uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportCustomUri(uri)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 680.dp
        val horizontalPad = if (compact) 16.dp else 40.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("wallpapers_screen"),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Обои и фон рабочего стола",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Поддержка JPG, PNG и WebP · Предпросмотр в реальном времени · Сохраняется после перезагрузки",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (draft.isPreviewActive) {
                            TvPillButton(
                                text = "Отмена",
                                icon = Icons.Default.Close,
                                animationLevel = anim,
                                onClick = onCancelPreview,
                                modifier = Modifier.testTag("wallpaper_cancel_button")
                            )
                        }
                        TvPillButton(
                            text = "Применить обои",
                            icon = Icons.Default.Check,
                            filledPrimary = true,
                            animationLevel = anim,
                            onClick = onApply,
                            modifier = Modifier.testTag("wallpaper_apply_button")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Live 16:9 TV Preview Card
                    Box(
                        modifier = Modifier
                            .weight(if (compact) 1f else 1.15f)
                            .height(if (compact) 190.dp else 260.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(22.dp))
                            .testTag("wallpaper_preview_card")
                    ) {
                        WallpaperBackdrop(
                            wallpaperId = draft.wallpaperId,
                            customWallpaperPath = draft.previewCustomPath,
                            scaleMode = draft.scaleMode,
                            dimAmount = draft.dimAmount,
                            blurRadius = draft.blurRadius,
                            supportsHardwareBlur = uiState.deviceCapabilities.supportsHardwareBlur,
                            isLowRam = uiState.deviceCapabilities.isLowRamDevice
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.formattedTime,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (draft.isPreviewActive) "Предпросмотр" else "Активные обои",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (draft.isPreviewActive) AccentSky else SuccessGreen,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.5f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Проверка читаемости текста",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Режим: ${draft.scaleMode.label} · Затемнение ${(draft.dimAmount * 100).roundToInt()}% · Размытие ${draft.blurRadius.roundToInt()} dp",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (!compact) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CustomImportPanel(
                                animationLevel = anim,
                                onPickGallery = {
                                    try {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } catch (_: ActivityNotFoundException) {
                                        try {
                                            documentLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
                                        } catch (_: Exception) {
                                            onPickerUnavailable("На устройстве отсутствует системный выбор файлов")
                                        }
                                    }
                                },
                                onPickFileManager = {
                                    try {
                                        documentLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
                                    } catch (_: Exception) {
                                        onPickerUnavailable("Файловый менеджер не найден на устройстве")
                                    }
                                },
                                onResetDefault = onResetDefault
                            )
                        }
                    }
                }
            }

            if (compact) {
                item {
                    CustomImportPanel(
                        animationLevel = anim,
                        onPickGallery = {
                            try {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: ActivityNotFoundException) {
                                try {
                                    documentLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
                                } catch (_: Exception) {
                                    onPickerUnavailable("На устройстве отсутствует системный выбор файлов")
                                }
                            }
                        },
                        onPickFileManager = {
                            try {
                                documentLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
                            } catch (_: Exception) {
                                onPickerUnavailable("Файловый менеджер не найден на устройстве")
                            }
                        },
                        onResetDefault = onResetDefault
                    )
                }
            }

            // Scale Mode & Dim / Blur Adjustments
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianGlass)
                        .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Масштабирование и читаемость",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WallpaperScaleMode.entries.forEach { mode ->
                            TvPillButton(
                                text = mode.label,
                                active = draft.scaleMode == mode,
                                animationLevel = anim,
                                onClick = {
                                    onUpdateAdjustments(mode, draft.dimAmount, draft.blurRadius)
                                },
                                modifier = Modifier.testTag("scale_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = draft.scaleMode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        AdjustmentControl(
                            title = "Затемнение фона",
                            valueLabel = "${(draft.dimAmount * 100).roundToInt()}%",
                            value = draft.dimAmount,
                            valueRange = 0f..0.85f,
                            step = 0.05f,
                            animationLevel = anim,
                            onValueChange = { next ->
                                onUpdateAdjustments(draft.scaleMode, next.coerceIn(0f, 0.85f), draft.blurRadius)
                            },
                            modifier = Modifier.weight(1f)
                        )

                        val blurNote = if (uiState.deviceCapabilities.supportsHardwareBlur) {
                            "${draft.blurRadius.roundToInt()} dp"
                        } else {
                            "${draft.blurRadius.roundToInt()} dp (мягкое затемнение)"
                        }
                        AdjustmentControl(
                            title = "Размытие фона",
                            valueLabel = blurNote,
                            value = draft.blurRadius,
                            valueRange = 0f..24f,
                            step = 2f,
                            animationLevel = anim,
                            onValueChange = { next ->
                                onUpdateAdjustments(draft.scaleMode, draft.dimAmount, next.coerceIn(0f, 24f))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Built-in wallpapers
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Встроенная коллекция 4K",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(BuiltInWallpapers.items, key = { it.id }) { wallpaper ->
                            BuiltInWallpaperCard(
                                wallpaper = wallpaper,
                                selected = draft.wallpaperId == wallpaper.id,
                                animationLevel = anim,
                                onClick = { onSelectBuiltIn(wallpaper.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomImportPanel(
    animationLevel: AnimationLevel,
    onPickGallery: () -> Unit,
    onPickFileManager: () -> Unit,
    onResetDefault: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianGlass)
            .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(20.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Собственные обои",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Text(
            text = "Выберите изображение JPG, PNG или WebP из галереи или USB-накопителя через файловый менеджер.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        TvPillButton(
            text = "Выбрать из галереи",
            icon = Icons.Default.PhotoLibrary,
            animationLevel = animationLevel,
            onClick = onPickGallery,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wallpaper_pick_gallery")
        )

        TvPillButton(
            text = "Открыть файловый менеджер",
            icon = Icons.Default.FolderOpen,
            animationLevel = animationLevel,
            onClick = onPickFileManager,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wallpaper_pick_file")
        )

        TvPillButton(
            text = "Сбросить к стандартным",
            icon = Icons.Default.RestartAlt,
            animationLevel = animationLevel,
            onClick = onResetDefault,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wallpaper_reset_default")
        )
    }
}

@Composable
private fun AdjustmentControl(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    animationLevel: AnimationLevel,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = valueLabel, style = MaterialTheme.typography.labelLarge, color = AccentSky)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TvPillButton(
                text = "",
                icon = Icons.Default.Remove,
                animationLevel = animationLevel,
                onClick = { onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive)) }
            )
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = AccentSky,
                    inactiveTrackColor = ObsidianGlassBorder
                ),
                modifier = Modifier.weight(1f)
            )
            TvPillButton(
                text = "",
                icon = Icons.Default.Add,
                animationLevel = animationLevel,
                onClick = { onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive)) }
            )
        }
    }
}

@Composable
private fun BuiltInWallpaperCard(
    wallpaper: BuiltInWallpaper,
    selected: Boolean,
    animationLevel: AnimationLevel,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && animationLevel != AnimationLevel.NONE) 1.05f else 1f,
        animationSpec = tween(150),
        label = "wallCardScale"
    )

    Column(
        modifier = Modifier
            .width(236.dp)
            .testTag("builtin_wallpaper_${wallpaper.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .scale(scale)
                .clip(RoundedCornerShape(18.dp))
                .border(
                    width = when {
                        isFocused -> 2.5.dp
                        selected -> 2.dp
                        else -> 1.dp
                    },
                    color = when {
                        isFocused -> FocusRingWhite
                        selected -> AccentSky
                        else -> ObsidianGlassBorder
                    },
                    shape = RoundedCornerShape(18.dp)
                )
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onClick)
        ) {
            Image(
                painter = painterResource(id = wallpaper.drawableRes),
                contentDescription = wallpaper.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentSky)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Выбрано",
                        tint = Color(0xFF0B0E14),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Text(
            text = wallpaper.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = wallpaper.subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
