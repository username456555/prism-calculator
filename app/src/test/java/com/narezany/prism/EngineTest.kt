package com.narezany.prism

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {

    private fun run(actions: List<CalcAction>, start: CalcState = CalcState()): CalcState =
        actions.fold(start) { acc, action -> reduce(acc, action, now = 1000L, grouping = true) }

    private fun digits(text: String): List<CalcAction> = text.map { c ->
        if (c == '.') CalcAction.Comma else CalcAction.Digit(c)
    }

    @Test
    fun additionEvaluatesAndRecordsHistory() {
        val s = run(digits("1") + CalcAction.Op(CalcOp.ADD) + digits("2") + CalcAction.Equals)
        assertEquals("3", s.input)
        assertTrue(s.justEvaluated)
        assertEquals("3", mainDisplay(s))
        assertEquals("1 + 2 =", s.lastExpression)
        assertEquals(1, s.history.size)
        assertEquals("3", s.history[0].resultRaw)
        assertEquals("1 + 2 =", s.history[0].expression)
    }

    @Test
    fun multiplicationHasPrecedenceOverAddition() {
        val s = run(digits("2") + CalcAction.Op(CalcOp.ADD) + digits("3") + CalcAction.Op(CalcOp.MUL) + digits("4") + CalcAction.Equals)
        assertEquals("14", s.input)
    }

    @Test
    fun decimalCommaWorks() {
        val s = run(digits("1.5") + CalcAction.Op(CalcOp.MUL) + digits("2") + CalcAction.Equals)
        assertEquals("3", s.input)
        assertEquals("3", mainDisplay(s))
    }

    @Test
    fun percentOfBaseIsAdded() {
        val s = run(digits("200") + CalcAction.Op(CalcOp.ADD) + digits("10") + CalcAction.Percent)
        assertEquals("20", s.input)
        val done = reduce(s, CalcAction.Equals, now = 1000L)
        assertEquals("220", done.input)
    }

    @Test
    fun percentInMultiplicationIsSimpleFraction() {
        val s = run(digits("200") + CalcAction.Op(CalcOp.MUL) + digits("10") + CalcAction.Percent)
        assertEquals("0.1", s.input)
        val done = reduce(s, CalcAction.Equals, now = 1000L)
        assertEquals("20", done.input)
    }

    @Test
    fun standalonePercentDividesByHundred() {
        val s = run(digits("50") + CalcAction.Percent)
        assertEquals("0.5", s.input)
        assertEquals("0,5", mainDisplay(s))
    }

    @Test
    fun repeatedEqualsRepeatsLastOperation() {
        val s1 = run(digits("5") + CalcAction.Op(CalcOp.ADD) + digits("3") + CalcAction.Equals)
        assertEquals("8", s1.input)
        val s2 = reduce(s1, CalcAction.Equals, now = 2000L)
        assertEquals("11", s2.input)
        val s3 = reduce(s2, CalcAction.Equals, now = 3000L)
        assertEquals("14", s3.input)
        assertEquals(3, s3.history.size)
    }

    @Test
    fun divisionByZeroShowsErrorAndNextDigitStartsFresh() {
        val s = run(digits("8") + CalcAction.Op(CalcOp.DIV) + digits("0") + CalcAction.Equals)
        assertEquals(ERR_DIV_ZERO, s.error)
        assertEquals(ERR_DIV_ZERO, mainDisplay(s))
        val fresh = reduce(s, CalcAction.Digit('7'), now = 1000L)
        assertNull(fresh.error)
        assertEquals("7", fresh.input)
        assertFalse(fresh.justEvaluated)
    }

    @Test
    fun backspaceRemovesDigitAndRestoresOperand() {
        val s = run(digits("123") + CalcAction.Backspace)
        assertEquals("12", s.input)
        val s2 = run(digits("12") + CalcAction.Op(CalcOp.ADD) + CalcAction.Backspace)
        assertEquals("12", s2.input)
        assertTrue(s2.tokens.isEmpty())
    }

    @Test
    fun toggleSignFlipsInput() {
        val s = run(digits("5") + CalcAction.ToggleSign)
        assertEquals("-5", s.input)
        assertEquals("−5", mainDisplay(s))
        val back = reduce(s, CalcAction.ToggleSign)
        assertEquals("5", back.input)
    }

    @Test
    fun clearKeepsMemoryAndHistory() {
        val start = CalcState(memory = 42.0, memorySet = true, history = listOf(HistoryEntry("1 + 1 =", "2")))
        val s = run(digits("99") + CalcAction.Clear, start)
        assertEquals("", s.input)
        assertTrue(s.tokens.isEmpty())
        assertEquals(42.0, s.memory, 0.0)
        assertTrue(s.memorySet)
        assertEquals(1, s.history.size)
    }

    @Test
    fun memoryAddSubRecallClear() {
        var s = run(digits("10") + CalcAction.MemoryAdd)
        assertEquals(10.0, s.memory, 0.0)
        assertTrue(s.memorySet)
        s = run(listOf(CalcAction.Clear) + digits("5") + CalcAction.MemorySub, s)
        assertEquals(5.0, s.memory, 0.0)
        s = run(listOf(CalcAction.Clear, CalcAction.MemoryRecall), s)
        assertEquals("5", s.input)
        s = reduce(s, CalcAction.MemoryClear)
        assertFalse(s.memorySet)
        assertEquals(0.0, s.memory, 0.0)
    }

    @Test
    fun activeOperatorHighlightsWaitingOperator() {
        val s = run(digits("5") + CalcAction.Op(CalcOp.MUL))
        assertEquals(CalcOp.MUL, activeOperator(s))
        val afterDigit = reduce(s, CalcAction.Digit('2'))
        assertNull(activeOperator(afterDigit))
    }

    @Test
    fun recallValueSetsResultDirectly() {
        val s = reduce(CalcState(), CalcAction.RecallValue("12.5"))
        assertTrue(s.justEvaluated)
        assertEquals("12,5", mainDisplay(s))
    }

    @Test
    fun emptyEqualsDoesNothing() {
        val s = reduce(CalcState(), CalcAction.Equals, now = 1000L)
        assertEquals(CalcState(), s)
    }

    @Test
    fun captionPreviewsIntermediateResult() {
        val s = run(digits("2") + CalcAction.Op(CalcOp.ADD) + digits("3"))
        assertEquals("= 5", captionDisplay(s))
    }

    @Test
    fun formattingGroupsDigitsAndUsesComma() {
        assertEquals("1\u2009234\u2009567,89", formatNumberDisplay("1234567.89"))
        assertEquals("1234567,89", formatNumberDisplay("1234567.89", grouping = false))
        assertEquals("−1\u2009234", formatNumberDisplay("-1234"))
        assertEquals("0,5", formatNumberDisplay("0.5"))
        assertEquals("1×10¹⁶", formatNumberDisplay("1E16"))
    }

    @Test
    fun rawStringRoundsFloatingPointNoise() {
        assertEquals("0.3", rawString(0.1 + 0.2))
        assertEquals("0.333333333333", rawString(1.0 / 3.0))
        assertEquals("0", rawString(0.0))
    }

    @Test
    fun maxDigitsLimit() {
        val s = run(digits("12345678901234567890"))
        assertEquals("123456789012345", s.input)
    }
}
