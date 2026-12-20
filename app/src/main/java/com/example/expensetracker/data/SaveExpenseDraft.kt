package com.example.expensetracker.data

/** Persists a reviewed draft. The caller must invoke this only after user confirmation. */
class SaveExpenseDraft(private val dao: ExpenseDao) {
    suspend operator fun invoke(draft: ExpenseDraft) {
        val validated = ExpenseDraftValidator.create(
            title = draft.title,
            amount = draft.amount,
            category = draft.category,
            note = draft.note
        ) ?: throw IllegalArgumentException("Expense draft is invalid.")
        dao.upsert(validated.toExpense())
    }
}
