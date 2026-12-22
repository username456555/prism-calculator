package com.narezany.prism

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    settings: CalcSettings,
    palette: PrismColors,
    onSettingsChange: (CalcSettings) -> Unit,
    onBack: () -> Unit,
    onFeedback: () -> Unit
) {
    val style = settings.style
    val motion = settings.motion
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Throwable) {
            }
            onFeedback()
            onSettingsChange(settings.copy(wallpaper = WallpaperPreset.CUSTOM, wallpaperUri = uri.toString()))
        }
    }
    val pickPhoto: () -> Unit = { photoPicker.launch(arrayOf("image/*")) }

    StyleBackground(style, palette, motion, settings.wallpaper, settings.wallpaperUri) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            SettingsHeader(style, palette, motion, onBack, onFeedback)
            Spacer(Modifier.height(8.dp))

            SectionTitle("Стиль", style, palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StylePreset.entries.forEach { preset ->
                    StyleChoiceCard(
                        preset = preset,
                        selected = settings.style == preset,
                        settings = settings,
                        currentPalette = palette,
                        onSelect = {
                            onFeedback()
                            onSettingsChange(settings.copy(style = preset))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle("Оформление", style, palette)
            StyleCard(style, palette) {
                Text(
                    text = "Тема",
                    color = palette.onBackground,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (style == StylePreset.NOTHING) 15.sp else 15.5.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Применяется сразу и сохраняется",
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp
                )
                Spacer(Modifier.height(12.dp))
                SegmentedControl(
                    options = ThemeMode.entries.map { it.title },
                    selectedIndex = settings.themeMode.ordinal,
                    onSelect = { index ->
                        onFeedback()
                        onSettingsChange(settings.copy(themeMode = ThemeMode.entries[index]))
                    },
                    style = style,
                    palette = palette,
                    motion = motion
                )
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle(if (style == StylePreset.GLASS) "Акцент стекла" else "Акцент", style, palette)
            if (style == StylePreset.NOTHING) {
                NothingAccentCard(style, palette)
            } else {
                AccentCard(settings, palette, motion, onSettingsChange, onFeedback)
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle("Форма кнопок", style, palette)
            StyleCard(style, palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ButtonShapeOption.entries.forEach { option ->
                        ShapeChoice(
                            option = option,
                            selected = settings.shape == option,
                            style = style,
                            palette = palette,
                            motion = motion,
                            onSelect = {
                                onFeedback()
                                onSettingsChange(settings.copy(shape = option))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Форма всех клавиш: от памяти до равно.",
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp
                )
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle("Обои", style, palette)
            StyleCard(style, palette) {
                Text(
                    text = "Фон приложения",
                    color = palette.onBackground,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (style == StylePreset.NOTHING) 15.sp else 15.5.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Пресеты или своё фото из галереи. Стиль клавиш остаётся прежним.",
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(12.dp))
                WallpaperPreset.entries.toList().chunked(3).forEachIndexed { rowIndex, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { preset ->
                            WallpaperChoice(
                                preset = preset,
                                selected = settings.wallpaper == preset,
                                settings = settings,
                                palette = palette,
                                style = style,
                                motion = motion,
                                onClick = {
                                    if (preset == WallpaperPreset.CUSTOM && settings.wallpaperUri == null) {
                                        pickPhoto()
                                    } else {
                                        onFeedback()
                                        onSettingsChange(settings.copy(wallpaper = preset))
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (rowIndex == 0) Spacer(Modifier.height(8.dp))
                }
                if (settings.wallpaper == WallpaperPreset.CUSTOM) {
                    Spacer(Modifier.height(12.dp))
                    PillButton(
                        text = if (settings.wallpaperUri == null) "Выбрать фото" else "Выбрать другое фото",
                        style = style,
                        palette = palette,
                        motion = motion,
                        onClick = pickPhoto
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Фото хранится только на устройстве и не отправляется в сеть.",
                        color = palette.muted,
                        fontFamily = familyFor(style),
                        fontWeight = FontWeight.Medium,
                        fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle("Появление", style, palette)
            StyleCard(style, palette) {
                Text(
                    text = "Анимация клавиш",
                    color = palette.onBackground,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (style == StylePreset.NOTHING) 15.sp else 15.5.sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Как клавиши появляются при запуске и возврате из настроек.",
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(12.dp))
                EntranceStyle.entries.toList().chunked(3).forEachIndexed { rowIndex, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { option ->
                            EntranceChoice(
                                option = option,
                                selected = settings.entrance == option,
                                style = style,
                                palette = palette,
                                motion = motion,
                                onSelect = {
                                    onFeedback()
                                    onSettingsChange(settings.copy(entrance = option))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (rowIndex == 0) Spacer(Modifier.height(8.dp))
                }
                if (settings.entrance != EntranceStyle.NONE) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Скорость",
                        color = palette.onBackground,
                        fontFamily = familyFor(style),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (style == StylePreset.NOTHING) 14.sp else 14.5.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    SegmentedControl(
                        options = EntranceSpeed.entries.map { it.title },
                        selectedIndex = settings.entranceSpeed.ordinal,
                        onSelect = { index ->
                            onFeedback()
                            onSettingsChange(settings.copy(entranceSpeed = EntranceSpeed.entries[index]))
                        },
                        style = style,
                        palette = palette,
                        motion = motion
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (motion == MotionLevel.OFF) {
                        "Сейчас движение выключено — анимации появления не проигрываются."
                    } else {
                        "«Стиль» повторяет фирменное появление выбранного оформления."
                    },
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle("Поведение", style, palette)
            StyleCard(style, palette) {
                SettingsRow(
                    title = "Разделитель разрядов",
                    subtitle = "12 345 678 вместо 12345678",
                    style = style,
                    palette = palette
                ) {
                    PrismSwitch(
                        checked = settings.grouping,
                        onCheckedChange = {
                            onFeedback()
                            onSettingsChange(settings.copy(grouping = it))
                        },
                        style = style,
                        palette = palette,
                        motion = motion,
                        description = "Разделитель разрядов"
                    )
                }
                StyleDivider(style, palette, Modifier.padding(vertical = 2.dp))
                SettingsRow(
                    title = "Вибрация",
                    subtitle = "Короткий отклик при нажатии клавиш",
                    style = style,
                    palette = palette
                ) {
                    PrismSwitch(
                        checked = settings.haptics,
                        onCheckedChange = {
                            onFeedback()
                            onSettingsChange(settings.copy(haptics = it))
                        },
                        style = style,
                        palette = palette,
                        motion = motion,
                        description = "Вибрация"
                    )
                }
                StyleDivider(style, palette, Modifier.padding(vertical = 2.dp))
                SettingsRow(
                    title = "Звук нажатий",
                    subtitle = "Мягкий щелчок при вводе",
                    style = style,
                    palette = palette
                ) {
                    PrismSwitch(
                        checked = settings.sound,
                        onCheckedChange = {
                            onFeedback()
                            onSettingsChange(settings.copy(sound = it))
                        },
                        style = style,
                        palette = palette,
                        motion = motion,
                        description = "Звук нажатий"
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            SectionTitle("Движение", style, palette)
            StyleCard(style, palette) {
                SegmentedControl(
                    options = MotionLevel.entries.map { it.title },
                    selectedIndex = settings.motion.ordinal,
                    onSelect = { index ->
                        onFeedback()
                        onSettingsChange(settings.copy(motion = MotionLevel.entries[index]))
                    },
                    style = style,
                    palette = palette,
                    motion = motion
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (motion) {
                        MotionLevel.FULL -> "Максимум движения: пружины, волны и живые переходы в выбранном стиле."
                        MotionLevel.SUBTLE -> "Те же эффекты, но медленнее и мягче."
                        MotionLevel.OFF -> "Без анимаций: мгновенные переключения и статичный фон."
                    },
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.height(22.dp))

            ResetButton(style, palette, motion) {
                onFeedback()
                onSettingsChange(CalcSettings())
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Сброс не стирает историю и память калькулятора.",
                color = palette.muted,
                fontFamily = familyFor(style),
                fontWeight = FontWeight.Medium,
                fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = "PRISM 1.0 · ОФЛАЙН-КАЛЬКУЛЯТОР\nMATERIAL 3 · LIQUID GLASS · NOTHING OS",
                color = palette.muted.copy(alpha = 0.75f),
                fontFamily = if (style == StylePreset.NOTHING) DotoFamily else ManropeFamily,
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Bold,
                fontSize = 10.5.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 0.8.sp else 0.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SettingsHeader(
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onBack: () -> Unit,
    onFeedback: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StyleIconButton(
            style = style,
            palette = palette,
            motion = motion,
            size = 40.dp,
            onClick = {
                onFeedback()
                onBack()
            },
            description = "Назад",
            tint = if (style == StylePreset.MATERIAL) palette.onBackground.copy(alpha = 0.80f) else null
        ) { tint ->
            Icon(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (style == StylePreset.NOTHING) "НАСТРОЙКИ" else "Настройки",
                color = palette.onBackground,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 24.sp else 26.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 1.0.sp else (-0.4).sp,
                maxLines = 1
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = if (style == StylePreset.NOTHING) "PRISM // CUSTOMIZE" else "Кастомизация Prism",
                color = palette.muted,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 13.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 0.9.sp else 0.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StyleDivider(style: StylePreset, palette: PrismColors, modifier: Modifier = Modifier) {
    if (style == StylePreset.NOTHING) {
        Canvas(modifier.fillMaxWidth().height(6.dp)) {
            val step = 6.dp.toPx()
            val radius = 0.8.dp.toPx()
            var x = radius
            while (x < size.width) {
                drawCircle(
                    color = palette.onBackground.copy(alpha = 0.24f),
                    radius = radius,
                    center = Offset(x, size.height / 2f)
                )
                x += step
            }
        }
    } else {
        Box(
            modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    if (style == StylePreset.GLASS) Color.White.copy(alpha = if (palette.dark) 0.16f else 0.40f)
                    else palette.outline.copy(alpha = 0.50f)
                )
        )
    }
}

@Composable
private fun StyleChoiceCard(
    preset: StylePreset,
    selected: Boolean,
    settings: CalcSettings,
    currentPalette: PrismColors,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = settings.motion
    val dark = currentPalette.dark
    val preview = remember(preset, settings.accentId, dark) {
        buildPalette(preset, accentById(settings.accentId).color, dark)
    }
    val shape = when (preset) {
        StylePreset.MATERIAL -> RoundedCornerShape(24.dp)
        StylePreset.GLASS -> RoundedCornerShape(26.dp)
        StylePreset.NOTHING -> RoundedCornerShape(3.dp)
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring(settings.style, motion),
        label = "style-press"
    )
    val scale = 1f - 0.05f * press
    val borderColor by animateColorAsState(
        targetValue = if (selected) currentPalette.accent else currentPalette.outline.copy(alpha = 0.50f),
        animationSpec = tween(scaledDuration(220, motion)),
        label = "style-border"
    )
    val titleColor = preview.onBackground
    val subtitleColor = preview.muted

    Box(modifier = modifier.height(138.dp)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .then(
                    when (preset) {
                        StylePreset.MATERIAL -> Modifier.background(preview.surface)
                        StylePreset.GLASS -> Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    hslColor(preview.accentHue, 0.62f, if (dark) 0.17f else 0.90f),
                                    hslColor(preview.accentHue + 50f, 0.60f, if (dark) 0.11f else 0.85f)
                                )
                            )
                        )
                        StylePreset.NOTHING -> Modifier.background(preview.surface)
                    }
                )
                .border(if (selected) 2.dp else 1.dp, borderColor, shape)
                .selectable(
                    selected = selected,
                    onClick = onSelect,
                    role = Role.RadioButton,
                    interactionSource = interaction,
                    indication = if (settings.style == StylePreset.MATERIAL) LocalIndication.current else null
                )
                .semantics { contentDescription = preset.title }
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(if (preset == StylePreset.NOTHING) RoundedCornerShape(2.dp) else RoundedCornerShape(16.dp))
            ) {
                when (preset) {
                    StylePreset.MATERIAL -> MaterialPreview(preview, motion, Modifier.matchParentSize())
                    StylePreset.GLASS -> GlassPreview(preview, motion, Modifier.matchParentSize())
                    StylePreset.NOTHING -> NothingPreview(preview, motion, Modifier.matchParentSize())
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = preset.title,
                color = titleColor,
                fontFamily = familyFor(preset),
                fontWeight = if (preset == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                fontSize = if (preset == StylePreset.NOTHING) 12.sp else 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Text(
                text = preset.subtitle,
                color = subtitleColor,
                fontFamily = familyFor(preset),
                fontWeight = if (preset == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (preset == StylePreset.NOTHING) 9.5.sp else 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(currentPalette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = currentPalette.onAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun MaterialPreview(p: PrismColors, motion: MotionLevel, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "material-preview")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "material-bob"
    )
    val v = if (motion == MotionLevel.OFF) 0.45f else bob
    Box(modifier.background(p.background)) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = 9.dp, y = 9.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(p.accentSoft.copy(alpha = 0.65f + 0.35f * v))
        )
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = 29.dp + (3f * v).dp, y = 18.dp)
                .width(20.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(p.accent.copy(alpha = 0.85f))
        )
        Text(
            text = "42",
            modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 9.dp, vertical = 5.dp),
            color = p.onBackground,
            fontFamily = ManropeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp
        )
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(19.dp).clip(CircleShape).background(p.keyDigit).border(1.dp, p.keyBorder, CircleShape))
            Box(Modifier.size(19.dp).clip(CircleShape).background(p.keyOp))
            Box(
                Modifier
                    .size(23.dp)
                    .graphicsLayer {
                        val s = 0.90f + 0.10f * v
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(p.keyEqualStart, p.keyEqualEnd)))
            )
        }
    }
}

@Composable
private fun GlassPreview(p: PrismColors, motion: MotionLevel, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "glass-preview")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glass-bob"
    )
    val v = if (motion == MotionLevel.OFF) 0.5f else bob
    Box(modifier) {
        GlassBackdrop(p, motion, Modifier.matchParentSize())
        Text(
            text = "42",
            modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 9.dp, vertical = 5.dp),
            color = p.onBackground,
            fontFamily = ManropeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp
        )
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassOrbPreview(p, 21.dp, 0.94f + 0.06f * v)
            GlassOrbPreview(p, 21.dp, 1.0f - 0.06f * v)
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .graphicsLayer {
                        val s = 0.92f + 0.08f * v
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(
                        elevation = 7.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = p.accent.copy(alpha = 0.55f),
                        spotColor = p.accent.copy(alpha = 0.55f)
                    )
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(p.keyEqualStart, p.keyEqualEnd)))
                    .border(1.dp, Color.White.copy(alpha = 0.60f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.width(9.dp).height(1.8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.95f)))
                    Box(Modifier.width(9.dp).height(1.8.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.95f)))
                }
            }
        }
    }
}

@Composable
private fun GlassOrbPreview(p: PrismColors, orbSize: Dp, scale: Float) {
    Box(
        modifier = Modifier
            .size(orbSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = p.accent.copy(alpha = 0.40f),
                spotColor = p.accent.copy(alpha = 0.40f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (p.dark) {
                        listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.07f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.28f))
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.65f))
                ),
                shape = CircleShape
            )
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.60f), Color.Transparent),
                    center = Offset(w * 0.30f, w * 0.20f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.30f, w * 0.20f)
            )
        }
    }
}

@Composable
private fun NothingPreview(p: PrismColors, motion: MotionLevel, modifier: Modifier = Modifier) {
    Box(modifier.background(p.background)) {
        NothingDotGrid(p, motion, Modifier.matchParentSize())
        Text(
            text = "42",
            modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 9.dp, vertical = 3.dp),
            color = p.onBackground,
            fontFamily = DotoFamily,
            fontWeight = FontWeight.Black,
            fontSize = 25.sp
        )
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(19.dp).clip(CircleShape).background(p.keyOp))
            Box(Modifier.size(19.dp).clip(CircleShape).border(1.2.dp, p.onBackground.copy(alpha = 0.28f), CircleShape))
            Box(
                modifier = Modifier.size(23.dp).clip(CircleShape).background(p.accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "=",
                    color = Color.White,
                    fontFamily = DotoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = 11.dp, y = 3.dp)
                .size(6.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(p.accent)
        )
    }
}

@Composable
private fun AccentCard(
    settings: CalcSettings,
    palette: PrismColors,
    motion: MotionLevel,
    onSettingsChange: (CalcSettings) -> Unit,
    onFeedback: () -> Unit
) {
    val style = settings.style
    val dynamicAvailable = style == StylePreset.MATERIAL && Build.VERSION.SDK_INT >= 31
    val dynamicOn = dynamicAvailable && settings.dynamicColor

    StyleCard(style, palette) {
        if (dynamicAvailable) {
            SettingsRow(
                title = "Material You",
                subtitle = "Цвета из обоев: палитра подстраивается под систему",
                style = style,
                palette = palette
            ) {
                PrismSwitch(
                    checked = settings.dynamicColor,
                    onCheckedChange = {
                        onFeedback()
                        onSettingsChange(settings.copy(dynamicColor = it))
                    },
                    style = style,
                    palette = palette,
                    motion = motion,
                    description = "Material You"
                )
            }
            Spacer(Modifier.height(4.dp))
            StyleDivider(style, palette, Modifier.padding(vertical = 4.dp))
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = if (style == StylePreset.GLASS) "Цвет стекла" else "Основной акцент",
            color = palette.onBackground,
            fontFamily = familyFor(style),
            fontWeight = FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 15.sp else 15.5.sp
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = if (style == StylePreset.GLASS) {
                "Оттенок бликов, кнопки равно и активных клавиш."
            } else {
                "Кнопка равно, активные клавиши и элементы управления."
            },
            color = palette.muted,
            fontFamily = familyFor(style),
            fontWeight = FontWeight.Medium,
            fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ACCENTS.forEach { accent ->
                val selected = settings.accentId == accent.id && !dynamicOn
                AccentSwatch(
                    accent = accent,
                    selected = selected,
                    enabled = !dynamicOn,
                    palette = palette,
                    style = style,
                    motion = motion,
                    onClick = {
                        onFeedback()
                        onSettingsChange(settings.copy(accentId = accent.id))
                    }
                )
            }
        }
        if (dynamicOn) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Material You включён: палитра берётся из обоев. Выключи переключатель, чтобы выбрать свой цвет.",
                color = palette.muted,
                fontFamily = familyFor(style),
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun NothingAccentCard(style: StylePreset, palette: PrismColors) {
    StyleCard(style, palette) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .border(2.dp, palette.onBackground.copy(alpha = 0.22f), CircleShape)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Фирменный красный",
                    color = palette.onBackground,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Nothing OS использует красный акцент, монохром и точечную сетку. Стиль не меняет палитру.",
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun AccentSwatch(
    accent: AccentOption,
    selected: Boolean,
    enabled: Boolean,
    palette: PrismColors,
    style: StylePreset,
    motion: MotionLevel,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring(style, motion),
        label = "swatch-press"
    )
    val scale = 1f - 0.08f * press
    val base = Modifier
        .size(44.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else 0.35f
        }
        .clip(CircleShape)
        .then(
            if (selected) Modifier.border(2.dp, palette.onBackground, CircleShape).padding(4.dp)
            else Modifier.padding(3.dp)
        )
        .clip(CircleShape)
        .background(accent.color)
        .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
        .clickable(
            interactionSource = interaction,
            indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null,
            enabled = enabled
        ) { onClick() }
        .semantics {
            contentDescription = "Акцент ${accent.title}"
            role = Role.RadioButton
        }
    Box(base, contentAlignment = Alignment.Center) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = textOn(accent.color),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ShapeChoice(
    option: ButtonShapeOption,
    selected: Boolean,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = if (style == StylePreset.NOTHING) RoundedCornerShape(3.dp) else RoundedCornerShape(18.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) {
            when (style) {
                StylePreset.MATERIAL -> palette.accentSoft
                StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.16f else 0.42f)
                StylePreset.NOTHING -> palette.accentSoft
            }
        } else Color.Transparent,
        animationSpec = tween(scaledDuration(200, motion)),
        label = "shape-bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.65f) else Color.Transparent,
        animationSpec = tween(scaledDuration(200, motion)),
        label = "shape-border"
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .height(88.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            )
            .semantics { contentDescription = option.title }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(keyShape(style, option))
                .background(if (selected) palette.accent else palette.surfaceHigh)
                .border(
                    width = 1.dp,
                    color = if (selected) palette.accent else palette.outline.copy(alpha = 0.85f),
                    shape = keyShape(style, option)
                )
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = option.title,
            color = if (selected) palette.onBackground else palette.muted,
            fontFamily = familyFor(style),
            fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WallpaperChoice(
    preset: WallpaperPreset,
    selected: Boolean,
    settings: CalcSettings,
    palette: PrismColors,
    style: StylePreset,
    motion: MotionLevel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = when (style) {
        StylePreset.MATERIAL -> RoundedCornerShape(16.dp)
        StylePreset.GLASS -> RoundedCornerShape(18.dp)
        StylePreset.NOTHING -> RoundedCornerShape(3.dp)
    }
    val previewShape = when (style) {
        StylePreset.NOTHING -> RoundedCornerShape(2.dp)
        else -> RoundedCornerShape(11.dp)
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring(style, motion),
        label = "wallpaper-press"
    )
    val scale = 1f - 0.05f * press
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accent else when (style) {
            StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.28f else 0.65f)
            StylePreset.NOTHING -> palette.onBackground.copy(alpha = 0.22f)
            else -> palette.outline.copy(alpha = 0.55f)
        },
        animationSpec = tween(scaledDuration(200, motion)),
        label = "wallpaper-border"
    )
    val cardBg = when (style) {
        StylePreset.MATERIAL -> palette.surfaceHigh
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.10f else 0.34f)
        StylePreset.NOTHING -> palette.surfaceHigh
    }
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(cardBg)
            .border(if (selected) 2.dp else 1.dp, borderColor, shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            )
            .semantics { contentDescription = "Обои ${preset.title}" }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(previewShape)
        ) {
            when (preset) {
                WallpaperPreset.STYLE -> StyleBackground(
                    style = style,
                    palette = palette,
                    motion = MotionLevel.OFF,
                    wallpaper = WallpaperPreset.STYLE,
                    wallpaperUri = null,
                    modifier = Modifier.matchParentSize()
                ) {}
                WallpaperPreset.CUSTOM -> {
                    val bitmap = rememberWallpaperBitmap(settings.wallpaperUri)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(palette.accentSoft, palette.accent.copy(alpha = 0.70f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = textOn(palette.accent),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                else -> WallpaperLayer(
                    wallpaper = preset,
                    wallpaperUri = null,
                    style = style,
                    palette = palette,
                    motion = MotionLevel.OFF,
                    modifier = Modifier.matchParentSize()
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = preset.title,
            color = if (selected) palette.onBackground else palette.onBackground.copy(alpha = 0.85f),
            fontFamily = familyFor(style),
            fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EntranceChoice(
    option: EntranceStyle,
    selected: Boolean,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = when (style) {
        StylePreset.MATERIAL -> RoundedCornerShape(14.dp)
        StylePreset.GLASS -> RoundedCornerShape(16.dp)
        StylePreset.NOTHING -> RoundedCornerShape(3.dp)
    }
    val bg by animateColorAsState(
        targetValue = if (selected) {
            when (style) {
                StylePreset.MATERIAL -> palette.accentSoft
                StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.20f else 0.46f)
                StylePreset.NOTHING -> palette.accentSoft
            }
        } else Color.Transparent,
        animationSpec = tween(scaledDuration(200, motion)),
        label = "entrance-bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.accent.copy(alpha = 0.75f) else when (style) {
            StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.20f else 0.50f)
            StylePreset.NOTHING -> palette.onBackground.copy(alpha = 0.20f)
            else -> palette.outline.copy(alpha = 0.55f)
        },
        animationSpec = tween(scaledDuration(200, motion)),
        label = "entrance-border"
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            )
            .semantics { contentDescription = "Появление: ${option.title}" },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.title,
            color = if (selected) palette.onBackground else palette.muted,
            fontFamily = familyFor(style),
            fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PillButton(
    text: String,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring(style, motion),
        label = "pill-press"
    )
    val scale = 1f - 0.04f * press
    val shape = buttonShape(style)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(palette.accent)
            .clickable(
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            ) { onClick() }
            .semantics {
                contentDescription = text
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = palette.onAccent,
            fontFamily = familyFor(style),
            fontWeight = FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 13.sp else 13.5.sp,
            letterSpacing = if (style == StylePreset.NOTHING) 0.6.sp else 0.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ResetButton(style: StylePreset, palette: PrismColors, motion: MotionLevel, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = pressSpring(style, motion),
        label = "reset-press"
    )
    val scale = 1f - 0.035f * press
    val shape = buttonShape(style)
    val bg = when (style) {
        StylePreset.MATERIAL -> palette.surface
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.10f else 0.34f)
        StylePreset.NOTHING -> Color.Transparent
    }
    val borderColor = when (style) {
        StylePreset.MATERIAL -> palette.outline.copy(alpha = 0.60f)
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.30f else 0.70f)
        StylePreset.NOTHING -> palette.onBackground.copy(alpha = 0.28f)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            ) { onClick() }
            .semantics {
                contentDescription = "Сбросить настройки"
                role = Role.Button
            }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = palette.onBackground,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (style == StylePreset.NOTHING) "СБРОСИТЬ НАСТРОЙКИ" else "Сбросить настройки",
                color = palette.onBackground,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.Bold else FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 13.5.sp else 14.5.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 0.8.sp else 0.sp
            )
        }
    }
}
