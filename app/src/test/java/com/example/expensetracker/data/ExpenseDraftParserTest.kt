package com.example.expensetracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseDraftParserTest {
    @Test
    fun parsesValidDraftAndDecodesText() {
        val draft = ExpenseDraftParser.parse(
            "expensetracker://expense/new?title=Lunch%20with%20team&amount=120.5&category=Food&note=Paid%20by%20cash"
        )

        assertEquals(ExpenseDraft("Lunch with team", 120.5, "Food", "Paid by cash"), draft)
    }

    @Test
    fun rejectsMissingOrInvalidRequiredFields() {
        assertNull(ExpenseDraftParser.parse(null))
        assertNull(ExpenseDraftParser.parse("expensetracker://expense/new?title=Lunch&amount=-1&category=Food"))
        assertNull(ExpenseDraftParser.parse("expensetracker://expense/new?title=Lunch&amount=10&category=Unknown"))
        assertNull(ExpenseDraftParser.parse("https://example.com/expense/new?title=Lunch&amount=10&category=Food"))
    }

    @Test
    fun rejectsNonFiniteAmountsAndOversizedNotes() {
        assertNull(ExpenseDraftParser.parse("expensetracker://expense/new?title=Lunch&amount=NaN&category=Food"))
        val longNote = "x".repeat(501)
        assertNull(ExpenseDraftParser.parse("expensetracker://expense/new?title=Lunch&amount=10&category=Food&note=$longNote"))
    }
}
