package com.example.spendly

import android.util.Log
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch

// The caller (MainActivity) owns theme + language. This function owns the data and the navigation.
@Composable
fun SpendlyApp(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val backStack = rememberNavBackStack(DashboardKey)

    // Shared by all three screens.
    // First start: load the saved file (or the samples if there is no file yet).
    // rememberSaveable keeps the list across a rotation.
    val appContext = LocalContext.current.applicationContext
    val expenses = rememberSaveable(saver = expenseListSaver) {
        (ExpenseStore.load(appContext) ?: sampleExpenses()).toMutableStateList()
    }
    // Every add, edit or delete is written to the file, so the data stays after the app is closed.
    LaunchedEffect(expenses) {
        snapshotFlow { expenses.toList() }.collect { list ->
            withContext(Dispatchers.IO) { ExpenseStore.save(appContext, list) }
        }
    }
    // Part 4: the chosen category stays after rotation.
    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMsg = stringResource(R.string.expense_deleted)
    val undoLabel = stringResource(R.string.undo)
    val savedMsg = stringResource(R.string.expense_saved)

    fun goBack() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    NavDisplay(
        backStack = backStack,
        onBack = { goBack() },
        // Push: the new screen slides in from the right.
        transitionSpec = {
            slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
        },
        // Back: the screen slides out to the right.
        popTransitionSpec = {
            slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
        },
        entryProvider = entryProvider {
            entry<DashboardKey> {
                DashboardScreen(
                    expenses = expenses,
                    snackbarHostState = snackbarHostState,
                    selectedCategory = filter,
                    onSelectCategory = { filter = it },
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage,
                    // Add button opens an EMPTY form (no more sample expense).
                    onAdd = { if (backStack.lastOrNull() is DashboardKey) backStack.add(FormKey()) },
                    onOpen = { e -> if (backStack.lastOrNull() is DashboardKey) backStack.add(DetailKey(e.id)) },
                    // Lab 4 row delete with Undo still works.
                    onDelete = { e ->
                        val index = expenses.indexOf(e)
                        if (index >= 0) {
                            expenses.removeAt(index)
                            Log.d(TAG, "Deleted expense ${e.id}")
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val result = snackbarHostState.showSnackbar(
                                    message = deletedMsg,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Long
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    expenses.add(index.coerceAtMost(expenses.size), e)
                                }
                            }
                        }
                    }
                )
            }

            entry<DetailKey> { key ->
                DetailScreen(
                    expense = expenses.find { it.id == key.id },
                    snackbarHostState = snackbarHostState,
                    onBack = { goBack() },
                    onEdit = { if (backStack.lastOrNull() is DetailKey) backStack.add(FormKey(key.id)) },
                    onConfirmDelete = {
                        expenses.removeAll { it.id == key.id }
                        Log.d(TAG, "Deleted expense ${key.id} from detail")
                        goBack()   // back to the Dashboard; this expense is gone
                    }
                )
            }

            entry<FormKey> { key ->
                val existing = key.id?.let { id -> expenses.find { it.id == id } }
                if (key.id != null && existing == null) {
                    NotFoundScreen(onBack = { goBack() })
                } else {
                    FormScreen(
                        existing = existing,
                        onBack = { goBack() },
                        onSave = { e ->
                            val i = expenses.indexOfFirst { it.id == e.id }
                            if (i >= 0) expenses[i] = e else expenses.add(e)   // edit keeps the id
                            Log.d(TAG, "Saved expense ${e.id} (${e.category})")
                            goBack()   // the form is popped, Back never shows it again
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(savedMsg)
                            }
                        }
                    )
                }
            }
        }
    )
}
