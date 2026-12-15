package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InstalledApp
import com.example.data.model.LauncherTab
import com.example.ui.LauncherUiState
import com.example.ui.components.TvAppTileCard
import com.example.ui.components.TvPillButton
import com.example.ui.theme.AccentSky
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppFocused: (String) -> Unit,
    onOpenContextMenu: (InstalledApp) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleReorderMode: () -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onMoveCustomOrder: (String, Int) -> Unit,
    onNavigateTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = uiState.settings.uiScalePreset.scaleFactor
    val anim = uiState.settings.animationLevel
    val focusedApp = uiState.focusedApp
    val isFocusedAppFavorite = focusedApp?.packageName in uiState.settings.favoritePackages

    val restoreFocusRequester = remember { FocusRequester() }
    LaunchedEffect(uiState.focusRestoreTick) {
        if (uiState.focusRestoreTick > 0) {
            runCatching { restoreFocusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 680.dp
        val horizontalPad = if (compact) 16.dp else 40.dp
        val cardWidth = (if (compact) 156f else 208f * scale).dp
        val cardHeight = (if (compact) 94f else 122f * scale).dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "quick_action_bar") {
                QuickActionBar(
                    focusedApp = focusedApp,
                    isFavorite = isFocusedAppFavorite,
                    isReorderMode = uiState.isReorderMode,
                    compact = compact,
                    animationLevel = anim,
                    onToggleFavorite = {
                        focusedApp?.let { onToggleFavorite(it.packageName) }
                    },
                    onToggleReorder = onToggleReorderMode,
                    onOpenAllApps = { onNavigateTab(LauncherTab.APPS) },
                    modifier = Modifier.padding(horizontal = horizontalPad)
                )
            }

            if (uiState.settings.showFavoritesRow) {
                item(key = "row_favorites") {
                    if (uiState.favoriteApps.isNotEmpty()) {
                        AppCategoryRow(
                            title = "Избранные приложения",
                            apps = uiState.favoriteApps,
                            favoriteSet = uiState.settings.favoritePackages.toSet(),
                            hiddenSet = uiState.settings.hiddenPackages,
                            focusedPackage = uiState.focusedAppPackage,
                            restoreFocusRequester = restoreFocusRequester,
                            isReorderMode = uiState.isReorderMode,
                            animationLevel = anim,
                            horizontalPad = horizontalPad,
                            cardWidth = cardWidth,
                            cardHeight = cardHeight,
                            loadIcon = loadIcon,
                            onLaunchApp = onLaunchApp,
                            onAppFocused = onAppFocused,
                            onOpenContextMenu = onOpenContextMenu,
                            onMoveLeft = { pkg -> onMoveFavorite(pkg, -1) },
                            onMoveRight = { pkg -> onMoveFavorite(pkg, +1) }
                        )
                    } else if (!uiState.isLoadingApps) {
                        EmptyRowHint(
                            title = "Избранные приложения",
                            hint = "Откройте «Приложения» или нажмите «В избранное», чтобы закрепить любимые сервисы здесь.",
                            horizontalPad = horizontalPad
                        )
                    }
                }
            }

            if (uiState.settings.showRecentRow && uiState.recentApps.isNotEmpty()) {
                item(key = "row_recent") {
                    AppCategoryRow(
                        title = "Недавно запущенные",
                        apps = uiState.recentApps,
                        favoriteSet = uiState.settings.favoritePackages.toSet(),
                        hiddenSet = uiState.settings.hiddenPackages,
                        focusedPackage = uiState.focusedAppPackage,
                        restoreFocusRequester = null,
                        isReorderMode = false,
                        animationLevel = anim,
                        horizontalPad = horizontalPad,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onAppFocused = onAppFocused,
                        onOpenContextMenu = onOpenContextMenu,
                        onMoveLeft = {},
                        onMoveRight = {}
                    )
                }
            }

            if (uiState.settings.showMediaRow && uiState.mediaApps.isNotEmpty()) {
                item(key = "row_media") {
                    AppCategoryRow(
                        title = "Медиа и кино",
                        apps = uiState.mediaApps,
                        favoriteSet = uiState.settings.favoritePackages.toSet(),
                        hiddenSet = uiState.settings.hiddenPackages,
                        focusedPackage = uiState.focusedAppPackage,
                        restoreFocusRequester = null,
                        isReorderMode = uiState.isReorderMode,
                        animationLevel = anim,
                        horizontalPad = horizontalPad,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onAppFocused = onAppFocused,
                        onOpenContextMenu = onOpenContextMenu,
                        onMoveLeft = { pkg -> onMoveCustomOrder(pkg, -1) },
                        onMoveRight = { pkg -> onMoveCustomOrder(pkg, +1) }
                    )
                }
            }

            if (uiState.settings.showGamesRow && uiState.gameApps.isNotEmpty()) {
                item(key = "row_games") {
                    AppCategoryRow(
                        title = "Игры",
                        apps = uiState.gameApps,
                        favoriteSet = uiState.settings.favoritePackages.toSet(),
                        hiddenSet = uiState.settings.hiddenPackages,
                        focusedPackage = uiState.focusedAppPackage,
                        restoreFocusRequester = null,
                        isReorderMode = uiState.isReorderMode,
                        animationLevel = anim,
                        horizontalPad = horizontalPad,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onAppFocused = onAppFocused,
                        onOpenContextMenu = onOpenContextMenu,
                        onMoveLeft = { pkg -> onMoveCustomOrder(pkg, -1) },
                        onMoveRight = { pkg -> onMoveCustomOrder(pkg, +1) }
                    )
                }
            }

            if (uiState.settings.showToolsRow && uiState.toolApps.isNotEmpty()) {
                item(key = "row_tools") {
                    AppCategoryRow(
                        title = "Инструменты",
                        apps = uiState.toolApps,
                        favoriteSet = uiState.settings.favoritePackages.toSet(),
                        hiddenSet = uiState.settings.hiddenPackages,
                        focusedPackage = uiState.focusedAppPackage,
                        restoreFocusRequester = null,
                        isReorderMode = uiState.isReorderMode,
                        animationLevel = anim,
                        horizontalPad = horizontalPad,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onAppFocused = onAppFocused,
                        onOpenContextMenu = onOpenContextMenu,
                        onMoveLeft = { pkg -> onMoveCustomOrder(pkg, -1) },
                        onMoveRight = { pkg -> onMoveCustomOrder(pkg, +1) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionBar(
    focusedApp: InstalledApp?,
    isFavorite: Boolean,
    isReorderMode: Boolean,
    compact: Boolean,
    animationLevel: com.example.data.model.AnimationLevel,
    onToggleFavorite: () -> Unit,
    onToggleReorder: () -> Unit,
    onOpenAllApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (!compact) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = focusedApp?.label ?: "Выберите приложение",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (focusedApp != null) {
                    Text(
                        text = "·  ${focusedApp.category.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (focusedApp != null) {
                TvPillButton(
                    text = if (isFavorite) "Убрать из избранного" else "В избранное",
                    icon = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                    iconTint = if (isFavorite) StarGold else TextPrimary,
                    animationLevel = animationLevel,
                    onClick = onToggleFavorite,
                    iconOnly = true,
                    modifier = Modifier.testTag("quick_favorite_button")
                )
            }

            TvPillButton(
                text = if (isReorderMode) "Готово" else "Изменить порядок",
                icon = if (isReorderMode) Icons.Default.Check else Icons.Default.SwapHoriz,
                active = isReorderMode,
                animationLevel = animationLevel,
                onClick = onToggleReorder,
                iconOnly = true,
                modifier = Modifier.testTag("quick_reorder_button")
            )

            TvPillButton(
                text = "Все приложения",
                icon = Icons.Default.Apps,
                iconOnly = true,
                animationLevel = animationLevel,
                onClick = onOpenAllApps,
                modifier = Modifier.testTag("quick_all_apps_button")
            )
        }
    }
}

@Composable
private fun AppCategoryRow(
    title: String,
    apps: List<InstalledApp>,
    favoriteSet: Set<String>,
    hiddenSet: Set<String>,
    focusedPackage: String?,
    restoreFocusRequester: FocusRequester?,
    isReorderMode: Boolean,
    animationLevel: com.example.data.model.AnimationLevel,
    horizontalPad: androidx.compose.ui.unit.Dp,
    cardWidth: androidx.compose.ui.unit.Dp,
    cardHeight: androidx.compose.ui.unit.Dp,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppFocused: (String) -> Unit,
    onOpenContextMenu: (InstalledApp) -> Unit,
    onMoveLeft: (String) -> Unit,
    onMoveRight: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = if (title == "Избранные приложения") MaterialTheme.typography.titleMedium
                else MaterialTheme.typography.titleLarge,
                color = if (title == "Избранные приложения") TextSecondary else TextPrimary
            )
            Text(
                text = apps.size.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPad),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(apps, key = { "${title}_${it.packageName}" }) { app ->
                val requester = if (restoreFocusRequester != null && app.packageName == focusedPackage) {
                    restoreFocusRequester
                } else {
                    null
                }
                TvAppTileCard(
                    app = app,
                    isFavorite = app.packageName in favoriteSet,
                    isHidden = app.packageName in hiddenSet,
                    isReorderMode = isReorderMode,
                    animationLevel = animationLevel,
                    loadIcon = loadIcon,
                    onLaunch = { onLaunchApp(app) },
                    onFocused = { onAppFocused(app.packageName) },
                    onOpenMenu = { onOpenContextMenu(app) },
                    onMoveLeft = { onMoveLeft(app.packageName) },
                    onMoveRight = { onMoveRight(app.packageName) },
                    focusRequester = requester,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    modifier = Modifier.testTag("app_card_${app.packageName}")
                )
            }
        }
    }
}

@Composable
private fun EmptyRowHint(
    title: String,
    hint: String,
    horizontalPad: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x88141A26))
                .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(16.dp))
                .padding(18.dp)
        ) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
