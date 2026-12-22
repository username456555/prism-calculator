package com.narezany.prism

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Draws the chosen wallpaper (preset, custom photo or the style's own backdrop) behind the app. */
@Composable
fun WallpaperLayer(
    wallpaper: WallpaperPreset,
    wallpaperUri: String?,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    when (wallpaper) {
        WallpaperPreset.STYLE -> StyleBackdrop(style, palette, motion, modifier)
        WallpaperPreset.CUSTOM -> {
            val bitmap = rememberWallpaperBitmap(wallpaperUri)
            if (bitmap != null) {
                CustomWallpaper(bitmap, style, palette, motion, modifier)
            } else {
                StyleBackdrop(style, palette, motion, modifier)
            }
        }
        else -> PresetWallpaper(wallpaper, style, palette, motion, modifier)
    }
}

@Composable
private fun CustomWallpaper(
    bitmap: ImageBitmap,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    val scrim = wallpaperScrim(style, palette.dark)
    Box(modifier) {
        if (motion == MotionLevel.OFF) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.05f
                    scaleY = 1.05f
                }
            )
        } else {
            val transition = rememberInfiniteTransition(label = "custom-wallpaper")
            val phaseState = transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(if (motion == MotionLevel.SUBTLE) 42000 else 28000, easing = LinearEasing),
                    RepeatMode.Reverse
                ),
                label = "custom-wallpaper-phase"
            )
            val amplitude = if (motion == MotionLevel.SUBTLE) 0.45f else 1f
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val angle = phaseState.value * PI.toFloat()
                        scaleX = 1.07f + 0.035f * sin(angle) * amplitude
                        scaleY = 1.07f + 0.035f * cos(angle * 0.8f) * amplitude
                        translationX = cos(angle * 0.9f) * size.width * 0.018f * amplitude
                        translationY = sin(angle * 0.7f) * size.height * 0.012f * amplitude
                    }
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(scrim.first, scrim.second)))
        )
    }
}

@Composable
private fun PresetWallpaper(
    preset: WallpaperPreset,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(preset, palette.dark) { buildPresetBitmap(preset, palette.dark) }
    if (bitmap == null) {
        StyleBackdrop(style, palette, motion, modifier)
        return
    }
    val scrim = wallpaperScrim(style, palette.dark)
    Box(modifier) {
        if (motion == MotionLevel.OFF) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.06f
                    scaleY = 1.06f
                }
            )
        } else {
            val transition = rememberInfiniteTransition(label = "preset-wallpaper")
            val phaseState = transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(if (motion == MotionLevel.SUBTLE) 36000 else 24000, easing = LinearEasing),
                    RepeatMode.Restart
                ),
                label = "preset-wallpaper-phase"
            )
            val amplitude = when (motion) {
                MotionLevel.FULL -> 1f
                MotionLevel.SUBTLE -> 0.45f
                MotionLevel.OFF -> 0f
            }
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val angle = phaseState.value * 2f * PI.toFloat()
                        scaleX = 1.12f + 0.035f * sin(angle) * amplitude
                        scaleY = 1.12f + 0.035f * cos(angle * 0.8f) * amplitude
                        translationX = cos(angle) * size.width * 0.026f * amplitude
                        translationY = sin(angle * 1.1f) * size.height * 0.016f * amplitude
                    }
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(scrim.first, scrim.second)))
        )
    }
}

private fun wallpaperScrim(style: StylePreset, dark: Boolean): Pair<Color, Color> {
    val base = if (dark) Color.Black else Color.White
    return if (style == StylePreset.GLASS) {
        if (dark) base.copy(alpha = 0.26f) to base.copy(alpha = 0.44f)
        else base.copy(alpha = 0.20f) to base.copy(alpha = 0.34f)
    } else {
        if (dark) base.copy(alpha = 0.46f) to base.copy(alpha = 0.64f)
        else base.copy(alpha = 0.48f) to base.copy(alpha = 0.66f)
    }
}

@Composable
fun rememberWallpaperBitmap(uri: String?): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, uri) {
        value = if (uri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) { loadWallpaperBitmap(context, uri) }
        }
    }
    return bitmap
}

private fun loadWallpaperBitmap(context: Context, uriString: String): ImageBitmap? {
    return try {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val maxDim = 1440
                val largest = maxOf(w, h)
                if (largest > maxDim) {
                    val scale = maxDim.toFloat() / largest
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
            bitmap.asImageBitmap()
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 1440) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
        }
    } catch (_: Throwable) {
        null
    }
}

/** Pre-renders a preset wallpaper into a small bitmap so the live background is just one textured layer. */
private fun buildPresetBitmap(preset: WallpaperPreset, dark: Boolean): ImageBitmap? {
    if (preset == WallpaperPreset.STYLE || preset == WallpaperPreset.CUSTOM) return null
    val w = 270
    val h = 600
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val wf = w.toFloat()
    val hf = h.toFloat()

    fun argb(color: Color, alpha: Float = 1f): Int {
        val c = color.toArgb()
        return android.graphics.Color.argb(
            (alpha.coerceIn(0f, 1f) * 255f).toInt(),
            android.graphics.Color.red(c),
            android.graphics.Color.green(c),
            android.graphics.Color.blue(c)
        )
    }

    fun fillVertical(vararg stops: Pair<Float, Color>) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, hf,
            IntArray(stops.size) { argb(stops[it].second) },
            FloatArray(stops.size) { stops[it].first },
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, wf, hf, paint)
        paint.shader = null
    }

    fun blob(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
        paint.shader = RadialGradient(
            cx * wf, cy * hf, radius * wf,
            intArrayOf(argb(color, alpha), argb(color, alpha * 0.45f), argb(color, 0f)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx * wf, cy * hf, radius * wf, paint)
        paint.shader = null
    }

    fun wave(baseY: Float, amplitude: Float, frequency: Float, phase: Float, color: Color, alpha: Float) {
        val path = Path()
        path.moveTo(0f, hf)
        var x = 0f
        val step = 6f
        while (x <= wf + step) {
            val y = baseY * hf + sin(x / wf * frequency * 2f * PI.toFloat() + phase) * amplitude * hf
            path.lineTo(x, y)
            x += step
        }
        path.lineTo(wf, hf)
        path.close()
        paint.shader = null
        paint.color = argb(color, alpha)
        canvas.drawPath(path, paint)
    }

    when (preset) {
        WallpaperPreset.AURORA -> {
            if (dark) {
                fillVertical(
                    0f to Color(0xFF06101C),
                    0.5f to Color(0xFF0A1B2B),
                    1f to Color(0xFF070F1A)
                )
                blob(0.12f, 0.16f, 0.95f, Color(0xFF19D6A3), 0.62f)
                blob(0.90f, 0.32f, 0.88f, Color(0xFF8A5CFF), 0.55f)
                blob(0.34f, 0.86f, 0.95f, Color(0xFF2AA7FF), 0.48f)
                blob(0.68f, 0.58f, 0.55f, Color(0xFF3AF0C8), 0.24f)
            } else {
                fillVertical(
                    0f to Color(0xFFE7F7FF),
                    0.5f to Color(0xFFEAF0FF),
                    1f to Color(0xFFF9F0FF)
                )
                blob(0.12f, 0.16f, 0.95f, Color(0xFF7BE8C8), 0.70f)
                blob(0.90f, 0.32f, 0.88f, Color(0xFFB79CFF), 0.66f)
                blob(0.34f, 0.86f, 0.95f, Color(0xFF8BCBFF), 0.60f)
                blob(0.68f, 0.58f, 0.55f, Color.White, 0.50f)
            }
        }
        WallpaperPreset.SUNSET -> {
            if (dark) {
                fillVertical(
                    0f to Color(0xFF241040),
                    0.34f to Color(0xFF6E2468),
                    0.62f to Color(0xFFD14C5A),
                    0.82f to Color(0xFFF3944E),
                    1f to Color(0xFF3A1430)
                )
                blob(0.68f, 0.47f, 0.55f, Color(0xFFFFD27A), 0.55f)
                paint.shader = RadialGradient(
                    0.68f * wf, 0.47f * hf, 0.15f * wf,
                    intArrayOf(argb(Color(0xFFFFF3C4)), argb(Color(0xFFFFC15C)), argb(Color(0xFFFF8A4C), 0f)),
                    floatArrayOf(0f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(0.68f * wf, 0.47f * hf, 0.15f * wf, paint)
                paint.shader = null
            } else {
                fillVertical(
                    0f to Color(0xFF9AD0FF),
                    0.38f to Color(0xFFFFB7C5),
                    0.66f to Color(0xFFFFC078),
                    1f to Color(0xFFFFE4B8)
                )
                blob(0.68f, 0.48f, 0.60f, Color(0xFFFFF6D0), 0.70f)
                paint.shader = RadialGradient(
                    0.68f * wf, 0.48f * hf, 0.14f * wf,
                    intArrayOf(argb(Color(0xFFFFFBEA)), argb(Color(0xFFFFD27A)), argb(Color(0xFFFFB25B), 0f)),
                    floatArrayOf(0f, 0.75f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(0.68f * wf, 0.48f * hf, 0.14f * wf, paint)
                paint.shader = null
            }
            // Far and near mountain silhouettes.
            val far = Path().apply {
                moveTo(0f, hf)
                lineTo(0f, 0.72f * hf)
                lineTo(0.16f * wf, 0.64f * hf)
                lineTo(0.30f * wf, 0.71f * hf)
                lineTo(0.46f * wf, 0.61f * hf)
                lineTo(0.62f * wf, 0.70f * hf)
                lineTo(0.80f * wf, 0.63f * hf)
                lineTo(wf, 0.71f * hf)
                lineTo(wf, hf)
                close()
            }
            paint.color = if (dark) argb(Color(0xFF3B1438), 0.86f) else argb(Color(0xFFB26A8C), 0.55f)
            canvas.drawPath(far, paint)
            val near = Path().apply {
                moveTo(0f, hf)
                lineTo(0f, 0.82f * hf)
                lineTo(0.20f * wf, 0.74f * hf)
                lineTo(0.38f * wf, 0.82f * hf)
                lineTo(0.56f * wf, 0.75f * hf)
                lineTo(0.78f * wf, 0.84f * hf)
                lineTo(wf, 0.77f * hf)
                lineTo(wf, hf)
                close()
            }
            paint.color = if (dark) argb(Color(0xFF190B24), 0.92f) else argb(Color(0xFF6E3F6B), 0.62f)
            canvas.drawPath(near, paint)
        }
        WallpaperPreset.OCEAN -> {
            if (dark) {
                fillVertical(
                    0f to Color(0xFF041C3A),
                    0.38f to Color(0xFF0A4B75),
                    0.72f to Color(0xFF0C7E8C),
                    1f to Color(0xFF05263F)
                )
                blob(0.74f, 0.16f, 0.62f, Color(0xFF58D7FF), 0.40f)
                wave(0.52f, 0.035f, 1.1f, 0.4f, Color(0xFF0B5E8E), 0.75f)
                wave(0.62f, 0.045f, 0.9f, 2.1f, Color(0xFF0E7FA0), 0.75f)
                wave(0.73f, 0.040f, 1.3f, 4.0f, Color(0xFF0A5578), 0.82f)
                wave(0.84f, 0.050f, 1.0f, 1.2f, Color(0xFF063A5C), 0.90f)
            } else {
                fillVertical(
                    0f to Color(0xFFD6F4FF),
                    0.42f to Color(0xFFA6E4F7),
                    0.74f to Color(0xFF7CD2E8),
                    1f to Color(0xFFE9FAFF)
                )
                blob(0.74f, 0.16f, 0.62f, Color.White, 0.65f)
                wave(0.52f, 0.035f, 1.1f, 0.4f, Color(0xFF6CC3E0), 0.62f)
                wave(0.62f, 0.045f, 0.9f, 2.1f, Color(0xFF4FB1D4), 0.62f)
                wave(0.73f, 0.040f, 1.3f, 4.0f, Color(0xFF8AD8EC), 0.68f)
                wave(0.84f, 0.050f, 1.0f, 1.2f, Color(0xFF3D9CC4), 0.70f)
            }
        }
        WallpaperPreset.NEON -> {
            if (dark) {
                fillVertical(
                    0f to Color(0xFF090515),
                    0.55f to Color(0xFF150B2A),
                    1f to Color(0xFF07040F)
                )
                blob(0.16f, 0.20f, 0.80f, Color(0xFF00E5FF), 0.42f)
                blob(0.88f, 0.28f, 0.80f, Color(0xFFFF2BD6), 0.42f)
                blob(0.50f, 0.80f, 0.95f, Color(0xFF7B4DFF), 0.42f)
            } else {
                fillVertical(
                    0f to Color(0xFFF2EAFF),
                    0.55f to Color(0xFFE9E6FF),
                    1f to Color(0xFFFDEBFF)
                )
                blob(0.16f, 0.20f, 0.80f, Color(0xFF4DE8FF), 0.50f)
                blob(0.88f, 0.28f, 0.80f, Color(0xFFFF7BE4), 0.50f)
                blob(0.50f, 0.80f, 0.95f, Color(0xFFA78BFF), 0.48f)
            }
            val horizon = 0.56f * hf
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f
            // Horizon glow line.
            paint.color = if (dark) argb(Color(0xFF00E5FF), 0.55f) else argb(Color(0xFF6C63FF), 0.45f)
            canvas.drawLine(0f, horizon, wf, horizon, paint)
            // Perspective verticals.
            for (i in -6..6) {
                val bottomX = 0.5f * wf + i * 0.16f * wf
                paint.color = if (dark) argb(Color(0xFFFF2BD6), 0.34f) else argb(Color(0xFF8B5CF6), 0.30f)
                canvas.drawLine(0.5f * wf, horizon, bottomX, hf, paint)
            }
            // Perspective horizontals getting closer to the horizon.
            for (i in 1..9) {
                val t = i / 9f
                val y = horizon + (hf - horizon) * t * t
                paint.color = if (dark) argb(Color(0xFF00E5FF), 0.16f + 0.22f * t) else argb(Color(0xFF6C63FF), 0.14f + 0.20f * t)
                canvas.drawLine(0f, y, wf, y, paint)
            }
            paint.style = Paint.Style.FILL
        }
        else -> return null
    }
    return bitmap.asImageBitmap()
}
