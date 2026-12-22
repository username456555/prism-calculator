package com.narezany.prism

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConvertersTest {

    private fun unit(id: String) = UNIT_CATEGORIES.flatMap { it.units }.first { it.id == id }
    private fun currency(code: String) = CURRENCIES.first { it.code == code }

    @Test
    fun lengthConversion() {
        assertEquals(1000.0, convertUnits(1.0, unit("km"), unit("m")), 1e-9)
        assertEquals(1609.344, convertUnits(1.0, unit("mi"), unit("m")), 1e-9)
    }

    @Test
    fun temperatureConversion() {
        assertEquals(212.0, convertUnits(100.0, unit("C"), unit("F")), 1e-9)
        assertEquals(0.0, convertUnits(32.0, unit("F"), unit("C")), 1e-9)
        assertEquals(273.15, convertUnits(0.0, unit("C"), unit("K")), 1e-9)
    }

    @Test
    fun dataConversion() {
        assertEquals(1024.0, convertUnits(1.0, unit("KB"), unit("B")), 1e-9)
        assertEquals(1.0, convertUnits(1024.0, unit("MB"), unit("GB")), 1e-9)
    }

    @Test
    fun currencyConversionIsConsistent() {
        val usdToEur = convertCurrency(100.0, currency("USD"), currency("EUR"))
        assertEquals(100.0 / 1.16, usdToEur, 1e-9)
        val roundTrip = convertCurrency(usdToEur, currency("EUR"), currency("USD"))
        assertEquals(100.0, roundTrip, 1e-9)
    }

    @Test
    fun amountParsingAndFormatting() {
        assertEquals(1234.5, parseAmount("1 234,5")!!, 1e-9)
        assertNull(parseAmount("abc"))
        assertEquals("1\u2009234,5", formatConversion(1234.5))
        assertEquals("—", formatConversion(Double.NaN))
    }

    @Test
    fun amountInputFilter() {
        assertEquals("12,34", filterAmountInput("", "12,3a4"))
        assertEquals("-5,5", filterAmountInput("", "-5.5"))
        assertEquals("5,5", filterAmountInput("", "-5.5", allowNegative = false))
        assertEquals("12,34", filterAmountInput("", "12,3,4"))
    }
}
