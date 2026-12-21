package com.example.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.ui.ExpenseDialog
import com.example.expensetracker.ui.ExpenseTheme
import com.example.expensetracker.ui.formatDate
import com.example.expensetracker.ui.formatMoney
import com.example.expensetracker.ui.openNearbyAtm
import com.example.expensetracker.ui.shareText

class DetailsActivity : ComponentActivity() {
    companion object { const val EXTRA_ID = "expense_id" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Read the extra sent by the explicit intent
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        setContent { ExpenseTheme { DetailsScreen(id, onBack = { finish() }) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(id: Long, onBack: () -> Unit, vm: ExpenseViewModel = viewModel()) {
    val context = LocalContext.current
    val expense by remember(id) { vm.observe(id) }.collectAsStateWithLifecycle(initialValue = null)
    val currency by vm.currency.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Expense details", style = MaterialTheme.typography.titleLarge) },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val e = expense
        if (e == null) {
            Text("Expense not found", Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("EXPENSE", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(e.title, style = MaterialTheme.typography.headlineSmall)
                    Text(formatMoney(e.amount, currency), style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Category", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(e.category, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Date", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDate(e.date), style = MaterialTheme.typography.labelLarge)
                    }
                    if (e.note.isNotBlank()) {
                        HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Note", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(e.note, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            Button(onClick = { editing = true }, modifier = Modifier.fillMaxWidth()) { Text("Edit") }
            OutlinedButton(
                onClick = { context.shareText("${e.title}: ${formatMoney(e.amount, currency)} (${e.category})") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Share") }
            OutlinedButton(onClick = { context.openNearbyAtm() }, modifier = Modifier.fillMaxWidth()) {
                Text("Find nearby ATM")
            }
            OutlinedButton(
                onClick = { vm.delete(e); onBack() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Delete") }
        }

        if (editing) {
            ExpenseDialog(
                existing = e,
                onDismiss = { editing = false },
                onSave = { vm.save(it); editing = false }
            )
        }
    }
}
