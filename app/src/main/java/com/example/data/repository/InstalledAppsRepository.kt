package com.example.data.repository

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.example.data.model.AppCategory
import com.example.data.model.DeviceCapabilities
import com.example.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    // Предустановленные приложения, которые нужны пользователю и не прячутся вместе с системными
    private val visibleSystemApps = setOf(
        "com.google.android.youtube.tv",
        "com.google.android.youtube",
        "com.google.android.youtube.tvmusic",
        "com.netflix.ninja",
        "com.amazon.amazonvideo.livingroom",
        "ru.kinopoisk.tv",
        "com.android.vending"
    )

    private val capabilities: DeviceCapabilities by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(512)
        val isLowRam = (am?.isLowRamDevice == true) || totalMb <= 2200
        DeviceCapabilities(
            isLowRamDevice = isLowRam,
            totalRamMb = totalMb,
            supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isLowRam
        )
    }

    private val iconCache: LruCache<String, ImageBitmap> by lazy {
        val maxEntries = if (capabilities.isLowRamDevice) 28 else 72
        LruCache<String, ImageBitmap>(maxEntries)
    }

    fun getDeviceCapabilities(): DeviceCapabilities = capabilities

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val selfPkg = context.packageName
        val appMap = linkedMapOf<String, InstalledApp>()

        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackResolved = queryActivitiesCompat(leanbackIntent)
        val standardResolved = queryActivitiesCompat(launcherIntent)

        for (info in leanbackResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPkg) continue
            appMap.putIfAbsent(pkg, info.toInstalledApp(isLeanback = true))
        }

        for (info in standardResolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPkg) continue
            appMap.putIfAbsent(pkg, info.toInstalledApp(isLeanback = false))
        }

        appMap.values
            .filter { !it.isSystemApp || it.packageName in visibleSystemApps }
            .sortedWith(compareByDescending<InstalledApp> { it.isLeanback }.thenBy { it.label.lowercase() })
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(packageName)?.let { return@withContext it }
        try {
            val drawable = runCatching {
                packageManager.getApplicationBanner(packageName)
            }.getOrNull() ?: packageManager.getApplicationIcon(packageName)

            val isBanner = drawable.intrinsicWidth > drawable.intrinsicHeight * 1.3f
            // Баннер растягивается на всю карточку, ему нужно больше пикселей, чем иконке
            val maxSize = when {
                isBanner -> if (capabilities.isLowRamDevice) 240 else 320
                else -> if (capabilities.isLowRamDevice) 128 else 192
            }
            val bitmap = drawableToBoundedBitmap(drawable, maxSize)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(packageName, imageBitmap)
            imageBitmap
        } catch (_: Exception) {
            null
        }
    }

    fun clearIconCache() {
        iconCache.evictAll()
    }

    fun launchApp(app: InstalledApp): Boolean {
        return try {
            val leanbackIntent = packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
            val launchIntent = leanbackIntent
                ?: packageManager.getLaunchIntentForPackage(app.packageName)
                ?: Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(app.packageName, app.activityName)
                }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun uninstallApp(packageName: String): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (_: Exception) {
        // На некоторых приставках нет экрана удаления: откроем сведения, там есть кнопка «Удалить»
        openSystemAppInfo(packageName)
    }

    /** Закрывает фоновые процессы других приложений. Возвращает, сколько МБ освободилось. */
    fun freeMemory(): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        fun available(): Long = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem
        val before = available()
        packageManager.getInstalledApplications(0)
            .filter { it.packageName != context.packageName }
            .forEach { runCatching { am.killBackgroundProcesses(it.packageName) } }
        Thread.sleep(400)
        return ((available() - before) / (1024 * 1024)).toInt().coerceAtLeast(0)
    }

    fun openSystemAppInfo(packageName: String): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemSettings(): Boolean = runCatching {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    fun openDefaultHomeSettings(): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(packageManager) != null) {
                    context.startActivity(intent)
                    return true
                }
            } catch (_: Exception) {
                // Try next settings intent
            }
        }
        return false
    }

    private fun queryActivitiesCompat(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
    }

    private fun ResolveInfo.toInstalledApp(isLeanback: Boolean): InstalledApp {
        val activityInfo = this.activityInfo
        val appInfo = activityInfo.applicationInfo
        val pkg = activityInfo.packageName
        val label = loadLabel(packageManager)?.toString()?.trim().orEmpty().ifEmpty { pkg }
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val category = classifyApp(pkg, label, appInfo, isSystem)
        val colorArgb = computeCardAccent(pkg, category)
        return InstalledApp(
            packageName = pkg,
            activityName = activityInfo.name,
            label = label,
            category = category,
            isSystemApp = isSystem,
            isLeanback = isLeanback,
            accentColorArgb = colorArgb
        )
    }

    private fun classifyApp(
        packageName: String,
        label: String,
        appInfo: ApplicationInfo,
        isSystem: Boolean
    ): AppCategory {
        val pkgLower = packageName.lowercase()
        val labelLower = label.lowercase()

        @Suppress("DEPRECATION")
        val isLegacyGame = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        if (isLegacyGame || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo.category == ApplicationInfo.CATEGORY_GAME)) {
            return AppCategory.GAMES
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (appInfo.category == ApplicationInfo.CATEGORY_VIDEO || appInfo.category == ApplicationInfo.CATEGORY_AUDIO)
        ) {
            return AppCategory.MEDIA
        }

        val mediaKeywords = listOf(
            "youtube", "netflix", "plex", "kodi", "vlc", "spotify", "twitch", "video",
            "tv", "kino", "ivi", "okko", "wink", "megogo", "kinopoisk", "music", "player", "iptv", "prime"
        )
        if (mediaKeywords.any { pkgLower.contains(it) || labelLower.contains(it) }) {
            return AppCategory.MEDIA
        }

        val gameKeywords = listOf("game", "play.games", "retroarch", "steam", "arcade", "minecraft", "chess")
        if (gameKeywords.any { pkgLower.contains(it) || labelLower.contains(it) }) {
            return AppCategory.GAMES
        }

        return if (isSystem) AppCategory.SYSTEM else AppCategory.TOOLS
    }

    private fun computeCardAccent(packageName: String, category: AppCategory): Long {
        val palette = when (category) {
            AppCategory.MEDIA -> listOf(0xFF152036, 0xFF56181D, 0xFF124642, 0xFF1B3A70, 0xFF3E1F47)
            AppCategory.GAMES -> listOf(0xFF311B54, 0xFF5A2E14, 0xFF13483A, 0xFF4F1733)
            AppCategory.TOOLS -> listOf(0xFF1B2B44, 0xFF283548, 0xFF1E3A3A, 0xFF3A2D1A)
            AppCategory.SYSTEM -> listOf(0xFF1C2331, 0xFF242B3D, 0xFF19283B)
            AppCategory.ALL -> listOf(0xFF1B2230)
        }
        val index = (packageName.hashCode() and 0x7FFFFFFF) % palette.size
        return Color(palette[index]).toArgb().toLong() and 0xFFFFFFFFL
    }

    private fun drawableToBoundedBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxSizePx && src.height <= maxSizePx) {
                return src
            }
            val scale = minOf(maxSizePx.toFloat() / src.width, maxSizePx.toFloat() / src.height)
            val targetW = (src.width * scale).toInt().coerceAtLeast(1)
            val targetH = (src.height * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(src, targetW, targetH, true)
        }

        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
        val scale = minOf(1f, minOf(maxSizePx.toFloat() / intrinsicW, maxSizePx.toFloat() / intrinsicH))
        val targetW = (intrinsicW * scale).toInt().coerceAtLeast(1)
        val targetH = (intrinsicH * scale).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
