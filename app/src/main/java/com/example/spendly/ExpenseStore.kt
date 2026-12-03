package com.example.spendly

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

// Saves the expense list as a JSON file in the app's private storage (filesDir/expenses.json).
// The file stays after the app is closed. It is removed if the app is uninstalled or its data is cleared.
object ExpenseStore {
    private const val FILE_NAME = "expenses.json"

    // Returns null when there is no file yet (first launch) or the file cannot be read.
    fun load(context: Context): List<Expense>? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return try {
            val array = JSONArray(file.readText())
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                Expense(
                    id = o.getString("id"),
                    amount = o.getDouble("amount"),
                    currency = o.getString("currency"),
                    category = o.getString("category"),
                    date = LocalDate.parse(o.getString("date")),
                    remark = o.optString("remark", "").ifBlank { null }
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    fun save(context: Context, expenses: List<Expense>) {
        val array = JSONArray()
        expenses.forEach { e ->
            array.put(
                JSONObject()
                    .put("id", e.id)
                    .put("amount", e.amount)
                    .put("currency", e.currency)
                    .put("category", e.category)
                    .put("date", e.date.toString())
                    .put("remark", e.remark ?: "")
            )
        }
        // Write to a temp file first, then rename, so a crash never leaves a half-written file.
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        tmp.writeText(array.toString())
        tmp.renameTo(File(context.filesDir, FILE_NAME))
    }
}
