package com.example.expensetracker.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.mock

class SaveExpenseDraftTest {
    @Test
    fun savesOnlyTheValidatedDraftProvidedAfterConfirmation() = runBlocking {
        val dao = mock(ExpenseDao::class.java)
        val useCase = SaveExpenseDraft(dao)
        val draft = ExpenseDraft("Lunch", 120.0, "Food", "Team meeting")

        useCase(draft)

        val calls = mockingDetails(dao).invocations
        assertEquals(1, calls.size)
        assertEquals("upsert", calls.single().method.name)
        // A suspend call also receives a Continuation, so the expense is the first argument.
        val saved = calls.single().arguments.first() as Expense
        assertEquals("Lunch", saved.title)
        assertEquals(120.0, saved.amount, 0.0)
        assertEquals("Food", saved.category)
        assertEquals("Team meeting", saved.note)
        assertTrue(saved.date > 0L)
    }

    @Test
    fun invalidDraftIsRejectedWithoutCallingDao() = runBlocking {
        val dao = mock(ExpenseDao::class.java)
        val useCase = SaveExpenseDraft(dao)

        try {
            useCase(ExpenseDraft(" ", -5.0, "Unknown"))
            fail("Expected an invalid draft to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: invalid input must never reach Room.
        }

        assertTrue(mockingDetails(dao).invocations.isEmpty())
    }
}
