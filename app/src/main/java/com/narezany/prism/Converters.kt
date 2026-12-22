package com.narezany.prism

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

data class UnitDef(
    val id: String,
    val name: String,
    val symbol: String,
    val factor: Double = 1.0,
    val temperature: Boolean = false
)

data class UnitCategory(
    val id: String,
    val title: String,
    val units: List<UnitDef>
)

val UNIT_CATEGORIES = listOf(
    UnitCategory(
        id = "length",
        title = "Длина",
        units = listOf(
            UnitDef("m", "Метр", "м", 1.0),
            UnitDef("km", "Километр", "км", 1000.0),
            UnitDef("cm", "Сантиметр", "см", 0.01),
            UnitDef("mm", "Миллиметр", "мм", 0.001),
            UnitDef("mi", "Миля", "миля", 1609.344),
            UnitDef("ft", "Фут", "фут", 0.3048),
            UnitDef("in", "Дюйм", "дюйм", 0.0254)
        )
    ),
    UnitCategory(
        id = "mass",
        title = "Масса",
        units = listOf(
            UnitDef("kg", "Килограмм", "кг", 1.0),
            UnitDef("g", "Грамм", "г", 0.001),
            UnitDef("t", "Тонна", "т", 1000.0),
            UnitDef("lb", "Фунт", "фунт", 0.45359237),
            UnitDef("oz", "Унция", "унц", 0.028349523125)
        )
    ),
    UnitCategory(
        id = "temp",
        title = "Температура",
        units = listOf(
            UnitDef("C", "Цельсий", "°C", temperature = true),
            UnitDef("F", "Фаренгейт", "°F", temperature = true),
            UnitDef("K", "Кельвин", "K", temperature = true)
        )
    ),
    UnitCategory(
        id = "data",
        title = "Данные",
        units = listOf(
            UnitDef("B", "Байт", "Б", 1.0),
            UnitDef("KB", "Килобайт", "КБ", 1024.0),
            UnitDef("MB", "Мегабайт", "МБ", 1048576.0),
            UnitDef("GB", "Гигабайт", "ГБ", 1073741824.0),
            UnitDef("TB", "Терабайт", "ТБ", 1099511627776.0)
        )
    )
)

fun convertUnits(value: Double, from: UnitDef, to: UnitDef): Double {
    if (from.temperature || to.temperature) {
        val celsius = when (from.id) {
            "C" -> value
            "F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        return when (to.id) {
            "C" -> celsius
            "F" -> celsius * 9.0 / 5.0 + 32.0
            "K" -> celsius + 273.15
            else -> celsius
        }
    }
    return value * from.factor / to.factor
}

data class CurrencyDef(
    val code: String,
    val name: String,
    val symbol: String,
    val usdPerUnit: Double
)

/** Indicative offline rates; not live market data. */
val CURRENCIES = listOf(
    CurrencyDef("RUB", "Российский рубль", "₽", 0.0108),
    CurrencyDef("USD", "Доллар США", "$", 1.0),
    CurrencyDef("EUR", "Евро", "€", 1.16),
    CurrencyDef("CNY", "Юань", "¥", 0.138),
    CurrencyDef("KZT", "Тенге", "₸", 0.00208),
    CurrencyDef("BYN", "Белорусский рубль", "Br", 0.305),
    CurrencyDef("TRY", "Турецкая лира", "₺", 0.025),
    CurrencyDef("GBP", "Фунт стерлингов", "£", 1.34),
    CurrencyDef("AED", "Дирхам ОАЭ", "د.إ", 0.2723)
)

fun convertCurrency(value: Double, from: CurrencyDef, to: CurrencyDef): Double =
    value * from.usdPerUnit / to.usdPerUnit

fun parseAmount(text: String): Double? =
    text.trim()
        .replace(',', '.')
        .replace("\u2009", "")
        .replace("\u00A0", "")
        .replace(" ", "")
        .toDoubleOrNull()

fun formatConversion(value: Double, grouping: Boolean = true): String {
    if (!value.isFinite()) return "—"
    if (value == 0.0) return "0"
    val magnitude = abs(value)
    val raw = if (magnitude >= 1e12 || magnitude < 1e-6) {
        val formatted = String.format(Locale.US, "%.6E", value)
        val parts = formatted.split("E")
        var mantissa = parts[0]
        if (mantissa.contains('.')) mantissa = mantissa.trimEnd('0').trimEnd('.')
        "${mantissa}E${parts[1].toInt()}"
    } else {
        BigDecimal(value)
            .round(MathContext(9, RoundingMode.HALF_UP))
            .stripTrailingZeros()
            .toPlainString()
    }
    return formatNumberDisplay(raw, grouping)
}

/** Filters raw amount text while typing: digits, one comma and a leading minus (for temperatures). */
fun filterAmountInput(old: String, incoming: String, allowNegative: Boolean = true): String {
    val cleaned = incoming.replace('.', ',').replace(" ", "")
    var minus = false
    var body = cleaned
    if (allowNegative && body.startsWith("-")) {
        minus = true
        body = body.substring(1)
    }
    val sb = StringBuilder()
    var hasComma = false
    for (c in body) {
        when {
            c.isDigit() -> if (sb.length < 14) sb.append(c)
            c == ',' && !hasComma -> {
                hasComma = true
                sb.append(c)
            }
        }
    }
    if (sb.isEmpty() && !hasComma) return if (minus) "-" else ""
    return (if (minus) "-" else "") + sb
}
