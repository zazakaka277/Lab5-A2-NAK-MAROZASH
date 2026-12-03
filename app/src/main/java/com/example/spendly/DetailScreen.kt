package com.example.spendly

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource

// D6: a card with the big amount on top, then one labelled row per field.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    expense: Expense?,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var showDelete by rememberSaveable { mutableStateOf(false) }

    // Keep the last expense we saw, so the screen does not flash "not found" while it slides out after a delete.
    val lastSeen = remember { mutableStateOf<Expense?>(null) }
    if (expense != null) lastSeen.value = expense
    val shown = expense ?: lastSeen.value

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (shown == null) {
            NotFoundContent(Modifier.padding(padding))
            return@Scaffold
        }
        val usdFmt = stringResource(R.string.money_usd)
        val khrFmt = stringResource(R.string.money_khr)
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(dimensionResource(R.dimen.space_md)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_md))
        ) {
            Card(
                shape = RoundedCornerShape(dimensionResource(R.dimen.card_radius)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(dimensionResource(R.dimen.space_md)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm))
                ) {
                    Text(
                        formatMoney(shown.amount, shown.currency, usdFmt, khrFmt),
                        style = MaterialTheme.typography.headlineLarge
                    )
                    DetailRow(stringResource(R.string.amount), amountText(shown.amount))
                    DetailRow(stringResource(R.string.currency), shown.currency)
                    DetailRow(stringResource(R.string.category), stringResource(categoryLabel(shown.category)))
                    DetailRow(stringResource(R.string.date), shown.date.toString())
                    DetailRow(
                        stringResource(R.string.remark),
                        shown.remark?.takeIf { it.isNotBlank() } ?: stringResource(R.string.no_remark)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm))) {
                Button(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.edit))
                }
                OutlinedButton(onClick = { showDelete = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.delete))
                }
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_msg)) },
            confirmButton = {
                TextButton(onClick = { showDelete = false; onConfirmDelete() }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun amountText(amount: Double): String =
    if (amount % 1.0 == 0.0) "%,.0f".format(amount) else "%,.2f".format(amount)

@Composable
private fun NotFoundContent(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.not_found), style = MaterialTheme.typography.bodyLarge)
    }
}

// Shown by Detail or Form when the expense id is not in the list: no crash.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotFoundScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding -> NotFoundContent(Modifier.padding(padding)) }
}
