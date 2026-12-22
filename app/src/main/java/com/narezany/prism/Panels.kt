package com.narezany.prism

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class UtilityPanel { HISTORY, UNITS, CURRENCY }

@Composable
fun UtilityOverlay(
    panel: UtilityPanel?,
    calcState: State<CalcState>,
    settings: CalcSettings,
    palette: PrismColors,
    onDismiss: () -> Unit,
    onClearHistory: () -> Unit,
    onPickHistory: (HistoryEntry) -> Unit,
    onFeedback: () -> Unit
) {
    val style = settings.style
    val motion = settings.motion
    val lastPanel = remember { mutableStateOf(UtilityPanel.HISTORY) }
    if (panel != null) lastPanel.value = panel
    val visible = panel != null
    val activePanel = lastPanel.value

    Box(Modifier.fillMaxSize().imePadding()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(scaledDuration(220, motion))),
            exit = fadeOut(tween(scaledDuration(160, motion))),
            modifier = Modifier.matchParentSize()
        ) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.dark) 0.55f else 0.30f))
                    .clickable(interactionSource = interaction, indication = null, onClick = onDismiss)
                    .semantics { contentDescription = "Закрыть панель" }
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = panelEnter(style, motion),
            exit = panelExit(style, motion),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        ) {
            PanelSurface(
                panel = activePanel,
                calcState = calcState,
                settings = settings,
                palette = palette,
                onDismiss = onDismiss,
                onClearHistory = onClearHistory,
                onPickHistory = onPickHistory,
                onFeedback = onFeedback
            )
        }
    }
}

private fun panelEnter(style: StylePreset, motion: MotionLevel): EnterTransition {
    if (motion == MotionLevel.OFF) return EnterTransition.None
    return when (style) {
        StylePreset.MATERIAL -> slideInVertically(
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
        ) { it } + fadeIn(tween(scaledDuration(180, motion)))
        StylePreset.GLASS -> slideInVertically(
            animationSpec = spring(dampingRatio = 0.66f, stiffness = 300f)
        ) { it } + fadeIn(tween(scaledDuration(220, motion)))
        StylePreset.NOTHING -> slideInVertically(
            animationSpec = tween(scaledDuration(230, motion), easing = FastOutLinearInEasing)
        ) { it } + fadeIn(tween(scaledDuration(100, motion)))
    }
}

private fun panelExit(style: StylePreset, motion: MotionLevel): ExitTransition {
    if (motion == MotionLevel.OFF) return ExitTransition.None
    val duration = scaledDuration(if (style == StylePreset.NOTHING) 170 else 220, motion)
    return slideOutVertically(
        animationSpec = tween(duration, easing = FastOutSlowInEasing)
    ) { it } + fadeOut(tween(scaledDuration(140, motion)))
}

@Composable
private fun PanelSurface(
    panel: UtilityPanel,
    calcState: State<CalcState>,
    settings: CalcSettings,
    palette: PrismColors,
    onDismiss: () -> Unit,
    onClearHistory: () -> Unit,
    onPickHistory: (HistoryEntry) -> Unit,
    onFeedback: () -> Unit
) {
    val calc = calcState.value
    val style = settings.style
    val motion = settings.motion
    val dark = palette.dark
    val shape = when (style) {
        StylePreset.MATERIAL -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        StylePreset.GLASS -> RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        StylePreset.NOTHING -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    }
    val heightFraction = when (style) {
        StylePreset.GLASS -> 0.87f
        else -> 0.84f
    }
    val title = when (panel) {
        UtilityPanel.HISTORY -> if (style == StylePreset.NOTHING) "ИСТОРИЯ" else "История"
        UtilityPanel.UNITS -> if (style == StylePreset.NOTHING) "КОНВЕРТЕР" else "Конвертер"
        UtilityPanel.CURRENCY -> if (style == StylePreset.NOTHING) "ВАЛЮТЫ" else "Валюты"
    }
    val subtitle = when (panel) {
        UtilityPanel.HISTORY -> "Нажми на запись, чтобы вставить результат"
        UtilityPanel.UNITS -> "Длина, масса, температура и данные"
        UtilityPanel.CURRENCY -> "Ориентировочные курсы · офлайн"
    }

    val container = when (style) {
        StylePreset.MATERIAL -> Modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .shadow(
                elevation = 22.dp,
                shape = shape,
                clip = false,
                ambientColor = palette.accent.copy(alpha = 0.16f),
                spotColor = palette.accent.copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(palette.surface)
        StylePreset.GLASS -> Modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .shadow(
                elevation = 24.dp,
                shape = shape,
                clip = false,
                ambientColor = palette.accent.copy(alpha = 0.38f),
                spotColor = palette.accent.copy(alpha = 0.38f)
            )
            .clip(shape)
        StylePreset.NOTHING -> Modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .clip(shape)
            .then(
                if (settings.wallpaper == WallpaperPreset.STYLE) Modifier.background(palette.background)
                else Modifier
            )
    }

    Box(container) {
        if (style == StylePreset.GLASS) {
            WallpaperLayer(
                wallpaper = settings.wallpaper,
                wallpaperUri = settings.wallpaperUri,
                style = style,
                palette = palette,
                motion = motion,
                modifier = Modifier.matchParentSize()
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            if (dark) {
                                listOf(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.12f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.46f), Color.White.copy(alpha = 0.30f))
                            }
                        )
                    )
            )
        }
        if (style == StylePreset.NOTHING) {
            WallpaperLayer(
                wallpaper = settings.wallpaper,
                wallpaperUri = settings.wallpaperUri,
                style = style,
                palette = palette,
                motion = motion,
                modifier = Modifier.matchParentSize()
            )
            if (settings.wallpaper != WallpaperPreset.STYLE) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(palette.background.copy(alpha = if (dark) 0.40f else 0.46f))
                )
            }
        }

        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .width(if (style == StylePreset.NOTHING) 28.dp else 38.dp)
                        .height(if (style == StylePreset.NOTHING) 3.dp else 4.dp)
                        .clip(if (style == StylePreset.NOTHING) RoundedCornerShape(0.dp) else RoundedCornerShape(50))
                        .background(if (style == StylePreset.NOTHING) palette.accent else palette.muted.copy(alpha = 0.42f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        color = palette.onBackground,
                        fontFamily = familyFor(style),
                        fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                        fontSize = if (style == StylePreset.NOTHING) 22.sp else 24.sp,
                        letterSpacing = if (style == StylePreset.NOTHING) 0.9.sp else (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        color = palette.muted,
                        fontFamily = familyFor(style),
                        fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.5.sp,
                        letterSpacing = if (style == StylePreset.NOTHING) 0.4.sp else 0.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StyleIconButton(
                    style = style,
                    palette = palette,
                    motion = motion,
                    size = 36.dp,
                    onClick = {
                        onFeedback()
                        onDismiss()
                    },
                    description = "Закрыть",
                    tint = if (style == StylePreset.MATERIAL) palette.onBackground.copy(alpha = 0.80f) else null
                ) { tint ->
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            when (panel) {
                UtilityPanel.HISTORY -> HistoryPanel(
                    history = calc.history,
                    grouping = settings.grouping,
                    settings = settings,
                    palette = palette,
                    onClear = {
                        onFeedback()
                        onClearHistory()
                    },
                    onPick = { entry ->
                        onFeedback()
                        onPickHistory(entry)
                    }
                )
                UtilityPanel.UNITS, UtilityPanel.CURRENCY -> ConverterPanel(
                    panel = panel,
                    settings = settings,
                    palette = palette,
                    onFeedback = onFeedback
                )
            }
        }

        if (style == StylePreset.GLASS) {
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.55f else 0.95f),
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = if (dark) 0.30f else 0.60f)
                            )
                        ),
                        shape = shape
                    )
            )
        }
        if (style == StylePreset.NOTHING) {
            Box(
                Modifier
                    .matchParentSize()
                    .border(1.dp, palette.onBackground.copy(alpha = if (dark) 0.30f else 0.22f), shape)
            )
        }
    }
}

@Composable
private fun HistoryPanel(
    history: List<HistoryEntry>,
    grouping: Boolean,
    settings: CalcSettings,
    palette: PrismColors,
    onClear: () -> Unit,
    onPick: (HistoryEntry) -> Unit
) {
    val style = settings.style
    val motion = settings.motion
    if (history.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = palette.muted.copy(alpha = 0.50f),
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (style == StylePreset.NOTHING) "ИСТОРИЯ ПУСТА" else "История пуста",
                color = palette.onBackground,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 17.sp else 19.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 0.8.sp else 0.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Здесь появятся вычисления после нажатия «=».",
                color = palette.muted,
                fontFamily = familyFor(style),
                fontWeight = FontWeight.Medium,
                fontSize = if (style == StylePreset.NOTHING) 12.5.sp else 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Записей: ${history.size}",
                color = palette.muted,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp
            )
            Spacer(Modifier.weight(1f))
            ClearHistoryButton(style, palette, motion, onClear)
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 18.dp)
        ) {
            itemsIndexed(
                items = history,
                key = { index, item -> "${item.time}-${item.resultRaw}-$index" }
            ) { _, item ->
                HistoryRow(
                    item = item,
                    grouping = grouping,
                    style = style,
                    palette = palette,
                    motion = motion,
                    onClick = { onPick(item) }
                )
            }
        }
    }
}

@Composable
private fun ClearHistoryButton(
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onClick: () -> Unit
) {
    val shape = if (style == StylePreset.NOTHING) RoundedCornerShape(3.dp) else RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(shape)
            .border(
                1.dp,
                when (style) {
                    StylePreset.MATERIAL -> palette.outline.copy(alpha = 0.55f)
                    StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.32f else 0.75f)
                    StylePreset.NOTHING -> palette.accent.copy(alpha = 0.65f)
                },
                shape
            )
            .clickable(
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            ) { onClick() }
            .semantics {
                contentDescription = "Очистить историю"
                role = Role.Button
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (style == StylePreset.NOTHING) "ОЧИСТИТЬ" else "Очистить",
            color = palette.accent,
            fontFamily = familyFor(style),
            fontWeight = if (style == StylePreset.NOTHING) FontWeight.Bold else FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.5.sp,
            letterSpacing = if (style == StylePreset.NOTHING) 0.8.sp else 0.sp
        )
    }
}

@Composable
private fun HistoryRow(
    item: HistoryEntry,
    grouping: Boolean,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onClick: () -> Unit
) {
    val shape = settingsCardShape(style)
    val interaction = remember { MutableInteractionSource() }
    StyleCard(
        style = style,
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
            ) { onClick() }
            .semantics {
                contentDescription = "Вставить результат ${formatNumberDisplay(item.resultRaw, grouping)}"
                role = Role.Button
            },
        shape = shape,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.expression,
                    color = palette.muted,
                    fontFamily = familyFor(style),
                    fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = if (style == StylePreset.NOTHING) 13.sp else 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = formatNumberDisplay(item.resultRaw, grouping),
                    color = palette.onBackground,
                    fontFamily = familyFor(style),
                    fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                    fontSize = if (style == StylePreset.NOTHING) 25.sp else 24.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (style == StylePreset.NOTHING) "ВСТАВИТЬ" else "Вставить",
                color = palette.accent,
                fontFamily = familyFor(style),
                fontWeight = FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 11.sp else 11.5.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 0.6.sp else 0.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ConverterPanel(
    panel: UtilityPanel,
    settings: CalcSettings,
    palette: PrismColors,
    onFeedback: () -> Unit
) {
    val style = settings.style
    val motion = settings.motion
    val isCurrency = panel == UtilityPanel.CURRENCY

    var categoryIndex by remember { mutableIntStateOf(0) }
    val category = UNIT_CATEGORIES[categoryIndex.coerceIn(0, UNIT_CATEGORIES.lastIndex)]
    var fromUnitIndex by remember(categoryIndex) { mutableIntStateOf(0) }
    var toUnitIndex by remember(categoryIndex) { mutableIntStateOf(1) }

    var fromCurrencyIndex by remember { mutableIntStateOf(0) }
    var toCurrencyIndex by remember { mutableIntStateOf(1) }
    var amount by remember { mutableStateOf("1") }
    var swapTurns by remember { mutableIntStateOf(0) }

    val units = category.units
    val fromUnit = units[fromUnitIndex.coerceIn(0, units.lastIndex)]
    val toUnit = units[toUnitIndex.coerceIn(0, units.lastIndex)]
    val fromCurrency = CURRENCIES[fromCurrencyIndex.coerceIn(0, CURRENCIES.lastIndex)]
    val toCurrency = CURRENCIES[toCurrencyIndex.coerceIn(0, CURRENCIES.lastIndex)]

    val allowNegative = !isCurrency && fromUnit.temperature
    val parsed = parseAmount(amount)
    val converted: Double? = when {
        parsed == null -> null
        isCurrency -> convertCurrency(parsed, fromCurrency, toCurrency)
        else -> convertUnits(parsed, fromUnit, toUnit)
    }
    val resultText = converted?.let { formatConversion(it, settings.grouping) } ?: "—"
    val fromLabel = if (isCurrency) fromCurrency.code else fromUnit.symbol
    val toLabel = if (isCurrency) toCurrency.code else toUnit.symbol
    val options = if (isCurrency) CURRENCIES.map { it.code } else units.map { it.symbol }
    val rateText = if (isCurrency) {
        "1 ${fromCurrency.code} = ${formatConversion(convertCurrency(1.0, fromCurrency, toCurrency), settings.grouping)} ${toCurrency.code}\nКурсы ориентировочные · офлайн"
    } else {
        "1 ${fromUnit.symbol} = ${formatConversion(convertUnits(1.0, fromUnit, toUnit), settings.grouping)} ${toUnit.symbol}"
    }
    val rotation by animateFloatAsState(
        targetValue = swapTurns * 180f,
        animationSpec = uiSpring(style, motion),
        label = "swap-rotation"
    )

    fun swapUnits() {
        if (isCurrency) {
            val temp = fromCurrencyIndex
            fromCurrencyIndex = toCurrencyIndex
            toCurrencyIndex = temp
        } else {
            val temp = fromUnitIndex
            fromUnitIndex = toUnitIndex
            toUnitIndex = temp
        }
        swapTurns++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        if (!isCurrency) {
            PrismChips(
                options = UNIT_CATEGORIES.map { it.title },
                selectedIndex = categoryIndex,
                onSelect = { index ->
                    if (index != categoryIndex) {
                        categoryIndex = index
                        onFeedback()
                    }
                },
                style = style,
                palette = palette,
                motion = motion,
                compact = true
            )
            Spacer(Modifier.height(14.dp))
        }

        FieldLabel(text = if (isCurrency) "Сумма" else "Значение", style = style, palette = palette)
        Spacer(Modifier.height(6.dp))
        AmountField(
            value = amount,
            onValueChange = { amount = it },
            allowNegative = allowNegative,
            unitLabel = fromLabel,
            style = style,
            palette = palette,
            motion = motion
        )
        Spacer(Modifier.height(14.dp))

        FieldLabel(text = "Из", style = style, palette = palette)
        Spacer(Modifier.height(6.dp))
        PrismChips(
            options = options,
            selectedIndex = if (isCurrency) fromCurrencyIndex else fromUnitIndex,
            onSelect = { index ->
                if (isCurrency) fromCurrencyIndex = index else fromUnitIndex = index
                onFeedback()
            },
            style = style,
            palette = palette,
            motion = motion
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StyleIconButton(
                style = style,
                palette = palette,
                motion = motion,
                size = 38.dp,
                onClick = {
                    onFeedback()
                    swapUnits()
                },
                description = "Поменять местами",
                tint = if (style == StylePreset.MATERIAL) palette.onBackground.copy(alpha = 0.80f) else null
            ) { tint ->
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp).rotate(rotation)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = rateText,
                color = palette.muted,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        FieldLabel(text = "В", style = style, palette = palette)
        Spacer(Modifier.height(6.dp))
        PrismChips(
            options = options,
            selectedIndex = if (isCurrency) toCurrencyIndex else toUnitIndex,
            onSelect = { index ->
                if (isCurrency) toCurrencyIndex = index else toUnitIndex = index
                onFeedback()
            },
            style = style,
            palette = palette,
            motion = motion
        )
        Spacer(Modifier.height(16.dp))

        ResultCard(resultText = resultText, unitLabel = toLabel, style = style, palette = palette)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FieldLabel(text: String, style: StylePreset, palette: PrismColors) {
    Text(
        text = if (style == StylePreset.NOTHING) text.uppercase() else text,
        color = palette.muted,
        fontFamily = familyFor(style),
        fontWeight = if (style == StylePreset.NOTHING) FontWeight.Bold else FontWeight.Bold,
        fontSize = if (style == StylePreset.NOTHING) 11.5.sp else 12.sp,
        letterSpacing = if (style == StylePreset.NOTHING) 1.0.sp else 0.2.sp
    )
}

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    allowNegative: Boolean,
    unitLabel: String,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel
) {
    val shape = when (style) {
        StylePreset.MATERIAL -> RoundedCornerShape(20.dp)
        StylePreset.GLASS -> RoundedCornerShape(22.dp)
        StylePreset.NOTHING -> RoundedCornerShape(3.dp)
    }
    val bg = when (style) {
        StylePreset.MATERIAL -> palette.surface
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.10f else 0.36f)
        StylePreset.NOTHING -> palette.surface
    }
    val borderColor = when (style) {
        StylePreset.MATERIAL -> palette.outline.copy(alpha = 0.55f)
        StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.30f else 0.72f)
        StylePreset.NOTHING -> palette.onBackground.copy(alpha = 0.24f)
    }
    val focusManager = LocalFocusManager.current
    val textSize = if (style == StylePreset.NOTHING) 29.sp else 30.sp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = { incoming ->
                val filtered = filterAmountInput(value, incoming, allowNegative)
                if (filtered != value) onValueChange(filtered)
            },
            modifier = Modifier.weight(1f).semantics { contentDescription = "Поле значения" },
            singleLine = true,
            textStyle = TextStyle(
                color = palette.onBackground,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                fontSize = textSize,
                letterSpacing = if (style == StylePreset.NOTHING) 0.5.sp else (-0.3).sp
            ),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowNegative) KeyboardType.Decimal else KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = "0",
                            color = palette.muted.copy(alpha = 0.55f),
                            fontFamily = familyFor(style),
                            fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                            fontSize = textSize
                        )
                    }
                    innerTextField()
                }
            }
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = unitLabel,
            color = palette.accent,
            fontFamily = familyFor(style),
            fontWeight = FontWeight.Bold,
            fontSize = if (style == StylePreset.NOTHING) 15.sp else 16.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun PrismChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val shape = if (style == StylePreset.NOTHING) RoundedCornerShape(3.dp) else RoundedCornerShape(50)
            val bg = when (style) {
                StylePreset.MATERIAL -> if (selected) palette.accent else palette.surfaceHigh.copy(alpha = 0.70f)
                StylePreset.GLASS -> if (selected) {
                    if (palette.dark) palette.accent.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.82f)
                } else {
                    Color.White.copy(alpha = if (palette.dark) 0.08f else 0.28f)
                }
                StylePreset.NOTHING -> if (selected) palette.onBackground else Color.Transparent
            }
            val textColor = when (style) {
                StylePreset.MATERIAL -> if (selected) palette.onAccent else palette.onBackground.copy(alpha = 0.82f)
                StylePreset.GLASS -> if (selected) {
                    if (palette.dark) Color.White else palette.onBackground
                } else palette.onBackground.copy(alpha = 0.82f)
                StylePreset.NOTHING -> if (selected) palette.background else palette.onBackground.copy(alpha = 0.82f)
            }
            val borderColor = when (style) {
                StylePreset.MATERIAL -> if (selected) palette.accent else palette.outline.copy(alpha = 0.50f)
                StylePreset.GLASS -> if (selected) {
                    Color.White.copy(alpha = 0.85f)
                } else Color.White.copy(alpha = if (palette.dark) 0.25f else 0.55f)
                StylePreset.NOTHING -> if (selected) palette.onBackground else palette.onBackground.copy(alpha = 0.24f)
            }
            val animatedBg by animateColorAsState(
                targetValue = bg,
                animationSpec = tween(scaledDuration(180, motion)),
                label = "chip-bg"
            )
            val animatedText by animateColorAsState(
                targetValue = textColor,
                animationSpec = tween(scaledDuration(180, motion)),
                label = "chip-text"
            )
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(if (compact) 36.dp else 40.dp)
                    .clip(shape)
                    .background(animatedBg)
                    .border(1.dp, borderColor, shape)
                    .clickable(
                        interactionSource = interaction,
                        indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
                    ) { onSelect(index) }
                    .semantics {
                        contentDescription = label
                        role = Role.RadioButton
                    }
                    .padding(horizontal = if (compact) 12.dp else 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = animatedText,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) {
                        if (style == StylePreset.NOTHING) 12.5.sp else 13.sp
                    } else {
                        if (style == StylePreset.NOTHING) 13.sp else 13.5.sp
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ResultCard(
    resultText: String,
    unitLabel: String,
    style: StylePreset,
    palette: PrismColors
) {
    val shape = when (style) {
        StylePreset.MATERIAL -> RoundedCornerShape(24.dp)
        StylePreset.GLASS -> RoundedCornerShape(26.dp)
        StylePreset.NOTHING -> RoundedCornerShape(3.dp)
    }
    val bgModifier = when (style) {
        StylePreset.MATERIAL -> Modifier.background(palette.accentSoft, shape)
        StylePreset.GLASS -> Modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = palette.accent.copy(alpha = 0.35f),
                spotColor = palette.accent.copy(alpha = 0.35f)
            )
            .background(Brush.verticalGradient(listOf(palette.keyEqualStart, palette.keyEqualEnd)), shape)
            .border(1.dp, Color.White.copy(alpha = 0.42f), shape)
        StylePreset.NOTHING -> Modifier.background(palette.accent, shape)
    }
    val labelColor = when (style) {
        StylePreset.MATERIAL -> palette.onAccentSoft.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.82f)
    }
    val valueColor = when (style) {
        StylePreset.MATERIAL -> palette.onAccentSoft
        else -> Color.White
    }
    val valueSize = when {
        resultText.length <= 9 -> if (style == StylePreset.NOTHING) 36 else 38
        resultText.length <= 13 -> if (style == StylePreset.NOTHING) 31 else 33
        resultText.length <= 18 -> 25
        else -> 21
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(bgModifier)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (style == StylePreset.NOTHING) "РЕЗУЛЬТАТ" else "Результат",
                color = labelColor,
                fontFamily = familyFor(style),
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.Bold else FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 11.sp else 12.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 1.1.sp else 0.2.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = unitLabel,
                color = labelColor,
                fontFamily = familyFor(style),
                fontWeight = FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 14.sp else 14.5.sp,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = resultText,
            color = valueColor,
            fontFamily = familyFor(style),
            fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
            fontSize = valueSize.sp,
            letterSpacing = if (style == StylePreset.NOTHING) 0.5.sp else (-0.5).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                shadow = if (style == StylePreset.GLASS) {
                    Shadow(
                        color = Color.Black.copy(alpha = 0.20f),
                        offset = Offset(0f, 2f),
                        blurRadius = 8f
                    )
                } else null
            )
        )
    }
}
