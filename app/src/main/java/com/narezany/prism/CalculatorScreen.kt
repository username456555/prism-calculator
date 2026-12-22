package com.narezany.prism

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class KeyKind { DIGIT, FUNCTION, OPERATOR, EQUALS, MEMORY }

@Immutable
data class CalcKeySpec(
    val id: String,
    val label: String,
    val description: String,
    val kind: KeyKind,
    val action: CalcAction,
    val icon: Boolean = false,
    val accentFunction: Boolean = false,
    val op: CalcOp? = null
)

private val keypadRows: List<List<CalcKeySpec>> = listOf(
    listOf(
        CalcKeySpec("ac", "AC", "Клавиша AC", KeyKind.FUNCTION, CalcAction.Clear, accentFunction = true),
        CalcKeySpec("del", "", "Клавиша стереть", KeyKind.FUNCTION, CalcAction.Backspace, icon = true, accentFunction = true),
        CalcKeySpec("sign", "±", "Клавиша ±", KeyKind.FUNCTION, CalcAction.ToggleSign),
        CalcKeySpec("div", "÷", "Клавиша ÷", KeyKind.OPERATOR, CalcAction.Op(CalcOp.DIV), op = CalcOp.DIV)
    ),
    listOf(
        CalcKeySpec("7", "7", "Клавиша 7", KeyKind.DIGIT, CalcAction.Digit('7')),
        CalcKeySpec("8", "8", "Клавиша 8", KeyKind.DIGIT, CalcAction.Digit('8')),
        CalcKeySpec("9", "9", "Клавиша 9", KeyKind.DIGIT, CalcAction.Digit('9')),
        CalcKeySpec("mul", "×", "Клавиша ×", KeyKind.OPERATOR, CalcAction.Op(CalcOp.MUL), op = CalcOp.MUL)
    ),
    listOf(
        CalcKeySpec("4", "4", "Клавиша 4", KeyKind.DIGIT, CalcAction.Digit('4')),
        CalcKeySpec("5", "5", "Клавиша 5", KeyKind.DIGIT, CalcAction.Digit('5')),
        CalcKeySpec("6", "6", "Клавиша 6", KeyKind.DIGIT, CalcAction.Digit('6')),
        CalcKeySpec("sub", "−", "Клавиша −", KeyKind.OPERATOR, CalcAction.Op(CalcOp.SUB), op = CalcOp.SUB)
    ),
    listOf(
        CalcKeySpec("1", "1", "Клавиша 1", KeyKind.DIGIT, CalcAction.Digit('1')),
        CalcKeySpec("2", "2", "Клавиша 2", KeyKind.DIGIT, CalcAction.Digit('2')),
        CalcKeySpec("3", "3", "Клавиша 3", KeyKind.DIGIT, CalcAction.Digit('3')),
        CalcKeySpec("add", "+", "Клавиша +", KeyKind.OPERATOR, CalcAction.Op(CalcOp.ADD), op = CalcOp.ADD)
    ),
    listOf(
        CalcKeySpec("percent", "%", "Клавиша %", KeyKind.FUNCTION, CalcAction.Percent),
        CalcKeySpec("0", "0", "Клавиша 0", KeyKind.DIGIT, CalcAction.Digit('0')),
        CalcKeySpec("comma", ",", "Клавиша запятая", KeyKind.DIGIT, CalcAction.Comma),
        CalcKeySpec("equals", "=", "Клавиша равно", KeyKind.EQUALS, CalcAction.Equals)
    )
)

private val memoryKeys: List<CalcKeySpec> = listOf(
    CalcKeySpec("mc", "mc", "Клавиша mc", KeyKind.MEMORY, CalcAction.MemoryClear),
    CalcKeySpec("mplus", "m+", "Клавиша m+", KeyKind.MEMORY, CalcAction.MemoryAdd),
    CalcKeySpec("mminus", "m−", "Клавиша m−", KeyKind.MEMORY, CalcAction.MemorySub),
    CalcKeySpec("mr", "mr", "Клавиша mr", KeyKind.MEMORY, CalcAction.MemoryRecall)
)

@Composable
fun CalculatorScreen(
    calcState: State<CalcState>,
    settings: CalcSettings,
    palette: PrismColors,
    entranceKey: Int,
    onAction: (CalcAction) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUnits: () -> Unit,
    onOpenCurrency: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val style = settings.style
    val motion = settings.motion
    val resolvedShape = remember(style, settings.shape) { keyShape(style, settings.shape) }
    // Only these small derived values are read here, so typing a digit does not recompose the keypad.
    val memorySet by remember(calcState) { derivedStateOf { calcState.value.memorySet } }
    val errorFree by remember(calcState) { derivedStateOf { calcState.value.error == null } }
    val activeOp by remember(calcState) { derivedStateOf { activeOperator(calcState.value) } }

    StyleBackground(style, palette, motion, settings.wallpaper, settings.wallpaperUri) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val width = maxWidth
            val height = maxHeight
            val horizontalPadding = 18.dp
            val compact = height < 670.dp
            val gap = if (compact) 7.dp else 10.dp
            val widthKey = (width - horizontalPadding * 2 - gap * 3) / 4
            val byHeight = (height - 46.dp - 34.dp - 104.dp - gap * 5) / 6
            val keySize = minOf(widthKey, byHeight, 86.dp).coerceAtLeast(42.dp)
            val contentWidth = keySize * 4 + gap * 3

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(contentWidth)
                    .fillMaxHeight()
            ) {
                Spacer(Modifier.height(4.dp))
                CalculatorTopBar(
                    style = style,
                    palette = palette,
                    motion = motion,
                    onOpenSettings = onOpenSettings
                )
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    DisplayArea(
                        calcState = calcState,
                        grouping = settings.grouping,
                        style = style,
                        palette = palette,
                        motion = motion,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                UtilityRow(
                    calcState = calcState,
                    grouping = settings.grouping,
                    style = style,
                    palette = palette,
                    motion = motion,
                    onOpenHistory = onOpenHistory,
                    onOpenUnits = onOpenUnits,
                    onOpenCurrency = onOpenCurrency,
                    onRecallMemory = { onAction(CalcAction.MemoryRecall) }
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    memoryKeys.forEachIndexed { index, spec ->
                        val enabled = when (spec.action) {
                            CalcAction.MemoryClear, CalcAction.MemoryRecall -> memorySet
                            else -> errorFree
                        }
                        AnimatedKeyEntrance(
                            style = style,
                            motion = motion,
                            index = index,
                            entranceKey = entranceKey,
                            entrance = settings.entrance,
                            speed = settings.entranceSpeed
                        ) {
                            CalcKey(
                                spec = spec,
                                keySize = keySize,
                                shape = resolvedShape,
                                style = style,
                                palette = palette,
                                motion = motion,
                                enabled = enabled,
                                selected = false,
                                onAction = onAction
                            )
                        }
                    }
                }
                Spacer(Modifier.height(gap))
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    keypadRows.forEachIndexed { rowIndex, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            row.forEachIndexed { colIndex, spec ->
                                val index = 4 + rowIndex * 4 + colIndex
                                val selected = spec.op != null && spec.op == activeOp
                                AnimatedKeyEntrance(
                                    style = style,
                                    motion = motion,
                                    index = index,
                                    entranceKey = entranceKey,
                                    entrance = settings.entrance,
                                    speed = settings.entranceSpeed
                                ) {
                                    CalcKey(
                                        spec = spec,
                                        keySize = keySize,
                                        shape = resolvedShape,
                                        style = style,
                                        palette = palette,
                                        motion = motion,
                                        enabled = true,
                                        selected = selected,
                                        onAction = onAction
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun CalculatorTopBar(
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth().height(42.dp)
    ) {
        StyleIconButton(
            style = style,
            palette = palette,
            motion = motion,
            size = 40.dp,
            onClick = onOpenSettings,
            description = "Настройки",
            modifier = Modifier.align(Alignment.CenterEnd),
            tint = if (style == StylePreset.MATERIAL) palette.onBackground.copy(alpha = 0.78f) else null,
            redDot = true
        ) { tint ->
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun mainTextSize(text: String, style: StylePreset, isError: Boolean): TextUnit {
    val length = text.length
    val base = if (style == StylePreset.NOTHING) 50f else 56f
    var size = when {
        length <= 7 -> base
        length <= 10 -> base - 8f
        length <= 13 -> base - 15f
        length <= 17 -> base - 21f
        length <= 23 -> base - 27f
        else -> base - 32f
    }
    if (isError) size -= 4f
    return size.coerceAtLeast(19f).sp
}

@Composable
private fun DisplayArea(
    calcState: State<CalcState>,
    grouping: Boolean,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    val calc = calcState.value
    val main = mainDisplay(calc, grouping)
    val caption = captionDisplay(calc, grouping)
    val isError = calc.error != null
    val mainSize = mainTextSize(main, style, isError)
    val family = familyFor(style)
    val mainColor = if (isError) palette.accent else palette.onBackground

    // The result pops once on "=" (or error); digits update instantly with no transition overhead.
    val pop = remember { Animatable(1f) }
    val evaluated = calc.justEvaluated
    val error = calc.error
    LaunchedEffect(evaluated, error) {
        if ((evaluated || error != null) && motion != MotionLevel.OFF) {
            pop.snapTo(0.90f)
            pop.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 430f))
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = pop.value
                    scaleX = p
                    scaleY = p
                    transformOrigin = TransformOrigin(1f, 1f)
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = caption,
                color = palette.muted,
                fontFamily = family,
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.SemiBold else FontWeight.Bold,
                fontSize = if (style == StylePreset.NOTHING) 15.sp else 17.sp,
                letterSpacing = if (style == StylePreset.NOTHING) 0.6.sp else 0.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = main,
                color = mainColor,
                fontFamily = family,
                fontWeight = if (style == StylePreset.NOTHING) FontWeight.Black else FontWeight.Bold,
                fontSize = mainSize,
                lineHeight = mainSize * 1.08f,
                letterSpacing = if (style == StylePreset.NOTHING) 0.5.sp else (-0.6).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    when (style) {
        StylePreset.MATERIAL -> {
            Box(modifier.padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.BottomEnd) {
                content()
            }
        }
        StylePreset.GLASS -> {
            val displayShape = RoundedCornerShape(30.dp)
            val dark = palette.dark
            Box(
                modifier = modifier
                    .padding(bottom = 6.dp)
                    .graphicsLayer {
                        shadowElevation = 10.dp.toPx()
                        this.shape = displayShape
                        clip = true
                        ambientShadowColor = palette.accent.copy(alpha = 0.30f)
                        spotShadowColor = palette.accent.copy(alpha = 0.30f)
                    }
                    .background(
                        Brush.verticalGradient(
                            if (dark) {
                                listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.50f), Color.White.copy(alpha = 0.22f))
                            }
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) 0.62f else 0.98f),
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = if (dark) 0.34f else 0.60f)
                            )
                        ),
                        shape = displayShape
                    )
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = if (dark) 0.20f else 0.46f), Color.Transparent),
                            center = Offset(w * 0.22f, h * 0.10f),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * 0.22f, h * 0.10f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(w * 0.88f, h * 0.95f),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * 0.88f, h * 0.95f)
                    )
                    // Soft diagonal refraction streak across the glass.
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (dark) 0.09f else 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(w * 0.30f, 0f),
                            end = Offset(w * 0.05f, h)
                        ),
                        start = Offset(w * 0.30f, 0f),
                        end = Offset(w * 0.05f, h),
                        strokeWidth = w * 0.14f
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 98.dp).padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    content()
                }
            }
        }
        StylePreset.NOTHING -> {
            Column(
                modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NothingBlinkDot(palette, motion)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "PRISM // DOT MATRIX",
                        color = palette.muted,
                        fontFamily = DotoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.weight(1f))
                    if (calc.memorySet) {
                        Text(
                            text = "M",
                            color = palette.accent,
                            fontFamily = DotoFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = if (calc.justEvaluated) "RESULT" else "INPUT",
                        color = if (calc.justEvaluated) palette.accent else palette.muted,
                        fontFamily = DotoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.0.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
                content()
                Spacer(Modifier.height(7.dp))
                val waveTrigger: Any? = when {
                    calc.error != null -> "err:" + calc.error
                    calc.justEvaluated -> "eq:" + (calc.lastExpression ?: main)
                    else -> null
                }
                NothingDotWave(
                    trigger = waveTrigger,
                    accent = palette.accent,
                    idle = palette.onBackground.copy(alpha = 0.20f),
                    motion = motion,
                    modifier = Modifier.fillMaxWidth().height(12.dp)
                )
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun NothingBlinkDot(palette: PrismColors, motion: MotionLevel) {
    val transition = rememberInfiniteTransition(label = "nothing-blink")
    val alphaState = transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Reverse),
        label = "blink-alpha"
    )
    Canvas(Modifier.size(7.dp)) {
        val alpha = if (motion == MotionLevel.OFF) 0.85f else alphaState.value
        drawCircle(color = palette.accent.copy(alpha = alpha), radius = size.minDimension / 2f, center = center)
    }
}

@Composable
private fun NothingDotWave(
    trigger: Any?,
    accent: Color,
    idle: Color,
    motion: MotionLevel,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger != null && motion != MotionLevel.OFF) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(scaledDuration(470, motion), easing = LinearEasing))
        } else {
            progress.snapTo(1f)
        }
    }
    Canvas(modifier) {
        val count = 28
        val p = progress.value
        val waveCenter = -0.15f + p * 1.3f
        val active = p < 1f && motion != MotionLevel.OFF
        for (i in 0 until count) {
            val x = (i + 0.5f) / count * size.width
            val t = i.toFloat() / (count - 1)
            val influence = if (active) {
                (1f - abs(t - waveCenter) * 5.5f).coerceIn(0f, 1f) * (1f - p * 0.3f)
            } else 0f
            val radius = 1.25.dp.toPx() + 2.6.dp.toPx() * influence
            val color = if (influence > 0.12f) accent.copy(alpha = 0.45f + 0.5f * influence) else idle
            drawCircle(color = color, radius = radius, center = Offset(x, size.height / 2f))
        }
    }
}

@Composable
private fun UtilityRow(
    calcState: State<CalcState>,
    grouping: Boolean,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    onOpenHistory: () -> Unit,
    onOpenUnits: () -> Unit,
    onOpenCurrency: () -> Unit,
    onRecallMemory: () -> Unit
) {
    val memoryText by remember(calcState, grouping) {
        derivedStateOf {
            val c = calcState.value
            if (!c.memorySet) {
                null
            } else {
                "M " + formatNumberDisplay(
                    try {
                        rawString(c.memory)
                    } catch (_: CalcEvalException) {
                        "0"
                    },
                    grouping
                )
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        StyleIconButton(
            style = style,
            palette = palette,
            motion = motion,
            size = 34.dp,
            onClick = onOpenHistory,
            description = "История"
        ) { tint ->
            Icon(Icons.Rounded.History, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        StyleIconButton(
            style = style,
            palette = palette,
            motion = motion,
            size = 34.dp,
            onClick = onOpenUnits,
            description = "Конвертер величин"
        ) { tint ->
            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        StyleIconButton(
            style = style,
            palette = palette,
            motion = motion,
            size = 34.dp,
            onClick = onOpenCurrency,
            description = "Конвертер валют"
        ) { tint ->
            Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.weight(1f))
        val chipLabel = memoryText
        if (chipLabel != null) {
            val chipShape = if (style == StylePreset.NOTHING) RoundedCornerShape(3.dp) else RoundedCornerShape(50)
            val chipBg = when (style) {
                StylePreset.MATERIAL -> palette.accentSoft
                StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.12f else 0.40f)
                StylePreset.NOTHING -> Color.Transparent
            }
            val chipBorder = when (style) {
                StylePreset.MATERIAL -> Color.Transparent
                StylePreset.GLASS -> Color.White.copy(alpha = if (palette.dark) 0.30f else 0.75f)
                StylePreset.NOTHING -> palette.onBackground.copy(alpha = 0.26f)
            }
            val chipText = when (style) {
                StylePreset.MATERIAL -> palette.onAccentSoft
                StylePreset.GLASS -> palette.keyFuncText
                StylePreset.NOTHING -> palette.onBackground
            }
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(chipShape)
                    .background(chipBg)
                    .border(1.dp, chipBorder, chipShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
                    ) { onRecallMemory() }
                    .semantics {
                        contentDescription = "Память $chipLabel"
                        role = Role.Button
                    }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = chipLabel,
                    color = chipText,
                    fontFamily = familyFor(style),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (style == StylePreset.NOTHING) 12.sp else 12.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnimatedKeyEntrance(
    style: StylePreset,
    motion: MotionLevel,
    index: Int,
    entranceKey: Int,
    entrance: EntranceStyle,
    speed: EntranceSpeed,
    content: @Composable () -> Unit
) {
    if (motion == MotionLevel.OFF || entrance == EntranceStyle.NONE) {
        content()
        return
    }
    val speedMul = when (speed) {
        EntranceSpeed.FAST -> 0.62f
        EntranceSpeed.NORMAL -> 1f
        EntranceSpeed.SLOW -> 1.55f
    }
    val progress = remember(entranceKey, style, motion, entrance, speed) { Animatable(0f) }
    var finished by remember(entranceKey, style, motion, entrance, speed) { mutableStateOf(false) }
    LaunchedEffect(entranceKey, style, motion, entrance, speed) {
        val factor = motionFactor(motion) * speedMul
        val row = index / 4
        val col = index % 4
        val delayMs = when (entrance) {
            EntranceStyle.STYLE -> when (style) {
                StylePreset.MATERIAL -> 16
                StylePreset.GLASS -> 22
                StylePreset.NOTHING -> 11
            } * index
            EntranceStyle.FADE -> 9 * index
            EntranceStyle.SPRING -> when (style) {
                StylePreset.MATERIAL -> 16
                StylePreset.GLASS -> 22
                StylePreset.NOTHING -> 12
            } * index
            EntranceStyle.WAVE -> 52 * (row + col)
            EntranceStyle.SLIDE -> 12 * index
            EntranceStyle.NONE -> 0
        }
        delay((delayMs * factor).toLong().coerceAtLeast(0L))
        val spec: AnimationSpec<Float> = when (entrance) {
            EntranceStyle.STYLE -> when (style) {
                StylePreset.MATERIAL -> spring(dampingRatio = 0.56f, stiffness = 330f / (speedMul * speedMul))
                StylePreset.GLASS -> spring(dampingRatio = 0.42f, stiffness = 290f / (speedMul * speedMul))
                StylePreset.NOTHING -> tween((150 * factor).toInt().coerceAtLeast(1), easing = FastOutLinearInEasing)
            }
            EntranceStyle.FADE -> tween((260 * factor).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing)
            EntranceStyle.SPRING -> spring(
                dampingRatio = if (style == StylePreset.GLASS) 0.42f else 0.56f,
                stiffness = (if (style == StylePreset.GLASS) 290f else 330f) / (speedMul * speedMul)
            )
            EntranceStyle.WAVE -> spring(dampingRatio = 0.58f, stiffness = 320f / (speedMul * speedMul))
            EntranceStyle.SLIDE -> spring(dampingRatio = 0.68f, stiffness = 360f / (speedMul * speedMul))
            EntranceStyle.NONE -> tween(1)
        }
        progress.animateTo(1f, spec)
        finished = true
    }
    if (finished) {
        content()
        return
    }
    val initialScale = when (entrance) {
        EntranceStyle.STYLE -> when (style) {
            StylePreset.MATERIAL -> 0.72f
            StylePreset.GLASS -> 0.50f
            StylePreset.NOTHING -> 0.20f
        }
        EntranceStyle.FADE -> 1f
        EntranceStyle.SPRING -> when (style) {
            StylePreset.MATERIAL -> 0.68f
            StylePreset.GLASS -> 0.48f
            StylePreset.NOTHING -> 0.45f
        }
        EntranceStyle.WAVE -> 0.78f
        EntranceStyle.SLIDE -> 0.90f
        EntranceStyle.NONE -> 1f
    }
    val rise = when (entrance) {
        EntranceStyle.STYLE -> when (style) {
            StylePreset.MATERIAL -> 18f
            StylePreset.GLASS -> 22f
            StylePreset.NOTHING -> 0f
        }
        EntranceStyle.FADE -> 0f
        EntranceStyle.SPRING -> 16f
        EntranceStyle.WAVE -> 16f
        EntranceStyle.SLIDE -> -38f
        EntranceStyle.NONE -> 0f
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val raw = progress.value
            val clamped = raw.coerceIn(0f, 1f)
            alpha = clamped
            val scale = initialScale + (1f - initialScale) * raw
            scaleX = scale
            scaleY = scale
            translationY = (1f - clamped) * rise * density
        }
    ) {
        content()
    }
}

@Composable
private fun CalcKey(
    spec: CalcKeySpec,
    keySize: Dp,
    shape: Shape,
    style: StylePreset,
    palette: PrismColors,
    motion: MotionLevel,
    enabled: Boolean,
    selected: Boolean,
    onAction: (CalcAction) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = pressSpring(style, motion),
        label = "key-press"
    )
    val pulse = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val indication = if (style == StylePreset.MATERIAL) LocalIndication.current else null
    val isAccentKey = spec.kind == KeyKind.EQUALS || selected

    // Liquid Glass: the key follows the finger while held, stretches, then wobbles back like jelly.
    val dragRawX = remember { mutableFloatStateOf(0f) }
    val dragRawY = remember { mutableFloatStateOf(0f) }
    val dragSpringX = remember { Animatable(0f) }
    val dragSpringY = remember { Animatable(0f) }
    val dragActive = remember { mutableStateOf(false) }
    val jelly = style == StylePreset.GLASS && motion != MotionLevel.OFF && enabled
    val dragTracker = if (jelly) {
        Modifier.pointerInput(Unit) {
            val w = size.width.toFloat().coerceAtLeast(1f)
            val h = size.height.toFloat().coerceAtLeast(1f)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val start = down.position
                var moved = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val nx = ((change.position.x - start.x) / w).coerceIn(-1f, 1f)
                        val ny = ((change.position.y - start.y) / h).coerceIn(-1f, 1f)
                        if (!moved && (abs(nx) > 0.035f || abs(ny) > 0.035f)) {
                            moved = true
                            dragActive.value = true
                        }
                        if (moved) {
                            dragRawX.floatValue = nx
                            dragRawY.floatValue = ny
                        }
                    }
                } finally {
                    // A simple tap never touches the jelly state, so rapid typing stays cheap.
                    if (moved) {
                        val lastX = dragRawX.floatValue
                        val lastY = dragRawY.floatValue
                        scope.launch {
                            dragSpringX.snapTo(lastX)
                            dragSpringY.snapTo(lastY)
                            dragActive.value = false
                            launch { dragSpringX.animateTo(0f, spring(dampingRatio = 0.30f, stiffness = 290f)) }
                            launch { dragSpringY.animateTo(0f, spring(dampingRatio = 0.30f, stiffness = 290f)) }
                        }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val interactionModifier = dragTracker
        .clickable(
            interactionSource = interaction,
            indication = indication,
            enabled = enabled
        ) {
            if (style == StylePreset.NOTHING && motion != MotionLevel.OFF) {
                scope.launch {
                    pulse.snapTo(0f)
                    pulse.animateTo(1f, tween(scaledDuration(380, motion), easing = LinearEasing))
                }
            }
            onAction(spec.action)
        }
        .semantics {
            contentDescription = spec.description
            role = Role.Button
        }

    when (style) {
        StylePreset.MATERIAL -> {
            val isEquals = spec.kind == KeyKind.EQUALS
            val animateSelection = spec.kind == KeyKind.OPERATOR || spec.kind == KeyKind.MEMORY
            val bgTarget = when {
                !enabled -> palette.keyDigit.copy(alpha = 0.42f)
                isEquals -> palette.keyEqualStart
                spec.kind == KeyKind.DIGIT -> palette.keyDigit
                spec.kind == KeyKind.MEMORY -> palette.keyMemory
                spec.kind == KeyKind.FUNCTION -> if (selected) palette.accent else palette.keyFunc
                else -> if (selected) palette.accent else palette.keyOp
            }
            val fgTarget = when {
                !enabled -> palette.muted.copy(alpha = 0.42f)
                isEquals -> palette.keyEqualText
                spec.kind == KeyKind.DIGIT -> palette.keyDigitText
                spec.kind == KeyKind.MEMORY -> palette.keyMemoryText
                spec.kind == KeyKind.FUNCTION -> if (spec.accentFunction) palette.accent else palette.keyFuncText
                else -> if (selected) palette.onAccent else palette.keyOpText
            }
            val bg = if (animateSelection) {
                animateColorAsState(
                    targetValue = bgTarget,
                    animationSpec = tween(scaledDuration(200, motion)),
                    label = "m3-key-bg"
                ).value
            } else bgTarget
            val textColor = if (animateSelection) {
                animateColorAsState(
                    targetValue = fgTarget,
                    animationSpec = tween(scaledDuration(200, motion)),
                    label = "m3-key-fg"
                ).value
            } else fgTarget
            val dim = if (isEquals) palette.accent.copy(alpha = 0.48f) else Color.Black.copy(alpha = 0.18f)
            val equalBrush = Brush.verticalGradient(listOf(palette.keyEqualStart, palette.keyEqualEnd))
            val base = Modifier
                .size(keySize)
                .graphicsLayer {
                    val p = press
                    val s = 1f - 0.08f * p
                    scaleX = s
                    scaleY = s
                    translationY = 1.5f * density * p
                    val elev = when {
                        !enabled -> 0f
                        isEquals -> 7f - 4.5f * p
                        spec.kind == KeyKind.DIGIT || spec.kind == KeyKind.MEMORY -> 1.5f - 0.8f * p
                        else -> 2.5f - 1.2f * p
                    }.coerceAtLeast(0f)
                    shadowElevation = elev * density
                    this.shape = shape
                    clip = true
                    ambientShadowColor = dim
                    spotShadowColor = dim
                }
                .then(
                    if (isEquals) Modifier.background(brush = equalBrush, shape = shape)
                    else Modifier.background(bg, shape)
                )
                .then(interactionModifier)
            Box(base, contentAlignment = Alignment.Center) {
                KeyLabel(spec, keySize, style, palette, textColor, isAccentKey)
            }
        }
        StylePreset.GLASS -> {
            val dark = palette.dark
            val fill: List<Color> = when {
                !enabled -> listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.025f))
                spec.kind == KeyKind.EQUALS -> listOf(palette.keyEqualStart, palette.keyEqualEnd)
                spec.kind == KeyKind.DIGIT -> if (dark) {
                    listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))
                } else {
                    listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.26f))
                }
                spec.kind == KeyKind.MEMORY -> if (dark) {
                    listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.02f))
                } else {
                    listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.12f))
                }
                spec.kind == KeyKind.FUNCTION -> when {
                    selected -> listOf(palette.keyEqualStart, palette.keyEqualEnd)
                    dark -> listOf(Color.White.copy(alpha = 0.16f), palette.accent.copy(alpha = 0.24f))
                    else -> listOf(Color.White.copy(alpha = 0.56f), palette.accent.copy(alpha = 0.16f))
                }
                else -> when {
                    selected -> listOf(palette.keyEqualStart, palette.keyEqualEnd)
                    dark -> listOf(palette.accent.copy(alpha = 0.40f), palette.accent.copy(alpha = 0.15f))
                    else -> listOf(Color.White.copy(alpha = 0.52f), palette.accent.copy(alpha = 0.24f))
                }
            }
            val textColor: Color = when {
                !enabled -> palette.muted.copy(alpha = 0.36f)
                spec.kind == KeyKind.EQUALS -> palette.keyEqualText
                spec.kind == KeyKind.DIGIT -> palette.keyDigitText
                spec.kind == KeyKind.MEMORY -> palette.keyMemoryText
                spec.kind == KeyKind.FUNCTION -> when {
                    selected -> Color.White
                    spec.accentFunction -> palette.keyFuncText
                    else -> palette.onBackground
                }
                else -> if (selected) Color.White else palette.keyOpText
            }
            val borderTop = if (isAccentKey) 0.88f else if (dark) 0.56f else 0.98f
            val borderMid = if (isAccentKey) 0.24f else 0.14f
            val borderBottom = if (isAccentKey) 0.60f else if (dark) 0.32f else 0.66f
            val glow = if (isAccentKey) palette.accent.copy(alpha = 0.55f) else palette.accent.copy(alpha = 0.30f)
            val base = Modifier
                .size(keySize)
                .graphicsLayer {
                    val dx = if (dragActive.value) dragRawX.floatValue else dragSpringX.value
                    val dy = if (dragActive.value) dragRawY.floatValue else dragSpringY.value
                    val p = press
                    if (enabled) {
                        val stretchX = abs(dx) * 0.26f
                        val stretchY = abs(dy) * 0.20f
                        val baseScale = 1f - 0.075f * p
                        scaleX = baseScale * (1f + stretchX - stretchY * 0.55f + 0.035f * p)
                        scaleY = baseScale * (1f + stretchY - stretchX * 0.55f - 0.065f * p)
                        translationX = dx * size.width * 0.22f
                        translationY = dy * size.height * 0.16f
                        rotationZ = dx * 6f
                        val elev = when (spec.kind) {
                            KeyKind.EQUALS -> 11f * (1f - 0.55f * p)
                            KeyKind.OPERATOR -> 6.5f * (1f - 0.5f * p)
                            KeyKind.MEMORY -> 3f * (1f - 0.5f * p)
                            else -> 5f * (1f - 0.5f * p)
                        }.coerceAtLeast(0f)
                        shadowElevation = elev * density
                    } else {
                        scaleX = 1f
                        scaleY = 1f
                        shadowElevation = 1f * density
                    }
                    this.shape = shape
                    clip = true
                    ambientShadowColor = glow
                    spotShadowColor = glow
                }
                .background(Brush.verticalGradient(fill))
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = borderTop),
                            Color.White.copy(alpha = borderMid),
                            Color.White.copy(alpha = borderBottom)
                        )
                    ),
                    shape = shape
                )
                .then(interactionModifier)
            Box(base, contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val dx = if (dragActive.value) dragRawX.floatValue else dragSpringX.value
                    val dy = if (dragActive.value) dragRawY.floatValue else dragSpringY.value
                    val p = press
                    val sheenCenter = Offset(
                        w * (0.26f + dx * 0.42f + 0.06f * p),
                        h * (0.15f + dy * 0.36f + 0.04f * p)
                    )
                    val sheenAlpha = when {
                        !enabled -> 0.10f
                        isAccentKey -> 0.40f
                        dark -> 0.26f
                        else -> 0.62f
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = sheenAlpha), Color.Transparent),
                            center = sheenCenter,
                            radius = w * 0.70f
                        ),
                        radius = w * 0.70f,
                        center = sheenCenter
                    )
                    val bounceColor = if (isAccentKey) Color.White else palette.accent
                    val bounceCenter = Offset(w * 0.78f, h * 0.94f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                bounceColor.copy(alpha = (if (dark) 0.20f else 0.22f) + 0.16f * p + 0.10f * abs(dx + dy)),
                                Color.Transparent
                            ),
                            center = bounceCenter,
                            radius = w * 0.56f
                        ),
                        radius = w * 0.56f,
                        center = bounceCenter
                    )
                    if (p > 0.02f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.26f * p),
                            radius = w * 0.5f * p,
                            center = Offset(w / 2f, h / 2f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
                KeyLabel(spec, keySize, style, palette, textColor, isAccentKey)
            }
        }
        StylePreset.NOTHING -> {
            val dark = palette.dark
            val bg: Color = when {
                !enabled -> Color.Transparent
                spec.kind == KeyKind.EQUALS -> palette.accent
                spec.kind == KeyKind.DIGIT -> palette.keyDigit
                spec.kind == KeyKind.MEMORY -> palette.keyMemory
                spec.kind == KeyKind.FUNCTION -> if (selected) palette.accent else palette.keyFunc
                else -> if (selected) palette.accent else palette.keyOp
            }
            val textColor: Color = when {
                !enabled -> palette.muted.copy(alpha = 0.38f)
                spec.kind == KeyKind.EQUALS -> palette.keyEqualText
                spec.kind == KeyKind.DIGIT -> palette.keyDigitText
                spec.kind == KeyKind.MEMORY -> palette.keyMemoryText
                spec.kind == KeyKind.FUNCTION -> when {
                    selected -> Color.White
                    spec.accentFunction -> palette.accent
                    else -> palette.keyFuncText
                }
                else -> if (selected) Color.White else palette.keyOpText
            }
            val borderColor = when {
                !enabled -> palette.onBackground.copy(alpha = 0.08f)
                spec.kind == KeyKind.FUNCTION || spec.kind == KeyKind.MEMORY -> palette.onBackground.copy(alpha = if (dark) 0.30f else 0.22f)
                spec.kind == KeyKind.DIGIT -> palette.keyBorder
                else -> Color.Transparent
            }
            val borderWidth = when {
                !enabled -> 1.dp
                spec.kind == KeyKind.FUNCTION || spec.kind == KeyKind.MEMORY -> 1.2.dp
                spec.kind == KeyKind.DIGIT -> 1.dp
                else -> 0.dp
            }
            val base = Modifier
                .size(keySize)
                .graphicsLayer {
                    val s = 1f - 0.085f * press
                    scaleX = s
                    scaleY = s
                    this.shape = shape
                    clip = true
                }
                .background(bg, shape)
                .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape) else Modifier)
                .then(interactionModifier)
            Box(base, contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val p = pulse.value
                    if (p > 0f && p < 1f) {
                        val minDim = kotlin.math.min(size.width, size.height)
                        val radius = minDim * (0.30f + 0.26f * p)
                        drawCircle(
                            color = palette.accent.copy(alpha = (1f - p) * 0.85f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 1.8.dp.toPx() * (1f - p) + 0.5f)
                        )
                        drawCircle(
                            color = palette.accent.copy(alpha = (1f - p) * 0.32f),
                            radius = radius * 0.70f,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
                KeyLabel(spec, keySize, style, palette, textColor, isAccentKey)
            }
        }
    }
}

@Composable
private fun BackspaceGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()
        val outline = Path().apply {
            moveTo(w * 0.38f, h * 0.14f)
            lineTo(w * 0.94f, h * 0.14f)
            lineTo(w * 0.94f, h * 0.86f)
            lineTo(w * 0.38f, h * 0.86f)
            lineTo(w * 0.04f, h * 0.50f)
            close()
        }
        drawPath(
            path = outline,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val ax = w * 0.52f
        val ay = h * 0.37f
        val bx = w * 0.78f
        val by = h * 0.63f
        drawLine(color = color, start = Offset(ax, ay), end = Offset(bx, by), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(bx, ay), end = Offset(ax, by), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun KeyLabel(
    spec: CalcKeySpec,
    keySize: Dp,
    style: StylePreset,
    palette: PrismColors,
    color: Color,
    isAccentKey: Boolean
) {
    val factor = (keySize.value / 74f).coerceIn(0.84f, 1.10f)
    if (spec.icon) {
        BackspaceGlyph(color, Modifier.size(keySize * 0.36f))
        return
    }
    val baseSize: Float = when (spec.kind) {
        KeyKind.MEMORY -> if (style == StylePreset.NOTHING) 16.5f else 16f
        KeyKind.EQUALS -> if (style == StylePreset.NOTHING) 32f else 33f
        KeyKind.OPERATOR -> if (style == StylePreset.NOTHING) 31f else 30f
        KeyKind.FUNCTION -> when (spec.id) {
            "sign" -> if (style == StylePreset.NOTHING) 25f else 26f
            else -> if (style == StylePreset.NOTHING) 22f else 22.5f
        }
        KeyKind.DIGIT -> if (style == StylePreset.NOTHING) 31f else 29f
    }
    val weight = when {
        style == StylePreset.NOTHING && spec.kind == KeyKind.MEMORY -> FontWeight.SemiBold
        style == StylePreset.NOTHING && spec.kind == KeyKind.FUNCTION -> FontWeight.Bold
        style == StylePreset.NOTHING -> FontWeight.Black
        spec.kind == KeyKind.EQUALS -> FontWeight.ExtraBold
        spec.kind == KeyKind.MEMORY -> FontWeight.Bold
        else -> FontWeight.Bold
    }
    Text(
        text = spec.label,
        color = color,
        fontFamily = familyFor(style),
        fontWeight = weight,
        fontSize = (baseSize * factor).sp,
        letterSpacing = if (style == StylePreset.NOTHING && spec.kind == KeyKind.MEMORY) 0.3.sp else 0.sp,
        maxLines = 1,
        softWrap = false,
        textAlign = TextAlign.Center
    )
}
