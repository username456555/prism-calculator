package com.narezany.prism

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val ManropeFamily = FontFamily(
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold)
)

val DotoFamily = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
    Font(R.font.doto_black, FontWeight.Black)
)

fun familyFor(style: StylePreset): FontFamily =
    if (style == StylePreset.NOTHING) DotoFamily else ManropeFamily

fun hslColor(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    return Color.hsl(h, saturation.coerceIn(0f, 1f), lightness.coerceIn(0f, 1f))
}

fun colorHue(color: Color): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv[0]
}

@Immutable
data class PrismColors(
    val style: StylePreset,
    val dark: Boolean,
    val accentHue: Float,
    val background: Color,
    val onBackground: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val keyDigit: Color,
    val keyDigitText: Color,
    val keyFunc: Color,
    val keyFuncText: Color,
    val keyOp: Color,
    val keyOpText: Color,
    val keyEqualStart: Color,
    val keyEqualEnd: Color,
    val keyEqualText: Color,
    val keyMemory: Color,
    val keyMemoryText: Color,
    val keyBorder: Color
)

fun buildPalette(style: StylePreset, accentColor: Color, dark: Boolean, dynamicHue: Float? = null): PrismColors {
    val hue = dynamicHue ?: colorHue(accentColor)
    return when (style) {
        StylePreset.MATERIAL -> materialPalette(hue, dark)
        StylePreset.GLASS -> glassPalette(hue, dark)
        StylePreset.NOTHING -> nothingPalette(dark)
    }
}

private fun materialPalette(h: Float, dark: Boolean): PrismColors {
    return if (!dark) {
        val accent = hslColor(h, 0.70f, 0.45f)
        val onBg = hslColor(h, 0.28f, 0.11f)
        val surface = hslColor(h, 0.42f, 0.993f)
        val soft = hslColor(h, 0.62f, 0.91f)
        val onSoft = hslColor(h, 0.55f, 0.27f)
        PrismColors(
            style = StylePreset.MATERIAL,
            dark = false,
            accentHue = h,
            background = hslColor(h, 0.42f, 0.962f),
            onBackground = onBg,
            muted = hslColor(h, 0.14f, 0.43f),
            accent = accent,
            onAccent = Color.White,
            accentSoft = soft,
            onAccentSoft = onSoft,
            surface = surface,
            surfaceHigh = hslColor(h, 0.30f, 0.925f),
            outline = hslColor(h, 0.18f, 0.80f),
            keyDigit = hslColor(h, 0.30f, 0.942f),
            keyDigitText = onBg,
            keyFunc = soft,
            keyFuncText = onSoft,
            keyOp = hslColor(h, 0.26f, 0.895f),
            keyOpText = hslColor(h, 0.50f, 0.25f),
            keyEqualStart = accent,
            keyEqualEnd = hslColor(h + 14f, 0.72f, 0.37f),
            keyEqualText = Color.White,
            keyMemory = hslColor(h, 0.28f, 0.915f).copy(alpha = 0.72f),
            keyMemoryText = hslColor(h, 0.14f, 0.42f),
            keyBorder = Color.Transparent
        )
    } else {
        val accent = hslColor(h, 0.72f, 0.70f)
        val onBg = hslColor(h, 0.12f, 0.93f)
        val soft = hslColor(h, 0.30f, 0.21f)
        val onSoft = hslColor(h, 0.58f, 0.88f)
        PrismColors(
            style = StylePreset.MATERIAL,
            dark = true,
            accentHue = h,
            background = hslColor(h, 0.22f, 0.068f),
            onBackground = onBg,
            muted = hslColor(h, 0.10f, 0.64f),
            accent = accent,
            onAccent = hslColor(h, 0.60f, 0.12f),
            accentSoft = soft,
            onAccentSoft = onSoft,
            surface = hslColor(h, 0.18f, 0.104f),
            surfaceHigh = hslColor(h, 0.16f, 0.15f),
            outline = hslColor(h, 0.12f, 0.27f),
            keyDigit = hslColor(h, 0.18f, 0.145f),
            keyDigitText = onBg,
            keyFunc = soft,
            keyFuncText = onSoft,
            keyOp = hslColor(h, 0.24f, 0.205f),
            keyOpText = hslColor(h, 0.38f, 0.90f),
            keyEqualStart = accent,
            keyEqualEnd = hslColor(h + 14f, 0.70f, 0.60f),
            keyEqualText = hslColor(h, 0.60f, 0.12f),
            keyMemory = hslColor(h, 0.18f, 0.13f).copy(alpha = 0.72f),
            keyMemoryText = hslColor(h, 0.10f, 0.66f),
            keyBorder = Color.Transparent
        )
    }
}

private fun glassPalette(h: Float, dark: Boolean): PrismColors {
    return if (!dark) {
        val accentText = hslColor(h, 0.80f, 0.36f)
        PrismColors(
            style = StylePreset.GLASS,
            dark = false,
            accentHue = h,
            background = hslColor(h, 0.55f, 0.95f),
            onBackground = hslColor(h, 0.55f, 0.10f),
            muted = hslColor(h, 0.25f, 0.40f),
            accent = hslColor(h, 0.86f, 0.48f),
            onAccent = Color.White,
            accentSoft = hslColor(h + 40f, 0.82f, 0.62f),
            onAccentSoft = accentText,
            surface = Color.White.copy(alpha = 0.34f),
            surfaceHigh = Color.White.copy(alpha = 0.52f),
            outline = Color.White.copy(alpha = 0.74f),
            keyDigit = Color.White.copy(alpha = 0.34f),
            keyDigitText = hslColor(h, 0.55f, 0.10f),
            keyFunc = Color.White.copy(alpha = 0.40f),
            keyFuncText = accentText,
            keyOp = hslColor(h, 0.86f, 0.48f).copy(alpha = 0.16f),
            keyOpText = accentText,
            keyEqualStart = hslColor(h, 0.86f, 0.55f),
            keyEqualEnd = hslColor(h + 45f, 0.82f, 0.56f),
            keyEqualText = Color.White,
            keyMemory = Color.White.copy(alpha = 0.24f),
            keyMemoryText = hslColor(h, 0.25f, 0.38f),
            keyBorder = Color.White.copy(alpha = 0.82f)
        )
    } else {
        val accentText = hslColor(h, 0.86f, 0.72f)
        PrismColors(
            style = StylePreset.GLASS,
            dark = true,
            accentHue = h,
            background = hslColor(h, 0.55f, 0.07f),
            onBackground = hslColor(h, 0.50f, 0.96f),
            muted = hslColor(h, 0.25f, 0.70f),
            accent = hslColor(h, 0.86f, 0.68f),
            onAccent = hslColor(h, 0.70f, 0.08f),
            accentSoft = hslColor(h + 40f, 0.82f, 0.62f),
            onAccentSoft = accentText,
            surface = Color.White.copy(alpha = 0.10f),
            surfaceHigh = Color.White.copy(alpha = 0.16f),
            outline = Color.White.copy(alpha = 0.28f),
            keyDigit = Color.White.copy(alpha = 0.10f),
            keyDigitText = hslColor(h, 0.50f, 0.96f),
            keyFunc = Color.White.copy(alpha = 0.10f),
            keyFuncText = accentText,
            keyOp = hslColor(h, 0.86f, 0.68f).copy(alpha = 0.22f),
            keyOpText = accentText,
            keyEqualStart = hslColor(h, 0.86f, 0.58f),
            keyEqualEnd = hslColor(h + 45f, 0.82f, 0.52f),
            keyEqualText = Color.White,
            keyMemory = Color.White.copy(alpha = 0.06f),
            keyMemoryText = hslColor(h, 0.25f, 0.72f),
            keyBorder = Color.White.copy(alpha = 0.40f)
        )
    }
}

private fun nothingPalette(dark: Boolean): PrismColors {
    return if (!dark) {
        val ink = Color(0xFF0A0A0A)
        val accent = Color(0xFFD7191C)
        PrismColors(
            style = StylePreset.NOTHING,
            dark = false,
            accentHue = 4f,
            background = Color(0xFFF3F3EF),
            onBackground = ink,
            muted = Color(0xFF6E6E6A),
            accent = accent,
            onAccent = Color.White,
            accentSoft = Color(0xFFFFE6E4),
            onAccentSoft = Color(0xFFB31316),
            surface = Color(0xFFE7E7E2),
            surfaceHigh = Color(0xFFDCDCD6),
            outline = Color(0xFFC4C4BE),
            keyDigit = Color(0xFFE7E7E2),
            keyDigitText = ink,
            keyFunc = Color.Transparent,
            keyFuncText = ink,
            keyOp = ink,
            keyOpText = Color(0xFFF5F5F2),
            keyEqualStart = accent,
            keyEqualEnd = accent,
            keyEqualText = Color.White,
            keyMemory = Color.Transparent,
            keyMemoryText = Color(0xFF6E6E6A),
            keyBorder = ink.copy(alpha = 0.20f)
        )
    } else {
        val ink = Color(0xFFF1F1ED)
        val accent = Color(0xFFFF2D30)
        PrismColors(
            style = StylePreset.NOTHING,
            dark = true,
            accentHue = 4f,
            background = Color(0xFF060606),
            onBackground = ink,
            muted = Color(0xFF8C8C87),
            accent = accent,
            onAccent = Color.White,
            accentSoft = Color(0xFF3A1113),
            onAccentSoft = Color(0xFFFF9A9C),
            surface = Color(0xFF111111),
            surfaceHigh = Color(0xFF191919),
            outline = Color(0xFF2C2C2C),
            keyDigit = Color(0xFF161616),
            keyDigitText = ink,
            keyFunc = Color.Transparent,
            keyFuncText = ink,
            keyOp = ink,
            keyOpText = Color(0xFF080808),
            keyEqualStart = accent,
            keyEqualEnd = accent,
            keyEqualText = Color.White,
            keyMemory = Color.Transparent,
            keyMemoryText = Color(0xFF8C8C87),
            keyBorder = Color.White.copy(alpha = 0.16f)
        )
    }
}

fun keyShape(style: StylePreset, shape: ButtonShapeOption): Shape = when (style) {
    StylePreset.MATERIAL -> when (shape) {
        ButtonShapeOption.CIRCLE -> RoundedCornerShape(percent = 50)
        ButtonShapeOption.SOFT -> RoundedCornerShape(percent = 30)
        ButtonShapeOption.SQUARE -> RoundedCornerShape(percent = 20)
    }
    StylePreset.GLASS -> when (shape) {
        ButtonShapeOption.CIRCLE -> RoundedCornerShape(percent = 50)
        ButtonShapeOption.SOFT -> RoundedCornerShape(percent = 36)
        ButtonShapeOption.SQUARE -> RoundedCornerShape(percent = 26)
    }
    StylePreset.NOTHING -> when (shape) {
        ButtonShapeOption.CIRCLE -> RoundedCornerShape(percent = 50)
        ButtonShapeOption.SOFT -> RoundedCornerShape(percent = 34)
        ButtonShapeOption.SQUARE -> RoundedCornerShape(percent = 24)
    }
}

fun settingsCardShape(style: StylePreset): Shape = when (style) {
    StylePreset.MATERIAL -> RoundedCornerShape(24.dp)
    StylePreset.GLASS -> RoundedCornerShape(28.dp)
    StylePreset.NOTHING -> RoundedCornerShape(3.dp)
}

fun buttonShape(style: StylePreset): Shape = when (style) {
    StylePreset.MATERIAL -> RoundedCornerShape(50)
    StylePreset.GLASS -> RoundedCornerShape(50)
    StylePreset.NOTHING -> RoundedCornerShape(3.dp)
}

fun <T> pressSpring(style: StylePreset, motion: MotionLevel): AnimationSpec<T> = when {
    motion == MotionLevel.OFF -> snap()
    style == StylePreset.MATERIAL -> spring(dampingRatio = 0.60f, stiffness = 620f)
    style == StylePreset.GLASS -> spring(dampingRatio = 0.34f, stiffness = 400f)
    else -> spring(dampingRatio = 1f, stiffness = 1500f)
}

fun <T> uiSpring(style: StylePreset, motion: MotionLevel): AnimationSpec<T> = when {
    motion == MotionLevel.OFF -> snap()
    style == StylePreset.MATERIAL -> spring(dampingRatio = 0.72f, stiffness = 520f)
    style == StylePreset.GLASS -> spring(dampingRatio = 0.50f, stiffness = 340f)
    else -> spring(dampingRatio = 1f, stiffness = 1400f)
}

fun motionFactor(motion: MotionLevel): Float = when (motion) {
    MotionLevel.FULL -> 1f
    MotionLevel.SUBTLE -> 1.5f
    MotionLevel.OFF -> 0f
}

fun scaledDuration(ms: Int, motion: MotionLevel): Int {
    if (motion == MotionLevel.OFF) return 0
    return (ms * motionFactor(motion)).toInt().coerceAtLeast(1)
}

fun headerAppearance(style: StylePreset): Boolean = style != StylePreset.GLASS

fun schemeFor(p: PrismColors): ColorScheme {
    val base = if (p.dark) darkColorScheme() else lightColorScheme()
    val opaqueSurface = if (p.style == StylePreset.GLASS) {
        if (p.dark) hslColor(p.accentHue, 0.30f, 0.10f) else Color(0xFFF2F5FF)
    } else p.surface
    val opaqueSurfaceHigh = if (p.style == StylePreset.GLASS) {
        if (p.dark) hslColor(p.accentHue, 0.28f, 0.15f) else Color(0xFFE5EBFA)
    } else p.surfaceHigh
    return base.copy(
        primary = p.accent,
        onPrimary = p.onAccent,
        primaryContainer = p.accentSoft,
        onPrimaryContainer = p.onAccentSoft,
        secondary = p.accent,
        onSecondary = p.onAccent,
        secondaryContainer = opaqueSurfaceHigh,
        onSecondaryContainer = p.onBackground,
        tertiary = p.keyEqualEnd,
        onTertiary = p.keyEqualText,
        background = p.background,
        onBackground = p.onBackground,
        surface = opaqueSurface,
        onSurface = p.onBackground,
        surfaceVariant = opaqueSurfaceHigh,
        onSurfaceVariant = p.muted,
        outline = p.outline,
        outlineVariant = p.outline.copy(alpha = 0.45f),
        surfaceContainerLowest = p.background,
        surfaceContainerLow = opaqueSurface,
        surfaceContainer = opaqueSurface,
        surfaceContainerHigh = opaqueSurfaceHigh,
        surfaceContainerHighest = opaqueSurfaceHigh
    )
}

fun textOn(background: Color): Color = if (background.luminance() > 0.55f) Color(0xFF0A0A0A) else Color.White

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

fun tweenSpec(ms: Int, motion: MotionLevel): AnimationSpec<Float> = tween(durationMillis = scaledDuration(ms, motion))
