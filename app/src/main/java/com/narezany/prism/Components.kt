package com.narezany.prism

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

const val GLASS_BACKDROP_KEY = "glass"

@Composable
fun StyleBackdrop(
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    when (style) {
        StylePreset.GLASS -> GlassBackdrop(palette, motion, modifier)
        StylePreset.NOTHING -> NothingDotGrid(palette, motion, modifier)
        StylePreset.MATERIAL -> Unit
    }
}

@Composable
fun StyleBackground(
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    wallpaper: WallpaperPreset = WallpaperPreset.STYLE,
    wallpaperUri: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxSize().background(palette.background)) {
        WallpaperLayer(wallpaper, wallpaperUri, style, palette, motion, Modifier.matchParentSize())
        content()
    }
}

private data class BlobSpec(
    val cx: Float,
    val cy: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float
)

/** Pre-renders the liquid blobs into two tiny bitmaps so each frame is just two textured layers. */
private fun buildGlassLayers(h: Float, dark: Boolean): Pair<ImageBitmap, ImageBitmap> {
    val w = 180
    val ht = 400
    val light = if (dark) 0.47f else 0.80f
    val layerOne = listOf(
        BlobSpec(0.18f, 0.16f, 0.92f, hslColor(h, 0.88f, if (dark) 0.46f else 0.78f), if (dark) 0.62f else 0.88f),
        BlobSpec(0.86f, 0.30f, 0.86f, hslColor(h + 58f, 0.85f, light), if (dark) 0.56f else 0.80f),
        BlobSpec(0.14f, 0.72f, 0.95f, hslColor(h - 55f, 0.88f, light), if (dark) 0.54f else 0.82f)
    )
    val layerTwo = listOf(
        BlobSpec(0.90f, 0.86f, 0.88f, hslColor(h + 120f, 0.82f, light), if (dark) 0.50f else 0.78f),
        BlobSpec(0.52f, 0.52f, 0.62f, if (dark) hslColor(h + 20f, 0.80f, 0.50f) else Color.White, if (dark) 0.22f else 0.50f)
    )

    fun render(blobs: List<BlobSpec>): ImageBitmap {
        val bitmap = android.graphics.Bitmap.createBitmap(w, ht, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        for (blob in blobs) {
            val argb = blob.color.toArgb()
            val r = android.graphics.Color.red(argb)
            val g = android.graphics.Color.green(argb)
            val b = android.graphics.Color.blue(argb)
            val a = (blob.alpha.coerceIn(0f, 1f) * 255f).toInt()
            val center = android.graphics.Color.argb(a, r, g, b)
            val mid = android.graphics.Color.argb((a * 0.45f).toInt(), r, g, b)
            val cx = blob.cx * w
            val cy = blob.cy * ht
            val radius = blob.radius * w
            paint.shader = android.graphics.RadialGradient(
                cx, cy, radius,
                intArrayOf(center, mid, android.graphics.Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius, paint)
        }
        return bitmap.asImageBitmap()
    }

    return render(layerOne) to render(layerTwo)
}

@Composable
fun GlassBackdrop(palette: PrismColors, motion: MotionLevel, modifier: Modifier = Modifier) {
    val dark = palette.dark
    val h = palette.accentHue
    val layers = remember(palette.style, h, dark) { buildGlassLayers(h, dark) }
    val base = remember(palette.style, h, dark) {
        listOf(
            if (dark) hslColor(h, 0.55f, 0.075f) else hslColor(h, 0.62f, 0.955f),
            if (dark) hslColor(h + 40f, 0.55f, 0.055f) else hslColor(h + 45f, 0.70f, 0.935f),
            if (dark) hslColor(h - 35f, 0.55f, 0.07f) else hslColor(h - 35f, 0.72f, 0.945f)
        )
    }
    val transition = rememberInfiniteTransition(label = "glass-backdrop")
    val period = if (motion == MotionLevel.SUBTLE) 30000 else 19000
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(period, easing = LinearEasing), RepeatMode.Restart),
        label = "glass-phase"
    )
    val amplitude = when (motion) {
        MotionLevel.FULL -> 1f
        MotionLevel.SUBTLE -> 0.45f
        MotionLevel.OFF -> 0f
    }
    Box(modifier.background(Brush.verticalGradient(base))) {
        Image(
            bitmap = layers.first,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val phase = if (motion == MotionLevel.OFF) 0.2f else phaseState.value
                    val angle = phase * 2f * PI.toFloat()
                    scaleX = 1.38f + 0.10f * sin(angle + 0.6f) * amplitude
                    scaleY = 1.38f + 0.10f * cos(angle * 1.1f) * amplitude
                    translationX = cos(angle) * size.width * 0.11f * amplitude
                    translationY = sin(angle * 1.3f) * size.height * 0.05f * amplitude
                    rotationZ = sin(angle * 0.9f) * 8f * amplitude
                }
        )
        Image(
            bitmap = layers.second,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val phase = if (motion == MotionLevel.OFF) 0.2f else phaseState.value
                    val angle = phase * 2f * PI.toFloat()
                    scaleX = 1.34f + 0.12f * cos(angle * 1.2f + 0.4f) * amplitude
                    scaleY = 1.34f + 0.12f * sin(angle * 0.8f + 1.2f) * amplitude
                    translationX = -sin(angle * 1.1f) * size.width * 0.13f * amplitude
                    translationY = -cos(angle * 0.8f + 0.7f) * size.height * 0.06f * amplitude
                    rotationZ = -cos(angle) * 12f * amplitude
                }
        )
    }
}

@Composable
fun NothingDotGrid(palette: PrismColors, motion: MotionLevel, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val spacingPx = with(density) { 20.dp.toPx() }
    val tilePx = spacingPx.roundToInt().coerceAtLeast(1)
    val baseRadiusPx = with(density) { 1.05.dp.toPx() }
    val tileBrush = remember(palette.dark, palette.onBackground, tilePx, baseRadiusPx) {
        val bitmap = android.graphics.Bitmap.createBitmap(tilePx, tilePx, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val argb = palette.onBackground.copy(alpha = if (palette.dark) 0.11f else 0.09f).toArgb()
        paint.color = argb
        canvas.drawCircle(tilePx / 2f, tilePx / 2f, baseRadiusPx, paint)
        ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
    val transition = rememberInfiniteTransition(label = "nothing-grid")
    val blinkState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Reverse),
        label = "grid-blink"
    )
    Canvas(modifier) {
        val pulse = if (motion == MotionLevel.OFF) 0.45f else blinkState.value
        val step = tilePx.toFloat()
        drawRect(brush = tileBrush)
        val cols = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        val specialColor = palette.accent.copy(alpha = 0.18f + 0.22f * pulse)
        val specialRadius = baseRadiusPx * (1.25f + 0.35f * pulse)
        for (iy in 0 until rows) {
            for (ix in 0 until cols) {
                if ((ix * 3 + iy * 5) % 11 == 0) {
                    drawCircle(
                        color = specialColor,
                        radius = specialRadius,
                        center = Offset(ix * step + step / 2f, iy * step + step / 2f)
                    )
                }
            }
        }
    }
}

@Composable
fun StyleCard(
    style: StylePreset,
    palette: PrismColors,
    modifier: Modifier = Modifier,
    shape: Shape = settingsCardShape(style),
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = when (style) {
        StylePreset.MATERIAL -> modifier
            .shadow(1.dp, shape, clip = false)
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.outline.copy(alpha = 0.38f), shape)
        StylePreset.GLASS -> modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = palette.accent.copy(alpha = 0.22f),
                spotColor = palette.accent.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (palette.dark) {
                        listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.055f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.22f))
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.dark) 0.52f else 0.92f),
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = if (palette.dark) 0.30f else 0.55f)
                    )
                ),
                shape = shape
            )
        StylePreset.NOTHING -> modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.onBackground.copy(alpha = if (palette.dark) 0.28f else 0.18f), shape)
    }
    Column(modifier = cardModifier.padding(contentPadding), content = content)
}

@Composable
fun StyleIconButton(
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    size: Dp,
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    redDot: Boolean = false,
    content: @Composable (Color) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring(style, motion),
        label = "icon-press"
    )
    val scale = when (style) {
        StylePreset.GLASS -> 1f - 0.14f * press
        StylePreset.MATERIAL -> 1f - 0.10f * press
        StylePreset.NOTHING -> 1f - 0.08f * press
    }
    val iconColor = tint ?: when (style) {
        StylePreset.MATERIAL -> palette.muted
        else -> palette.onBackground
    }
    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val shape = CircleShape
    val indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null

    val decorated = when (style) {
        StylePreset.MATERIAL -> modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = 1.5.dp.toPx()
                this.shape = shape
                clip = true
            }
            .background(palette.surface)
            .border(1.dp, palette.outline.copy(alpha = 0.35f), shape)
        StylePreset.GLASS -> modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = 5.dp.toPx()
                this.shape = shape
                clip = true
                ambientShadowColor = palette.accent.copy(alpha = 0.34f)
                spotShadowColor = palette.accent.copy(alpha = 0.34f)
            }
            .background(
                Brush.verticalGradient(
                    if (palette.dark) {
                        listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.22f))
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (palette.dark) 0.55f else 0.95f),
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = if (palette.dark) 0.32f else 0.60f)
                    )
                ),
                shape = shape
            )
        StylePreset.NOTHING -> modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.shape = shape
                clip = true
            }
            .background(palette.keyFunc)
            .border(1.dp, palette.onBackground.copy(alpha = if (palette.dark) 0.28f else 0.20f), shape)
    }

    Box(
        modifier = decorated
            .clickable(interactionSource = interaction, indication = indication) {
                if (style == StylePreset.NOTHING && motion != MotionLevel.OFF) {
                    scope.launch {
                        pulse.snapTo(0f)
                        pulse.animateTo(1f, tween(scaledDuration(420, motion)))
                    }
                }
                onClick()
            }
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            StylePreset.GLASS -> {
                Canvas(Modifier.matchParentSize()) {
                    val r = kotlin.math.min(this.size.width, this.size.height)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (palette.dark) 0.30f else 0.55f), Color.Transparent),
                            center = Offset(r * 0.30f, r * 0.20f),
                            radius = r * 0.72f
                        ),
                        radius = r * 0.72f,
                        center = Offset(r * 0.30f, r * 0.20f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(r * 0.78f, r * 0.88f),
                            radius = r * 0.55f
                        ),
                        radius = r * 0.55f,
                        center = Offset(r * 0.78f, r * 0.88f)
                    )
                }
            }
            StylePreset.NOTHING -> {
                val p = pulse.value
                if (p > 0f && p < 1f) {
                    Canvas(Modifier.matchParentSize()) {
                        val minDim = kotlin.math.min(this.size.width, this.size.height)
                        drawCircle(
                            color = palette.accent.copy(alpha = (1f - p) * 0.85f),
                            radius = minDim * (0.34f + 0.20f * p),
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx() * (1f - p) + 0.6f)
                        )
                    }
                }
            }
            StylePreset.MATERIAL -> Unit
        }
        content(iconColor)
        if (style == StylePreset.NOTHING && redDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-size * 0.10f), y = size * 0.12f)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
        }
    }
}

@Composable
fun SectionTitle(text: String, style: StylePreset, palette: PrismColors, modifier: Modifier = Modifier) {
    val titleColor = when (style) {
        StylePreset.MATERIAL -> palette.accent
        StylePreset.GLASS -> palette.onBackground
        StylePreset.NOTHING -> palette.onBackground
    }
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (style == StylePreset.NOTHING) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(1.dp)).background(palette.accent))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (style == StylePreset.NOTHING) text.uppercase() else text,
            color = titleColor,
            fontFamily = familyFor(style),
            fontWeight = if (style == StylePreset.NOTHING) FontWeight.Bold else FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 13.sp else 16.sp,
            letterSpacing = if (style == StylePreset.NOTHING) 1.1.sp else 0.sp
        )
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String?,
    style: StylePreset,
    palette: PrismColors,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = palette.onBackground,
                fontFamily = familyFor(style),
                fontWeight = FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 15.sp else 15.5.sp
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
        trailing()
    }
}

@Composable
fun PrismSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    description: String
) {
    val interaction = remember { MutableInteractionSource() }
    val thumbX by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = uiSpring(style, motion),
        label = "switch-thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.accent else palette.surfaceHigh,
        animationSpec = tween(scaledDuration(200, motion)),
        label = "switch-track"
    )
    val trackShape = if (style == StylePreset.NOTHING) RoundedCornerShape(7.dp) else RoundedCornerShape(50)
    val thumbShape = if (style == StylePreset.NOTHING) RoundedCornerShape(3.dp) else CircleShape
    val borderColor = if (checked) palette.accent else palette.outline.copy(alpha = 0.75f)
    val thumbColor = if (checked) palette.onAccent else palette.muted
    val indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null

    Box(
        modifier = Modifier
            .size(52.dp, 40.dp)
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch,
                interactionSource = interaction,
                indication = indication
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(trackShape)
                .background(trackColor)
                .border(1.dp, borderColor, trackShape)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbX)
                    .size(22.dp)
                    .clip(thumbShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    val containerShape = if (style == StylePreset.NOTHING) RoundedCornerShape(4.dp) else RoundedCornerShape(50)
    val segmentShape = if (style == StylePreset.NOTHING) RoundedCornerShape(2.dp) else RoundedCornerShape(50)
    val containerBg = when (style) {
        StylePreset.MATERIAL -> palette.surfaceHigh
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.08f else 0.28f)
        StylePreset.NOTHING -> Color.Transparent
    }
    val borderColor = when (style) {
        StylePreset.MATERIAL -> palette.outline.copy(alpha = 0.40f)
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.28f else 0.65f)
        StylePreset.NOTHING -> palette.onBackground.copy(alpha = 0.25f)
    }
    val indicatorBg = when (style) {
        StylePreset.MATERIAL -> palette.accent
        StylePreset.GLASS -> if (palette.dark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.80f)
        StylePreset.NOTHING -> palette.onBackground
    }
    val selectedText = when (style) {
        StylePreset.MATERIAL -> palette.onAccent
        StylePreset.GLASS -> if (palette.dark) Color.White else palette.onBackground
        StylePreset.NOTHING -> palette.background
    }
    val unselectedText = if (style == StylePreset.NOTHING) palette.muted else palette.onBackground.copy(alpha = 0.70f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(containerShape)
            .background(containerBg)
            .border(1.dp, borderColor, containerShape)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = (maxWidth - 6.dp) / count
        val targetOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = uiSpring(style, motion),
            label = "segment-offset"
        )
        Box(
            Modifier
                .offset(x = 3.dp + targetOffset, y = 3.dp)
                .width(segmentWidth)
                .height(maxHeight - 6.dp)
                .clip(segmentShape)
                .background(indicatorBg)
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) selectedText else unselectedText,
                    animationSpec = tween(scaledDuration(180, motion)),
                    label = "segment-text"
                )
                val interaction = remember(index) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interaction,
                            indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
                        ) { onSelect(index) }
                        .semantics {
                            role = Role.Tab
                            contentDescription = label
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontFamily = familyFor(style),
                        fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Bold,
                        fontSize = if (style == StylePreset.NOTHING) 12.5.sp else 13.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
