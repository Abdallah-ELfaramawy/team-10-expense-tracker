package com.example.expensetracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseDraftValidatorTest {
    @Test
    fun trimsAndAcceptsAValidAssistantDraft() {
        assertEquals(
            ExpenseDraft("Coffee", 45.5, "Food", "with a friend"),
            ExpenseDraftValidator.create("  Coffee ", 45.5, "Food", " with a friend ")
        )
    }

    @Test
    fun rejectsMissingTitleAndUnsupportedCategory() {
        assertNull(ExpenseDraftValidator.create("  ", 10.0, "Food"))
        assertNull(ExpenseDraftValidator.create("Taxi", 10.0, "Travel"))
    }

    @Test
    fun rejectsNonPositiveOrNonFiniteAmounts() {
        assertNull(ExpenseDraftValidator.create("Taxi", 0.0, "Transport"))
        assertNull(ExpenseDraftValidator.create("Taxi", -1.0, "Transport"))
        assertNull(ExpenseDraftValidator.create("Taxi", Double.NaN, "Transport"))
        assertNull(ExpenseDraftValidator.create("Taxi", Double.POSITIVE_INFINITY, "Transport"))
    }

    @Test
    fun rejectsOversizedAssistantFields() {
        assertNull(ExpenseDraftValidator.create("x".repeat(101), 10.0, "Food"))
        assertNull(ExpenseDraftValidator.create("Lunch", 10.0, "Food", "x".repeat(501)))
    }
}
