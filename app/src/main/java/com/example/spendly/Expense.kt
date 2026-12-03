package com.example.spendly

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.saveable.Saver
import java.time.LocalDate
import java.util.UUID

data class Expense(
    val id: String,           // UUID.randomUUID().toString()
    val amount: Double,
    val currency: String,     // "KHR" or "USD"
    val category: String,     // key: "food", "transport", "study", "fun", "other"
    val date: LocalDate,
    val remark: String? = null
)

// Amount in KHR. 1 USD = USD_TO_KHR KHR (5 USD -> 20,000 KHR).
fun Expense.toKhr(): Double = if (currency == "USD") amount * USD_TO_KHR else amount

// Starting list. Dates are today and a few days back.
fun sampleExpenses(): SnapshotStateList<Expense> {
    val today = LocalDate.now()
    return mutableStateListOf(
        Expense(UUID.randomUUID().toString(), 3.5, "USD", "food", today, "Lunch"),
        Expense(UUID.randomUUID().toString(), 8000.0, "KHR", "transport", today.minusDays(1), null),
        Expense(UUID.randomUUID().toString(), 12.0, "USD", "study", today.minusDays(2), "Notebook and pens"),
        Expense(UUID.randomUUID().toString(), 20000.0, "KHR", "fun", today.minusDays(3), null)
    )
}

// Keeps the list when the phone rotates.
val expenseListSaver: Saver<SnapshotStateList<Expense>, Any> = listSaver(
    save = { list ->
        list.map {
            listOf(it.id, it.amount, it.currency, it.category, it.date.toString(), it.remark ?: "")
        }
    },
    restore = { saved ->
        saved.map { item ->
            val s = item as List<*>
            Expense(
                id = s[0] as String,
                amount = s[1] as Double,
                currency = s[2] as String,
                category = s[3] as String,
                date = LocalDate.parse(s[4] as String),
                remark = (s[5] as String).ifBlank { null }
            )
        }.toMutableStateList()
    }
)
