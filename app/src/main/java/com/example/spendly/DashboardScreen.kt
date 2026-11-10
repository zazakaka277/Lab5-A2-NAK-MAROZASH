package com.example.spendly

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import java.time.YearMonth

const val TAG = "Spendly"

@StringRes
private fun categoryLabel(key: String): Int = when (key) {
    "food" -> R.string.cat_food
    "transport" -> R.string.cat_transport
    "study" -> R.string.cat_study
    "fun" -> R.string.cat_fun
    else -> R.string.cat_other
}

private fun formatMoney(amount: Double, currency: String, usdFmt: String, khrFmt: String): String =
    if (currency == "USD") usdFmt.format(amount) else khrFmt.format(amount)

// Mixed currencies: one total per currency, e.g. "$12.50 + ៛20,000"
private fun formatTotals(list: List<Expense>, usdFmt: String, khrFmt: String, sep: String): String =
    list.groupBy { it.currency }
        .map { (cur, items) -> formatMoney(items.sumOf { it.amount }, cur, usdFmt, khrFmt) }
        .joinToString(sep)
        .ifEmpty { formatMoney(0.0, "USD", usdFmt, khrFmt) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    expenses: List<Expense>,
    snackbarHostState: SnackbarHostState,
    onAdd: () -> Unit,
    onDelete: (Expense) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Plain vals: recomputed from the list, no second state
    val usdFmt = stringResource(R.string.money_usd)
    val khrFmt = stringResource(R.string.money_khr)
    val sep = stringResource(R.string.totals_separator)
    val thisMonth = YearMonth.now()
    val monthList = expenses.filter { YearMonth.from(it.date) == thisMonth }
    val monthTotal = formatTotals(monthList, usdFmt, khrFmt, sep)
    val byCategory = monthList.groupBy { it.category }
        .map { (cat, items) -> cat to formatTotals(items, usdFmt, khrFmt, sep) }

    // Changes far less often than the list itself
    val isEmpty by remember(expenses) { derivedStateOf { expenses.isEmpty() } }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_expense))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(dimensionResource(R.dimen.space_md)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_md))
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm))
                ) {
                    FilledTonalButton(onClick = onToggleTheme, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(dimensionResource(R.dimen.space_sm)))
                        Text(stringResource(if (darkTheme) R.string.light_mode else R.string.dark_mode))
                    }
                    FilledTonalButton(onClick = onToggleLanguage, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Translate, contentDescription = null)
                        Spacer(Modifier.width(dimensionResource(R.dimen.space_sm)))
                        Text(stringResource(R.string.language_button_label))
                    }
                }
            }
            item {
                SectionCard(stringResource(R.string.month_total)) {
                    Text(
                        stringResource(R.string.month_total_desc),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(monthTotal, style = MaterialTheme.typography.headlineMedium)
                }
            }
            item {
                SectionCard(stringResource(R.string.by_category)) {
                    byCategory.forEach { (cat, total) ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                stringResource(categoryLabel(cat)),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(total, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                SectionCard(stringResource(R.string.recent_expenses)) {
                    if (isEmpty) {
                        Text(
                            stringResource(R.string.empty_message),
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }
            if (!isEmpty) {
                items(expenses.sortedByDescending { it.date }, key = { it.id }) { e ->
                    ExpenseRow(e, usdFmt, khrFmt, onDelete = { onDelete(e) })
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(dimensionResource(R.dimen.card_radius)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(dimensionResource(R.dimen.space_md)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm))
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ExpenseRow(e: Expense, usdFmt: String, khrFmt: String, onDelete: () -> Unit) {
    val label = stringResource(categoryLabel(e.category))
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_md))
    ) {
        Box(
            Modifier
                .size(dimensionResource(R.dimen.avatar_size))
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label.take(1),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.titleMedium
            )
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(e.date.toString(), style = MaterialTheme.typography.bodySmall)
        }
        Text(formatMoney(e.amount, e.currency, usdFmt, khrFmt), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_expense))
        }
    }
}
