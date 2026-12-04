package com.example.expensetracker.agent

import com.example.expensetracker.data.ExpenseDraft
import com.example.expensetracker.data.ExpenseDraftValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ExpenseAssistantResponse(
    val draft: ExpenseDraft?,
    val message: String
)

class ExpenseAssistantClient(private val baseUrl: String, private val appToken: String = "") {
    suspend fun propose(message: String, currency: String): ExpenseAssistantResponse = withContext(Dispatchers.IO) {
        require(message.isNotBlank() && message.length <= 1_000) { "Enter a request up to 1,000 characters." }

        val connection = (URL("${baseUrl.trimEnd('/')}/v1/expense-assistant").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 60_000 // backend may retry Gemini on 503 before answering
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (appToken.isNotBlank()) setRequestProperty("X-App-Token", appToken)
        }

        try {
            val requestBody = JSONObject().put("message", message.trim()).put("currency", currency).toString()
            connection.outputStream.use { it.write(requestBody.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (status !in 200..299) {
                val detail = json?.optString("detail")?.takeIf(String::isNotBlank)
                    ?: "The assistant service is unavailable."
                throw IllegalStateException(detail)
            }
            val draftJson = json?.optJSONObject("draft")
            val draft = draftJson?.let {
                val amount = it.optDouble("amount", Double.NaN)
                ExpenseDraftValidator.create(
                    title = it.optString("title"),
                    amount = amount,
                    category = it.optString("category"),
                    note = it.optString("note")
                ) ?: throw IllegalStateException("The assistant returned an invalid expense draft. Please try again.")
            }
            ExpenseAssistantResponse(
                draft = draft,
                message = json?.optString("message")?.takeIf(String::isNotBlank)
                    ?: "Review the response and try again."
            )
        } finally {
            connection.disconnect()
        }
    }
}
