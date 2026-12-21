package com.example.expensetracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseDraftParserExtendedTest {

    private val base = "expensetracker://expense/new"

    @Test
    fun parse_validUri_returnsFullDraft() {
        val draft = ExpenseDraftParser.parse(
            "$base?title=Lunch&amount=120.5&category=Food&note=Team%20meal"
        )

        assertNotNull(draft)
        assertEquals("Lunch", draft!!.title)
        assertEquals(120.5, draft.amount, 0.0001)
        assertEquals("Food", draft.category)
        assertEquals("Team meal", draft.note)
    }

    @Test
    fun parse_encodedSpecialCharacters_areDecoded() {
        val draft = ExpenseDraftParser.parse(
            "$base?title=Lunch%20%26%20tea&amount=50&category=Food&note=Paid%20by%20cash%20%26%20card"
        )

        assertEquals("Lunch & tea", draft!!.title)
        assertEquals("Paid by cash & card", draft.note)
    }

    @Test
    fun parse_arabicEncodedTitle_isDecoded() {
        val draft = ExpenseDraftParser.parse(
            "$base?title=%D8%BA%D8%AF%D8%A7%D8%A1&amount=50&category=Food"
        )

        assertEquals("غداء", draft!!.title)
    }

    @Test
    fun parse_missingNote_usesEmptyNote() {
        val draft = ExpenseDraftParser.parse("$base?title=Taxi&amount=80&category=Transport")

        assertEquals("", draft!!.note)
    }

    @Test
    fun parse_missingTitle_returnsNull() {
        assertNull(ExpenseDraftParser.parse("$base?amount=10&category=Food"))
    }

    @Test
    fun parse_missingAmount_returnsNull() {
        assertNull(ExpenseDraftParser.parse("$base?title=Lunch&category=Food"))
    }

    @Test
    fun parse_nonNumericAmount_returnsNull() {
        assertNull(ExpenseDraftParser.parse("$base?title=Lunch&amount=abc&category=Food"))
    }

    @Test
    fun parse_nonPositiveAmount_returnsNull() {
        assertNull(ExpenseDraftParser.parse("$base?title=Lunch&amount=0&category=Food"))
        assertNull(ExpenseDraftParser.parse("$base?title=Lunch&amount=-5&category=Food"))
    }

    @Test
    fun parse_unknownCategory_returnsNull() {
        assertNull(ExpenseDraftParser.parse("$base?title=Lunch&amount=10&category=Unknown"))
    }

    @Test
    fun parse_wrongScheme_returnsNull() {
        assertNull(ExpenseDraftParser.parse("https://expense/new?title=Lunch&amount=10&category=Food"))
    }

    @Test
    fun parse_wrongHost_returnsNull() {
        assertNull(ExpenseDraftParser.parse("expensetracker://other/new?title=Lunch&amount=10&category=Food"))
    }

    @Test
    fun parse_wrongPath_returnsNull() {
        assertNull(ExpenseDraftParser.parse("expensetracker://expense/edit?title=Lunch&amount=10&category=Food"))
    }

    @Test
    fun parse_nullOrMalformedInput_returnsNull() {
        assertNull(ExpenseDraftParser.parse(null))
        assertNull(ExpenseDraftParser.parse(""))
        assertNull(ExpenseDraftParser.parse("not a uri at all"))
    }
}