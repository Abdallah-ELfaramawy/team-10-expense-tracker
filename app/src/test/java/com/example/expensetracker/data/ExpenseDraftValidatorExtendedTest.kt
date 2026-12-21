package com.example.expensetracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseDraftValidatorExtendedTest {

    private fun create(
        title: String = "Lunch",
        amount: Double = 120.0,
        category: String = "Food",
        note: String = "Team meal"
    ) = ExpenseDraftValidator.create(title, amount, category, note)

    @Test
    fun create_validInput_returnsDraft() {
        val draft = create()

        assertNotNull(draft)
        assertEquals("Lunch", draft!!.title)
        assertEquals(120.0, draft.amount, 0.0)
        assertEquals("Food", draft.category)
        assertEquals("Team meal", draft.note)
    }

    @Test
    fun create_trimsTitleAndNote() {
        val draft = create(title = "  Lunch  ", note = "  Team meal  ")

        assertEquals("Lunch", draft!!.title)
        assertEquals("Team meal", draft.note)
    }

    @Test
    fun create_blankTitle_returnsNull() {
        assertNull(create(title = ""))
        assertNull(create(title = "   "))
    }

    @Test
    fun create_titleLengthBoundary() {
        assertNotNull(create(title = "a".repeat(100)))
        assertNull(create(title = "a".repeat(101)))
    }

    @Test
    fun create_nonPositiveAmount_returnsNull() {
        assertNull(create(amount = 0.0))
        assertNull(create(amount = -5.0))
    }

    @Test
    fun create_nonFiniteAmount_returnsNull() {
        assertNull(create(amount = Double.NaN))
        assertNull(create(amount = Double.POSITIVE_INFINITY))
    }

    @Test
    fun create_unknownCategory_returnsNull() {
        assertNull(create(category = "Unknown"))
        assertNull(create(category = ""))
    }

    @Test
    fun create_everySupportedCategory_isAccepted() {
        categories.forEach { category ->
            assertNotNull("Category $category should be accepted", create(category = category))
        }
    }

    @Test
    fun create_emptyNote_isAllowed() {
        assertEquals("", create(note = "")!!.note)
    }

    @Test
    fun create_noteLengthBoundary() {
        assertNotNull(create(note = "a".repeat(500)))
        assertNull(create(note = "a".repeat(501)))
    }
}