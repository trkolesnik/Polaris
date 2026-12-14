package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.example.data.model.AppearanceTheme

@Composable
fun PolarisTvTheme(
    appearanceTheme: AppearanceTheme = AppearanceTheme.OBSIDIAN,
    uiScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appearanceTheme) {
        AppearanceTheme.OBSIDIAN -> darkColorScheme(
            primary = AccentSky,
            onPrimary = HeroCtaForeground,
            secondary = StarGold,
            background = ObsidianBackground,
            onBackground = TextPrimary,
            surface = ObsidianSurface,
            onSurface = TextPrimary,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            outline = ObsidianGlassBorder,
            error = DangerRed
        )
        AppearanceTheme.MIDNIGHT_BLUE -> darkColorScheme(
            primary = AccentSkyBright,
            onPrimary = HeroCtaForeground,
            secondary = StarGold,
            background = MidnightBackground,
            onBackground = TextPrimary,
            surface = MidnightSurface,
            onSurface = TextPrimary,
            surfaceVariant = MidnightSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            outline = ObsidianGlassBorder,
            error = DangerRed
        )
        AppearanceTheme.CINEMA_AMOLED -> darkColorScheme(
            primary = AccentSky,
            onPrimary = HeroCtaForeground,
            secondary = StarGold,
            background = CinemaBackground,
            onBackground = TextPrimary,
            surface = CinemaSurface,
            onSurface = TextPrimary,
            surfaceVariant = CinemaSurfaceElevated,
            onSurfaceVariant = TextSecondary,
            outline = ObsidianGlassBorder,
            error = DangerRed
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildLauncherTypography(uiScale),
        content = content
    )
}
