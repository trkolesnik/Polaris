package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private data class AppArt(val image: ImageBitmap, val color: Color)

/** Фон в духе Apple TV: цвет и крупная картинка выбранного приложения поверх обоев. */
@Composable
fun FocusedAppBackdrop(
    packageName: String,
    loadArt: suspend (String) -> ImageBitmap?,
    animate: Boolean
) {
    val art by produceState<AppArt?>(initialValue = null, key1 = packageName) {
        // При быстром пролистывании пультом не грузим каждую картинку
        delay(180)
        value = loadArt(packageName)?.let { AppArt(it, averageColor(it)) }
    }

    Crossfade(
        targetState = art,
        animationSpec = tween(if (animate) 350 else 0),
        label = "appBackdrop"
    ) { current ->
        if (current != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to current.color.copy(alpha = 0.92f),
                            0.55f to current.color.copy(alpha = 0.60f),
                            1f to Color(0xF20B0F17)
                        )
                    )
            ) {
                Image(
                    bitmap = current.image,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 90.dp, end = 56.dp)
                        .fillMaxWidth(0.34f)
                        .clip(RoundedCornerShape(28.dp))
                )
            }
        }
    }
}

// Средний цвет непрозрачных пикселей, притемнённый, чтобы белый текст читался
private fun averageColor(image: ImageBitmap): Color {
    val small = Bitmap.createScaledBitmap(image.asAndroidBitmap(), 16, 16, true)
    var r = 0L
    var g = 0L
    var b = 0L
    var count = 0
    for (x in 0 until small.width) {
        for (y in 0 until small.height) {
            val pixel = small.getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) > 128) {
                r += android.graphics.Color.red(pixel)
                g += android.graphics.Color.green(pixel)
                b += android.graphics.Color.blue(pixel)
                count++
            }
        }
    }
    if (count == 0) return Color(0xFF1B2230)
    val k = 0.6f / (255f * count)
    return Color(r * k, g * k, b * k)
}
