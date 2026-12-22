package com.narezany.prism

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

enum class CalcOp(val symbol: String) {
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷")
}

sealed interface CalcAction {
    data class Digit(val d: Char) : CalcAction
    data object Comma : CalcAction
    data class Op(val op: CalcOp) : CalcAction
    data object Equals : CalcAction
    data object Clear : CalcAction
    data object Backspace : CalcAction
    data object ToggleSign : CalcAction
    data object Percent : CalcAction
    data object MemoryClear : CalcAction
    data object MemoryAdd : CalcAction
    data object MemorySub : CalcAction
    data object MemoryRecall : CalcAction
    data class RecallValue(val raw: String) : CalcAction
}

@Immutable
data class HistoryEntry(
    val expression: String,
    val resultRaw: String,
    val time: Long = 0L
)

@Immutable
data class CalcState(
    val tokens: List<String> = emptyList(),
    val input: String = "",
    val justEvaluated: Boolean = false,
    val lastExpression: String? = null,
    val lastOp: CalcOp? = null,
    val lastOperand: String? = null,
    val error: String? = null,
    val memory: Double = 0.0,
    val memorySet: Boolean = false,
    val history: List<HistoryEntry> = emptyList()
)

class CalcEvalException(message: String) : Exception(message)

const val ERR_DIV_ZERO = "Нельзя делить на ноль"
const val ERR_TOO_BIG = "Слишком большое число"

private const val MAX_DIGITS = 15
private const val MAX_HISTORY = 50

private fun parseOp(symbol: String): CalcOp? = when (symbol) {
    "+" -> CalcOp.ADD
    "−" -> CalcOp.SUB
    "×" -> CalcOp.MUL
    "÷" -> CalcOp.DIV
    else -> null
}

fun isOperatorToken(token: String): Boolean = parseOp(token) != null

/** Rounds to 12 significant digits and returns a plain or scientific string with '.' as decimal. */
fun rawString(value: Double): String {
    if (value == 0.0) return "0"
    if (!value.isFinite()) throw CalcEvalException(ERR_TOO_BIG)
    val magnitude = abs(value)
    if (magnitude >= 1e15 || magnitude < 1e-10) {
        val formatted = String.format(Locale.US, "%.9E", value)
        val parts = formatted.split("E")
        var mantissa = parts[0]
        if (mantissa.contains('.')) mantissa = mantissa.trimEnd('0').trimEnd('.')
        val exponent = parts[1].toInt()
        return "${mantissa}E$exponent"
    }
    return BigDecimal(value)
        .round(MathContext(12, RoundingMode.HALF_UP))
        .stripTrailingZeros()
        .toPlainString()
}

private fun evaluateTokens(tokens: List<String>): Double {
    if (tokens.isEmpty()) throw CalcEvalException(ERR_DIV_ZERO)
    if (tokens.size % 2 == 0) throw CalcEvalException(ERR_DIV_ZERO)
    val numbers = ArrayList<Double>((tokens.size + 1) / 2)
    val ops = ArrayList<CalcOp>(tokens.size / 2)
    for (i in tokens.indices) {
        if (i % 2 == 0) {
            numbers.add(tokens[i].toDoubleOrNull() ?: throw CalcEvalException(ERR_DIV_ZERO))
        } else {
            ops.add(parseOp(tokens[i]) ?: throw CalcEvalException(ERR_DIV_ZERO))
        }
    }

    // First pass: multiplication and division.
    val foldedNumbers = ArrayList<Double>()
    val foldedOps = ArrayList<CalcOp>()
    foldedNumbers.add(numbers[0])
    for (i in ops.indices) {
        val op = ops[i]
        val next = numbers[i + 1]
        if (op == CalcOp.MUL || op == CalcOp.DIV) {
            val left = foldedNumbers.removeAt(foldedNumbers.size - 1)
            foldedNumbers.add(applyOp(left, op, next))
        } else {
            foldedOps.add(op)
            foldedNumbers.add(next)
        }
    }

    // Second pass: addition and subtraction, left to right.
    var acc = foldedNumbers[0]
    for (i in foldedOps.indices) {
        acc = applyOp(acc, foldedOps[i], foldedNumbers[i + 1])
    }
    if (!acc.isFinite()) throw CalcEvalException(ERR_TOO_BIG)
    return acc
}

private fun applyOp(a: Double, op: CalcOp, b: Double): Double {
    val result = when (op) {
        CalcOp.ADD -> a + b
        CalcOp.SUB -> a - b
        CalcOp.MUL -> a * b
        CalcOp.DIV -> {
            if (b == 0.0) throw CalcEvalException(ERR_DIV_ZERO)
            a / b
        }
    }
    if (!result.isFinite()) throw CalcEvalException(ERR_TOO_BIG)
    return result
}

private val SUPERSCRIPT_DIGITS = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    '-' to '⁻', '+' to '⁺'
)

private fun superscript(text: String): String = buildString {
    for (c in text) append(SUPERSCRIPT_DIGITS[c] ?: c)
}

/** Formats a raw number for display: comma decimal, optional digit grouping, pretty scientific notation. */
fun formatNumberDisplay(raw: String, grouping: Boolean = true): String {
    if (raw.isEmpty()) return "0"
    if (raw == "-") return "−"
    var body = raw
    val negative = body.startsWith("-")
    if (negative) body = body.substring(1)

    val eIndex = body.indexOf('E').let { if (it < 0) body.indexOf('e') else it }
    if (eIndex >= 0) {
        val mantissaRaw = body.substring(0, eIndex)
        val exponent = body.substring(eIndex + 1)
        return (if (negative) "−" else "") + formatNumberDisplay(mantissaRaw, grouping = false) +
            "×10" + superscript(exponent)
    }

    val dot = body.indexOf('.')
    val intRaw = if (dot >= 0) body.substring(0, dot) else body
    val frac = if (dot >= 0) body.substring(dot + 1) else null
    var intPart = intRaw.trimStart('0')
    if (intPart.isEmpty()) intPart = "0"
    if (grouping && intPart.length > 3) {
        val sb = StringBuilder()
        val first = intPart.length % 3
        if (first > 0) sb.append(intPart, 0, first)
        var i = first
        while (i < intPart.length) {
            if (sb.isNotEmpty()) sb.append('\u2009')
            sb.append(intPart, i, i + 3)
            i += 3
        }
        intPart = sb.toString()
    }
    val sb = StringBuilder()
    if (negative) sb.append('−')
    sb.append(intPart)
    if (frac != null) {
        sb.append(',')
        sb.append(frac)
    }
    return sb.toString()
}

private fun formatExpressionList(tokens: List<String>, grouping: Boolean): String {
    if (tokens.isEmpty()) return ""
    return tokens.joinToString(" ") { token ->
        when {
            isOperatorToken(token) -> token
            token == "-" -> "−"
            else -> formatNumberDisplay(token, grouping)
        }
    }
}

private fun currentExpressionTokens(s: CalcState): List<String> {
    if (s.justEvaluated) return emptyList()
    val parts = ArrayList<String>(s.tokens.size + 1)
    parts.addAll(s.tokens)
    if (s.input.isNotEmpty()) parts.add(s.input)
    return parts
}

/** Big main display text: the expression while typing, the result after equals, or an error. */
fun mainDisplay(s: CalcState, grouping: Boolean = true): String {
    if (s.error != null) return s.error
    if (s.justEvaluated) {
        return formatNumberDisplay(s.input.ifEmpty { "0" }, grouping)
    }
    val parts = currentExpressionTokens(s)
    if (parts.isEmpty()) return "0"
    return formatExpressionList(parts, grouping)
}

/** Small caption above the main display: live preview while typing, expression after equals. */
fun captionDisplay(s: CalcState, grouping: Boolean = true): String {
    if (s.error != null) return s.lastExpression ?: ""
    if (s.justEvaluated) return s.lastExpression ?: ""
    if (s.tokens.isEmpty()) return ""
    val expr = when {
        s.input.isNotEmpty() && s.input != "-" -> s.tokens + s.input
        s.tokens.isNotEmpty() -> s.tokens.dropLast(1)
        else -> emptyList()
    }
    if (expr.size < 3) return ""
    return try {
        "= " + formatNumberDisplay(rawString(evaluateTokens(expr)), grouping)
    } catch (_: CalcEvalException) {
        ""
    }
}

/** The operator waiting for its second operand, used to highlight the selected key. */
fun activeOperator(s: CalcState): CalcOp? {
    if (s.error != null || s.justEvaluated || s.input.isNotEmpty()) return null
    if (s.tokens.isEmpty()) return null
    return parseOp(s.tokens.last())
}

private fun digitCount(raw: String): Int = raw.count { it.isDigit() }

private fun clearEntry(s: CalcState): CalcState =
    s.copy(tokens = emptyList(), input = "", justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null, error = null)

private fun startFreshIfNeeded(s: CalcState): CalcState {
    if (s.error != null || s.justEvaluated) {
        return s.copy(tokens = emptyList(), input = "", justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null, error = null)
    }
    return s
}

private fun pressDigit(s: CalcState, d: Char): CalcState {
    var next = startFreshIfNeeded(s)
    when (next.input) {
        "0" -> next = next.copy(input = d.toString())
        "-0" -> next = next.copy(input = "-$d")
        "-" -> next = next.copy(input = "-$d")
        else -> {
            if (digitCount(next.input) >= MAX_DIGITS) return next
            next = next.copy(input = next.input + d)
        }
    }
    return next
}

private fun pressComma(s: CalcState): CalcState {
    var next = startFreshIfNeeded(s)
    if (next.input == "-") next = next.copy(input = "-0")
    if (next.input.isEmpty()) return next.copy(input = "0.")
    if (next.input.contains('.')) return next
    if (digitCount(next.input) >= MAX_DIGITS) return next
    return next.copy(input = next.input + ".")
}

private fun pressOperator(s: CalcState, op: CalcOp): CalcState {
    if (s.error != null) return s
    if (s.input == "-") return s
    if (s.justEvaluated) {
        if (s.input.isEmpty()) return s
        return s.copy(
            tokens = listOf(s.input, op.symbol),
            input = "",
            justEvaluated = false,
            lastExpression = null,
            lastOp = null,
            lastOperand = null
        )
    }
    if (s.input.isNotEmpty()) {
        return s.copy(tokens = s.tokens + s.input + op.symbol, input = "")
    }
    if (s.tokens.isNotEmpty()) {
        return s.copy(tokens = s.tokens.dropLast(1) + op.symbol)
    }
    return s.copy(tokens = listOf("0", op.symbol), input = "")
}

private fun pressEquals(s: CalcState, now: Long, grouping: Boolean): CalcState {
    if (s.error != null) return s

    // Repeated equals repeats the last binary operation on the current result.
    if (s.tokens.isEmpty() && s.justEvaluated && s.lastOp != null && s.lastOperand != null && s.input.isNotEmpty()) {
        return try {
            val a = s.input.toDoubleOrNull() ?: return s
            val b = s.lastOperand.toDoubleOrNull() ?: return s
            val result = rawString(applyOp(a, s.lastOp, b))
            val expr = "${formatNumberDisplay(s.input, grouping)} ${s.lastOp.symbol} ${formatNumberDisplay(s.lastOperand, grouping)} ="
            val entry = HistoryEntry(expr, result, now)
            s.copy(
                input = result,
                justEvaluated = true,
                lastExpression = expr,
                history = (listOf(entry) + s.history).take(MAX_HISTORY)
            )
        } catch (e: CalcEvalException) {
            s.copy(error = e.message ?: ERR_TOO_BIG, tokens = emptyList(), input = "", justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null)
        }
    }

    var parts = ArrayList<String>(s.tokens.size + 1)
    parts.addAll(s.tokens)
    if (s.input.isNotEmpty() && s.input != "-") parts.add(s.input)
    while (parts.isNotEmpty() && isOperatorToken(parts.last())) parts.removeAt(parts.size - 1)
    if (parts.isEmpty()) return s

    val hasOps = parts.size > 1
    val exprText = if (hasOps) formatExpressionList(parts, grouping) + " =" else null
    val lastOp = if (hasOps) parseOp(parts[parts.size - 2]) else null
    val lastOperand = if (hasOps) parts.last() else null

    return try {
        val result = rawString(evaluateTokens(parts))
        val entry = if (exprText != null) HistoryEntry(exprText, result, now) else null
        s.copy(
            tokens = emptyList(),
            input = result,
            justEvaluated = true,
            lastExpression = exprText,
            lastOp = lastOp,
            lastOperand = lastOperand,
            error = null,
            history = if (entry != null) (listOf(entry) + s.history).take(MAX_HISTORY) else s.history
        )
    } catch (e: CalcEvalException) {
        s.copy(
            tokens = emptyList(),
            input = "",
            justEvaluated = false,
            lastExpression = exprText,
            lastOp = null,
            lastOperand = null,
            error = e.message ?: ERR_TOO_BIG
        )
    }
}

private fun pressPercent(s: CalcState): CalcState {
    if (s.error != null) return s
    var tokens = s.tokens
    var input = s.input
    if (s.justEvaluated) {
        tokens = emptyList()
    }
    if (input == "-") return s
    if (input.isEmpty()) {
        if (tokens.isNotEmpty()) return s
        return s.copy(input = "0", justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null)
    }
    val value = input.toDoubleOrNull() ?: return s
    return try {
        val lastOp = if (tokens.isNotEmpty()) parseOp(tokens.last()) else null
        val operand = when (lastOp) {
            CalcOp.ADD, CalcOp.SUB -> {
                val baseTokens = tokens.dropLast(1)
                val base = if (baseTokens.isEmpty()) 0.0 else evaluateTokens(baseTokens)
                base * value / 100.0
            }
            else -> value / 100.0
        }
        s.copy(
            tokens = tokens,
            input = rawString(operand),
            justEvaluated = false,
            lastExpression = null,
            lastOp = null,
            lastOperand = null,
            error = null
        )
    } catch (e: CalcEvalException) {
        s.copy(tokens = emptyList(), input = "", justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null, error = e.message ?: ERR_TOO_BIG)
    }
}

private fun pressToggleSign(s: CalcState): CalcState {
    if (s.error != null) return s
    var next = s
    when {
        next.input == "-" -> next = next.copy(input = "")
        next.input.isEmpty() -> next = next.copy(
            input = "-",
            justEvaluated = false,
            lastExpression = null,
            lastOp = null,
            lastOperand = null
        )
        next.input == "0" || next.input == "0." -> return next
        next.input.startsWith("-") -> next = next.copy(input = next.input.substring(1))
        else -> next = next.copy(input = "-" + next.input)
    }
    if (next.justEvaluated) {
        next = next.copy(lastExpression = null, lastOp = null, lastOperand = null)
    }
    return next
}

private fun pressBackspace(s: CalcState): CalcState {
    if (s.error != null) return clearEntry(s)
    if (s.justEvaluated) {
        val trimmed = if (s.input.length > 1) s.input.dropLast(1) else ""
        if (trimmed == "-") return s.copy(input = "", justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null)
        return s.copy(input = trimmed, justEvaluated = false, lastExpression = null, lastOp = null, lastOperand = null)
    }
    if (s.input.isNotEmpty()) {
        return s.copy(input = s.input.dropLast(1))
    }
    if (s.tokens.isNotEmpty()) {
        val withoutOp = s.tokens.dropLast(1)
        val lastNumber = withoutOp.last()
        return s.copy(tokens = withoutOp.dropLast(1), input = lastNumber, lastExpression = null)
    }
    return s
}

private fun displayedValue(s: CalcState): Double? {
    if (s.error != null) return null
    if (s.justEvaluated) return s.input.toDoubleOrNull() ?: 0.0
    if (s.tokens.isNotEmpty()) {
        val expr = if (s.input.isNotEmpty() && s.input != "-") s.tokens + s.input else s.tokens.dropLast(1)
        if (expr.isEmpty()) return 0.0
        return try {
            evaluateTokens(expr)
        } catch (_: CalcEvalException) {
            null
        }
    }
    if (s.input.isNotEmpty() && s.input != "-") return s.input.toDoubleOrNull() ?: 0.0
    return 0.0
}

private fun pressMemoryAdd(s: CalcState, sign: Double): CalcState {
    val value = displayedValue(s) ?: return s
    if (!value.isFinite()) return s
    return s.copy(memory = s.memory + sign * value, memorySet = true)
}

private fun pressMemoryRecall(s: CalcState): CalcState {
    if (!s.memorySet) return s
    val raw = try {
        rawString(s.memory)
    } catch (_: CalcEvalException) {
        return s
    }
    val evaluated = s.justEvaluated
    return s.copy(
        tokens = if (evaluated) emptyList() else s.tokens,
        input = raw,
        justEvaluated = evaluated,
        lastExpression = if (evaluated) null else s.lastExpression,
        lastOp = if (evaluated) null else s.lastOp,
        lastOperand = if (evaluated) null else s.lastOperand,
        error = null
    )
}

fun reduce(state: CalcState, action: CalcAction, now: Long = System.currentTimeMillis(), grouping: Boolean = true): CalcState {
    return when (action) {
        is CalcAction.Digit -> pressDigit(state, action.d)
        CalcAction.Comma -> pressComma(state)
        is CalcAction.Op -> pressOperator(state, action.op)
        CalcAction.Equals -> pressEquals(state, now, grouping)
        CalcAction.Clear -> CalcState(memory = state.memory, memorySet = state.memorySet, history = state.history)
        CalcAction.Backspace -> pressBackspace(state)
        CalcAction.ToggleSign -> pressToggleSign(state)
        CalcAction.Percent -> pressPercent(state)
        CalcAction.MemoryClear -> state.copy(memory = 0.0, memorySet = false)
        CalcAction.MemoryAdd -> pressMemoryAdd(state, 1.0)
        CalcAction.MemorySub -> pressMemoryAdd(state, -1.0)
        CalcAction.MemoryRecall -> pressMemoryRecall(state)
        is CalcAction.RecallValue -> state.copy(
            tokens = emptyList(),
            input = action.raw,
            justEvaluated = true,
            lastExpression = null,
            lastOp = null,
            lastOperand = null,
            error = null
        )
    }
}
