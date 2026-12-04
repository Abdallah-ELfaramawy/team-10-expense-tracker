package com.example.expensetracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.expensetracker.agent.ExpenseAssistantResponse
import kotlinx.coroutines.launch

@Composable
fun ExpenseAssistantDialog(
    onDismiss: () -> Unit,
    onGenerate: suspend (String) -> ExpenseAssistantResponse,
    onDraftReady: (ExpenseAssistantResponse) -> Unit
) {
    var request by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
        title = { Text("Expense assistant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Describe one expense. The assistant will prepare a draft for you to review; it cannot save it by itself.")
                OutlinedTextField(
                    value = request,
                    onValueChange = { request = it.take(1_000) },
                    label = { Text("For example: Lunch for 120 EGP") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = { consent = it })
                    Text(
                        "Send this request to the configured AI service. Avoid sensitive details.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (busy) CircularProgressIndicator(Modifier.padding(8.dp))
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && consent && request.isNotBlank(),
                onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        try {
                            val response = onGenerate(request.trim())
                            if (response.draft != null) onDraftReady(response)
                            else message = response.message
                        } catch (error: Exception) {
                            message = error.message ?: "Could not reach the assistant service."
                        } finally {
                            busy = false
                        }
                    }
                }
            ) { Text("Prepare draft") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        }
    )
}
