package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategory
import com.example.data.model.InstalledApp
import com.example.ui.LauncherUiState
import com.example.ui.components.TvAppTileCard
import com.example.ui.components.TvPillButton
import com.example.ui.theme.AccentSky
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AppsScreen(
    uiState: LauncherUiState,
    loadIcon: suspend (String) -> ImageBitmap?,
    onSelectCategory: (AppCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onToggleReorderMode: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppFocused: (String) -> Unit,
    onOpenContextMenu: (InstalledApp) -> Unit,
    onMoveApp: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val anim = uiState.settings.animationLevel
    val scale = uiState.settings.uiScalePreset.scaleFactor

    val filteredApps = remember(
        uiState.allApps,
        uiState.settings.customAppOrder,
        uiState.selectedCategory,
        uiState.appsSearchQuery
    ) {
        val base = uiState.visibleApps
        val byCat = if (uiState.selectedCategory == AppCategory.ALL) {
            base
        } else {
            base.filter { it.category == uiState.selectedCategory }
        }
        val query = uiState.appsSearchQuery.trim()
        if (query.isEmpty()) byCat
        else byCat.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 680.dp
        val horizontalPad = if (compact) 16.dp else 40.dp
        val cardWidth = (if (compact) 152f else 196f * scale).dp
        val cardHeight = (if (compact) 92f else 116f * scale).dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("apps_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Все приложения",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Найдено: ${filteredApps.size} · Зажмите или нажмите Меню для параметров",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvPillButton(
                        text = if (uiState.isReorderMode) "Готово" else "Порядок",
                        icon = if (uiState.isReorderMode) Icons.Default.Check else Icons.Default.SwapHoriz,
                        active = uiState.isReorderMode,
                        animationLevel = anim,
                        onClick = onToggleReorderMode,
                        iconOnly = true,
                        modifier = Modifier.testTag("apps_reorder_button")
                    )

                    TvPillButton(
                        text = "Обновить",
                        icon = Icons.Default.Refresh,
                        animationLevel = anim,
                        onClick = onRefreshApps,
                        iconOnly = true,
                        modifier = Modifier.testTag("apps_refresh_button")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(AppCategory.entries.filter { it != AppCategory.SYSTEM }) { category ->
                        TvPillButton(
                            text = category.label,
                            active = category == uiState.selectedCategory,
                            animationLevel = anim,
                            onClick = { onSelectCategory(category) },
                            modifier = Modifier.testTag("apps_cat_${category.name.lowercase()}")
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .widthIn(min = 180.dp, max = 260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianGlass)
                        .border(1.dp, ObsidianGlassBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Поиск",
                        tint = TextSecondary
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.appsSearchQuery.isEmpty()) {
                            Text(
                                text = "Поиск приложений...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        BasicTextField(
                            value = uiState.appsSearchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                            cursorBrush = SolidColor(AccentSky),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_search_input")
                        )
                    }
                }
            }

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalPad),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                        Text(
                            text = "Приложения не найдены",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Попробуйте сменить категорию или обновить список установленных программ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = cardWidth),
                    contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        TvAppTileCard(
                            app = app,
                            isFavorite = app.packageName in uiState.settings.favoritePackages,
                            isHidden = false,
                            isReorderMode = uiState.isReorderMode,
                            animationLevel = anim,
                            loadIcon = loadIcon,
                            onLaunch = { onLaunchApp(app) },
                            onFocused = { onAppFocused(app.packageName) },
                            onOpenMenu = { onOpenContextMenu(app) },
                            onMoveLeft = { onMoveApp(app.packageName, -1) },
                            onMoveRight = { onMoveApp(app.packageName, +1) },
                            cardWidth = cardWidth,
                            cardHeight = cardHeight,
                            modifier = Modifier.testTag("grid_app_${app.packageName}")
                        )
                    }
                }
            }
        }
    }
}
