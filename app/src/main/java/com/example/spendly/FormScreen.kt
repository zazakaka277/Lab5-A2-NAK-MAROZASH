package com.example.spendly

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormScreen(
    existing: Expense?,           // null = add, not null = edit
    onBack: () -> Unit,
    onSave: (Expense) -> Unit
) {
    val form = rememberSaveable(saver = ExpenseFormState.saver(existing)) { ExpenseFormState(existing) }
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    // Phone Back: ask only when something changed. Otherwise the normal back (slide out) runs.
    BackHandler(enabled = form.isDirty) { showDiscard = true }
    // Back arrow in the top bar: same rule.
    val onArrow: () -> Unit = {
        if (form.isDirty) {
            showDiscard = true
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (existing == null) R.string.add_expense else R.string.edit_expense)) },
                navigationIcon = {
                    IconButton(onClick = onArrow) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    // D8: Save sits in the top bar. Gray (disabled) until every rule passes.
                    TextButton(onClick = { onSave(form.toExpense()) }, enabled = form.isValid) {
                        Text(stringResource(R.string.save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(dimensionResource(R.dimen.space_md))
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_md))
        ) {
            // Amount + currency side by side
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm)),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = form.amount,
                    onValueChange = { v ->
                        val cleaned = v.filter { it in '0'..'9' || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            form.amount = cleaned
                            form.amountTouched = true
                        }
                    },
                    label = { Text(stringResource(R.string.amount)) },
                    isError = form.amountError != null,
                    supportingText = { ErrorText(form.amountError) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SingleChoiceSegmentedButtonRow(Modifier.padding(top = dimensionResource(R.dimen.space_sm))) {
                    listOf("KHR", "USD").forEachIndexed { i, c ->
                        SegmentedButton(
                            selected = form.currency == c,
                            onClick = { form.currency = c },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = 2)
                        ) { Text(c) }
                    }
                }
            }

            // D7: category picker = a row of chips. Tap the chosen chip again to clear it.
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm))) {
                Text(stringResource(R.string.category), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_sm))) {
                    CATEGORY_KEYS.forEach { key ->
                        FilterChip(
                            selected = form.category == key,
                            onClick = {
                                form.category = if (form.category == key) "" else key
                                form.categoryTouched = true
                            },
                            label = { Text(stringResource(categoryLabel(key))) }
                        )
                    }
                }
                ErrorText(form.categoryError)
            }

            // Date: only from the calendar, never typed
            OutlinedTextField(
                value = form.date.toString(),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.date)) },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = stringResource(R.string.pick_date))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Remark: optional, max 60. Typing past 60 is allowed so the error can show.
            OutlinedTextField(
                value = form.remark,
                onValueChange = {
                    form.remark = it
                    form.remarkTouched = true
                },
                label = { Text(stringResource(R.string.remark)) },
                isError = form.remarkError != null,
                supportingText = { ErrorText(form.remarkError) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        form.date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            confirmButton = {
                // Discard: close the form, nothing saved
                TextButton(onClick = { showDiscard = false; onBack() }) {
                    Text(stringResource(R.string.discard))
                }
            },
            dismissButton = {
                // Keep editing: stay on the form
                TextButton(onClick = { showDiscard = false }) {
                    Text(stringResource(R.string.keep_editing))
                }
            }
        )
    }
}

// The error slides in and the fields below move down smoothly (AnimatedVisibility animates its size).
@Composable
private fun ErrorText(@StringRes message: Int?, modifier: Modifier = Modifier) {
    var last by remember { mutableIntStateOf(0) }   // keep the text while it slides out
    if (message != null) last = message
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = slideInVertically { -it } + expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        if (last != 0) {
            Text(
                stringResource(last),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
