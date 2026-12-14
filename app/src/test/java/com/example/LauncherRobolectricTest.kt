package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AnimationLevel
import com.example.data.model.AppearanceTheme
import com.example.data.model.UiScalePreset
import com.example.data.model.WallpaperScaleMode
import com.example.data.repository.InstalledAppsRepository
import com.example.data.repository.LauncherPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h720dp-land")
class LauncherRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun manifest_registers_as_home_and_leanback_launcher() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homeMatches = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        assertTrue(
            "MainActivity should resolve CATEGORY_HOME",
            homeMatches.any { it.activityInfo.packageName == context.packageName }
        )

        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val leanbackMatches = pm.queryIntentActivities(leanbackIntent, 0)
        assertTrue(
            "MainActivity should resolve CATEGORY_LEANBACK_LAUNCHER",
            leanbackMatches.any { it.activityInfo.packageName == context.packageName }
        )
    }

    @Test
    fun home_tabs_navigate_across_apps_wallpapers_and_settings() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_clock").assertIsDisplayed()

        // Navigate to Apps
        composeTestRule.onNodeWithTag("tab_apps").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("apps_screen").assertIsDisplayed()

        // Navigate to Wallpapers
        composeTestRule.onNodeWithTag("tab_wallpapers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wallpapers_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wallpaper_preview_card").assertIsDisplayed()

        // Navigate to Settings
        composeTestRule.onNodeWithTag("tab_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        // Navigate back to Home
        composeTestRule.onNodeWithTag("tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen_list").assertIsDisplayed()
    }

    @Test
    fun preferences_persist_wallpaper_appearance_and_app_order() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherPreferencesRepository(context)

        repo.updateLauncherTitle("Cinema TV")
        repo.setBuiltInWallpaper(
            wallpaperId = "aurora_fjord",
            scaleMode = WallpaperScaleMode.FIT,
            dimAmount = 0.6f,
            blurRadius = 8f
        )
        repo.updateAppearance(
            theme = AppearanceTheme.MIDNIGHT_BLUE,
            uiScale = UiScalePreset.LARGE,
            animation = AnimationLevel.REDUCED
        )
        repo.setFavorites(listOf("com.example.video", "com.example.music"))
        repo.setHiddenPackages(setOf("com.example.bloat"))

        val saved = repo.settingsFlow.first()
        assertEquals("Cinema TV", saved.launcherTitle)
        assertEquals("aurora_fjord", saved.wallpaperId)
        assertEquals(WallpaperScaleMode.FIT, saved.wallpaperScaleMode)
        assertEquals(0.6f, saved.wallpaperDimAmount, 0.01f)
        assertEquals(8f, saved.wallpaperBlurRadius, 0.01f)
        assertEquals(AppearanceTheme.MIDNIGHT_BLUE, saved.appearanceTheme)
        assertEquals(UiScalePreset.LARGE, saved.uiScalePreset)
        assertEquals(AnimationLevel.REDUCED, saved.animationLevel)
        assertEquals(listOf("com.example.video", "com.example.music"), saved.favoritePackages)
        assertTrue("com.example.bloat" in saved.hiddenPackages)
    }

    @Test
    fun installed_apps_repository_discovers_and_categorizes_apps() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = shadowOf(context.packageManager)

        val pkgInfo = PackageInfo().apply {
            packageName = "org.test.tvplayer"
            applicationInfo = ApplicationInfo().apply {
                packageName = "org.test.tvplayer"
                name = "Test TV Player"
            }
        }
        val resolveInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "org.test.tvplayer"
                name = "org.test.tvplayer.MainActivity"
                applicationInfo = pkgInfo.applicationInfo
                nonLocalizedLabel = "Test TV Player"
            }
        }

        val leanbackQuery = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        shadowPm.addResolveInfoForIntent(leanbackQuery, resolveInfo)

        val repo = InstalledAppsRepository(context)
        val apps = repo.loadInstalledApps()
        val found = apps.firstOrNull { it.packageName == "org.test.tvplayer" }
        assertTrue("Discovered TV app should be present", found != null)
        assertEquals("Test TV Player", found?.label)
    }
}
