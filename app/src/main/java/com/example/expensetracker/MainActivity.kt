package com.example.expensetracker

import android.content.res.ColorStateList
import android.graphics.Color
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ProgressBar
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.expensetracker.data.ExpenseDraft
import com.example.expensetracker.data.ExpenseDraftParser
import com.example.expensetracker.data.currencies
import com.example.expensetracker.data.categories
import com.example.expensetracker.ui.ExpenseDialog
import com.example.expensetracker.ui.ExpenseAssistantDialog
import com.example.expensetracker.ui.ExpenseTheme
import com.example.expensetracker.ui.formatDate
import com.example.expensetracker.ui.formatMoney
import com.example.expensetracker.ui.shareText

class MainActivity : ComponentActivity() {
    private val incomingDraft = MutableStateFlow<ExpenseDraft?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingDraft.value = ExpenseDraftParser.parse(intent?.dataString)
        setContent {
            val draft by incomingDraft.collectAsStateWithLifecycle()
            ExpenseTheme {
                HomeScreen(
                    initialDraft = draft,
                    onDraftHandled = { incomingDraft.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingDraft.value = ExpenseDraftParser.parse(intent.dataString)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    initialDraft: ExpenseDraft? = null,
    onDraftHandled: () -> Unit = {},
    vm: ExpenseViewModel = viewModel()
) {
    val context = LocalContext.current
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val byCategory by vm.byCategory.collectAsStateWithLifecycle()
    val monthTotal by vm.thisMonthTotal.collectAsStateWithLifecycle()
    val monthCategories by vm.thisMonthByCategory.collectAsStateWithLifecycle()
    val monthlyBudget by vm.monthlyBudget.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()

    var showAdd by remember(initialDraft) { mutableStateOf(initialDraft != null) }
    var showAssistant by remember { mutableStateOf(false) }
    var assistantDraft by remember { mutableStateOf<ExpenseDraft?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showBudgetEditor by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    val visibleExpenses = expenses.filter { selectedCategory == "All" || it.category == selectedCategory }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Expense Tracker", style = MaterialTheme.typography.titleLarge)
                        Text("Your money, in focus", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = { showAssistant = true }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Expense assistant")
                    }
                    IconButton(onClick = {
                        val summary = buildString {
                            appendLine("My expenses summary")
                            byCategory.forEach { (c, v) -> appendLine("- $c: ${formatMoney(v, currency)}") }
                            append("Total: ${formatMoney(total, currency)}")
                        }
                        context.shareText(summary)          // implicit intent
                    }) { Icon(Icons.Default.Share, contentDescription = "Share summary") }

                    TextButton(onClick = { menuOpen = true }) { Text(currency) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        currencies.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c) },
                                onClick = { vm.setCurrency(c); menuOpen = false }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add expense") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SummaryCard(total = total, byCategory = byCategory, currency = currency) }
            item {
                BudgetCard(
                    spent = monthTotal,
                    budget = monthlyBudget,
                    currency = currency,
                    onEdit = { showBudgetEditor = true }
                )
            }
            item { CategoryChart(byCategory = monthCategories, currency = currency) }
            item {
                CategoryFilters(
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it }
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent expenses", style = MaterialTheme.typography.titleLarge)
                    Text("${visibleExpenses.size} items", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (visibleExpenses.isEmpty()) {
                item {
                    EmptyExpensesCard(
                        hasExpenses = expenses.isNotEmpty(),
                        onAdd = { showAdd = true }
                    )
                }
            }
            items(visibleExpenses, key = { it.id }) { expense ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        // EXPLICIT intent with an extra
                        val intent = Intent(context, DetailsActivity::class.java)
                            .putExtra(DetailsActivity.EXTRA_ID, expense.id)
                        context.startActivity(intent)
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    ListItem(
                        leadingContent = {
                            androidx.compose.material3.Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(10.dp).size(22.dp))
                            }
                        },
                        headlineContent = { Text(expense.title) },
                        supportingContent = { Text("${expense.category}  ·  ${formatDate(expense.date)}") },
                        trailingContent = {
                            Text(formatMoney(expense.amount, currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary)
                        },
                        colors = androidx.compose.material3.ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
        }
    }

    if (showAdd) {
        ExpenseDialog(
            existing = null,
            initialDraft = assistantDraft ?: initialDraft,
            onDismiss = {
                showAdd = false
                if (initialDraft != null) onDraftHandled()
                assistantDraft = null
            },
            onSave = {
                if (initialDraft != null || assistantDraft != null) {
                    vm.saveDraft(ExpenseDraft(it.title, it.amount, it.category, it.note))
                    if (initialDraft != null) onDraftHandled()
                    assistantDraft = null
                } else {
                    vm.save(it)
                }
                showAdd = false
            }
        )
    }

    if (showAssistant) {
        ExpenseAssistantDialog(
            onDismiss = { showAssistant = false },
            onGenerate = { prompt -> vm.proposeExpenseDraft(prompt, currency) },
            onDraftReady = { response ->
                assistantDraft = response.draft
                showAssistant = false
                showAdd = true
            }
        )
    }

    if (showBudgetEditor) {
        BudgetDialog(
            currentBudget = monthlyBudget,
            onDismiss = { showBudgetEditor = false },
            onSave = { vm.setMonthlyBudget(it); showBudgetEditor = false }
        )
    }
}

@Composable
private fun BudgetCard(spent: Double, budget: Double, currency: String, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Monthly budget", style = MaterialTheme.typography.titleMedium)
                    Text("A quick check on this month's pace", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onEdit) { Text(if (budget > 0) "Edit" else "Set up") }
            }
            if (budget > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(formatMoney(spent, currency), style = MaterialTheme.typography.titleMedium)
                    Text("of ${formatMoney(budget, currency)}", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                XmlBudgetMeter(
                    progressPercent = ((spent / budget) * 100).toInt().coerceIn(0, 100),
                    overBudget = spent > budget
                )
                Text(
                    if (spent > budget) "You are over budget by ${formatMoney(spent - budget, currency)}"
                    else "${formatMoney(budget - spent, currency)} remaining this month",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (spent > budget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            } else {
                Text("Set a monthly limit to see how much you have left as you spend.",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Inflates a small legacy XML view inside the Compose budget card. */
@Composable
private fun XmlBudgetMeter(progressPercent: Int, overBudget: Boolean) {
    val progressColor = if (overBudget) Color.parseColor("#B3261E")
        else MaterialTheme.colorScheme.primary.toArgb()
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context ->
            LayoutInflater.from(context).inflate(R.layout.view_budget_meter, null, false)
        },
        update = { view ->
            view.findViewById<ProgressBar>(R.id.budget_meter_progress).apply {
                progress = progressPercent
                progressTintList = ColorStateList.valueOf(progressColor)
                contentDescription = "$progressPercent% of monthly budget used"
            }
        }
    )
}

@Composable
private fun CategoryChart(byCategory: Map<String, Double>, currency: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("This month's spending", style = MaterialTheme.typography.titleMedium)
                Text("By category", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (byCategory.isEmpty()) {
                Text("Add expenses to see your category breakdown.", style = MaterialTheme.typography.bodyMedium)
            } else {
                val maxAmount = byCategory.values.maxOrNull()?.coerceAtLeast(0.01) ?: 1.0
                byCategory.entries.sortedByDescending { it.value }.forEach { (category, amount) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(category, style = MaterialTheme.typography.bodyMedium)
                        Text(formatMoney(amount, currency), style = MaterialTheme.typography.labelLarge)
                    }
                    LinearProgressIndicator(
                        progress = { (amount / maxAmount).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryFilters(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Filter by category", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            (listOf("All") + categories).forEach { category ->
                FilterChip(
                    selected = selected == category,
                    onClick = { onSelect(category) },
                    label = { Text(category) }
                )
            }
        }
    }
}

@Composable
private fun BudgetDialog(currentBudget: Double, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var amount by remember(currentBudget) {
        mutableStateOf(if (currentBudget > 0) currentBudget.toString() else "")
    }
    val parsed = amount.toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Monthly budget") },
        text = {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Budget amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amount.isNotBlank() && (parsed == null || parsed <= 0),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(enabled = parsed != null && parsed > 0, onClick = { onSave(parsed!!) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SummaryCard(total: Double, byCategory: Map<String, Double>, currency: String) {
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = onPrimary)
                Text("TOTAL SPENT", style = MaterialTheme.typography.labelLarge, color = onPrimary.copy(alpha = 0.82f))
            }
            Text(formatMoney(total, currency), style = MaterialTheme.typography.headlineMedium, color = onPrimary)
            if (byCategory.isNotEmpty()) {
                HorizontalDivider(color = onPrimary.copy(alpha = 0.24f))
                byCategory.entries.sortedByDescending { it.value }.take(3).forEach { (c, v) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c, style = MaterialTheme.typography.bodyMedium, color = onPrimary.copy(alpha = 0.88f))
                        Text(formatMoney(v, currency), style = MaterialTheme.typography.labelLarge, color = onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyExpensesCard(hasExpenses: Boolean, onAdd: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.ReceiptLong, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            Text(
                if (hasExpenses) "Nothing in this category" else "Start with your first expense",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                if (hasExpenses) "Choose another category to see more expenses."
                else "Add an expense to get a clearer picture of your spending.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasExpenses) {
                OutlinedButton(onClick = onAdd) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Add your first expense")
                }
            }
        }
    }
}
