package com.example.expensetracker.data

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/** A validated expense proposal received from an external client or an assistant. */
data class ExpenseDraft(
    val title: String,
    val amount: Double,
    val category: String,
    val note: String = ""
) {
    fun toExpense() = Expense(
        title = title,
        amount = amount,
        category = category,
        note = note
    )
}

/** Shared validation for drafts arriving from Flutter and the hosted assistant. */
object ExpenseDraftValidator {
    fun create(title: String?, amount: Double, category: String?, note: String? = null): ExpenseDraft? {
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() && it.length <= 100 } ?: return null
        if (!amount.isFinite() || amount <= 0.0) return null
        val cleanCategory = category?.takeIf { it in categories } ?: return null
        val cleanNote = note.orEmpty().trim().takeIf { it.length <= 500 } ?: return null
        return ExpenseDraft(cleanTitle, amount, cleanCategory, cleanNote)
    }
}

/** Parses and validates the intentionally small Flutter-to-Android deep-link contract. */
object ExpenseDraftParser {
    private const val MAX_URI_LENGTH = 2_048
    fun parse(rawUri: String?): ExpenseDraft? {
        if (rawUri.isNullOrBlank() || rawUri.length > MAX_URI_LENGTH) return null

        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return null
        if (uri.scheme != "expensetracker" || uri.host != "expense" || uri.path != "/new") return null

        val values = runCatching {
            uri.rawQuery.orEmpty().split('&')
                .filter(String::isNotBlank)
                .associate { pair ->
                    val parts = pair.split('=', limit = 2)
                    val key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name())
                    val value = URLDecoder.decode(parts.getOrElse(1) { "" }, StandardCharsets.UTF_8.name())
                    key to value
                }
        }.getOrNull() ?: return null

        val amount = values["amount"]?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
            ?: return null
        return ExpenseDraftValidator.create(
            title = values["title"],
            amount = amount,
            category = values["category"],
            note = values["note"]
        )
    }
}
