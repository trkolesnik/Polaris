package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed class WallpaperImportResult {
    data class Success(val filePath: String) : WallpaperImportResult()
    data class Error(val message: String) : WallpaperImportResult()
}

class WallpaperStorageManager(private val context: Context) {

    private val wallpaperDir: File
        get() = File(context.filesDir, "wallpapers").apply { mkdirs() }

    private val activeCustomFile: File
        get() = File(wallpaperDir, "custom_wallpaper.jpg")

    private val stagedPreviewFile: File
        get() = File(wallpaperDir, "preview_wallpaper.jpg")

    suspend fun stageWallpaperFromUri(uri: Uri, maxWidth: Int = 1920, maxHeight: Int = 1080): WallpaperImportResult =
        withContext(Dispatchers.IO) {
            try {
                val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
                if (mimeType.isNotBlank() &&
                    !mimeType.contains("jpeg") &&
                    !mimeType.contains("jpg") &&
                    !mimeType.contains("png") &&
                    !mimeType.contains("webp")
                ) {
                    return@withContext WallpaperImportResult.Error("Поддерживаются только изображения JPG, PNG и WebP")
                }

                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: return@withContext WallpaperImportResult.Error("Не удалось открыть выбранный файл")

                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                    return@withContext WallpaperImportResult.Error("Файл повреждён или не является изображением")
                }

                val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxWidth, maxHeight)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }

                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext WallpaperImportResult.Error("Не удалось декодировать изображение")

                val finalBitmap = scaleDownIfNeeded(decoded, maxWidth, maxHeight)
                if (finalBitmap !== decoded) {
                    decoded.recycle()
                }

                FileOutputStream(stagedPreviewFile).use { out ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                finalBitmap.recycle()

                WallpaperImportResult.Success(stagedPreviewFile.absolutePath)
            } catch (e: OutOfMemoryError) {
                WallpaperImportResult.Error("Изображение слишком велико для памяти устройства")
            } catch (e: Exception) {
                WallpaperImportResult.Error("Ошибка чтения файла: ${e.localizedMessage ?: "неизвестная ошибка"}")
            }
        }

    suspend fun commitStagedWallpaper(): String? = withContext(Dispatchers.IO) {
        if (!stagedPreviewFile.exists()) return@withContext null
        val target = File(wallpaperDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
        stagedPreviewFile.copyTo(target, overwrite = true)
        wallpaperDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("custom_wallpaper") && file.absolutePath != target.absolutePath) {
                file.delete()
            }
        }
        stagedPreviewFile.delete()
        target.absolutePath
    }

    suspend fun clearCustomWallpapers() = withContext(Dispatchers.IO) {
        activeCustomFile.delete()
        stagedPreviewFile.delete()
        wallpaperDir.listFiles()?.forEach { it.delete() }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxW: Int, maxH: Int): Bitmap {
        if (bitmap.width <= maxW && bitmap.height <= maxH) return bitmap
        val ratio = minOf(maxW.toFloat() / bitmap.width, maxH.toFloat() / bitmap.height)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
