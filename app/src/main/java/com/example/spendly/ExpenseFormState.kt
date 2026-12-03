package com.example.spendly

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

const val REMARK_MAX = 60

private fun amountInputText(amount: Double): String =
    BigDecimal.valueOf(amount).stripTrailingZeros().toPlainString()

// One state holder for the whole form. Errors are string resource ids (null = no error).
class ExpenseFormState(private val initial: Expense?) {
    private val initialAmount = initial?.let { amountInputText(it.amount) } ?: ""
    private val initialCurrency = initial?.currency ?: "KHR"
    private val initialCategory = initial?.category ?: ""
    private val initialDate = initial?.date ?: LocalDate.now()
    private val initialRemark = initial?.remark ?: ""

    var amount by mutableStateOf(initialAmount)
    var currency by mutableStateOf(initialCurrency)
    var category by mutableStateOf(initialCategory)
    var date by mutableStateOf(initialDate)
    var remark by mutableStateOf(initialRemark)

    // "touched" = the user has typed in / used that field. Errors only show after that.
    var amountTouched by mutableStateOf(false)
    var categoryTouched by mutableStateOf(false)
    var remarkTouched by mutableStateOf(false)

    private val amountOk: Boolean get() = (amount.toDoubleOrNull() ?: 0.0) > 0.0
    private val categoryOk: Boolean get() = category.isNotBlank()
    private val remarkOk: Boolean get() = remark.length <= REMARK_MAX

    val amountError: Int? get() = if (amountTouched && !amountOk) R.string.err_amount else null
    val categoryError: Int? get() = if (categoryTouched && !categoryOk) R.string.err_category else null
    val remarkError: Int? get() = if (remarkTouched && !remarkOk) R.string.err_remark else null

    // Save is enabled only when every rule passes (even for fields not touched yet).
    val isValid: Boolean get() = amountOk && categoryOk && remarkOk

    val isDirty: Boolean
        get() = amount != initialAmount || currency != initialCurrency ||
            category != initialCategory || date != initialDate || remark != initialRemark

    // New expense -> new id. Edit -> same id, new values.
    fun toExpense() = Expense(
        id = initial?.id ?: UUID.randomUUID().toString(),
        amount = amount.toDouble(),
        currency = currency,
        category = category,
        date = date,
        remark = remark.ifBlank { null }
    )

    companion object {
        // So the typed values survive a rotation.
        fun saver(initial: Expense?) = listSaver<ExpenseFormState, Any>(
            save = {
                listOf(
                    it.amount, it.currency, it.category, it.date.toString(), it.remark,
                    it.amountTouched, it.categoryTouched, it.remarkTouched
                )
            },
            restore = { v ->
                ExpenseFormState(initial).apply {
                    amount = v[0] as String
                    currency = v[1] as String
                    category = v[2] as String
                    date = LocalDate.parse(v[3] as String)
                    remark = v[4] as String
                    amountTouched = v[5] as Boolean
                    categoryTouched = v[6] as Boolean
                    remarkTouched = v[7] as Boolean
                }
            }
        )
    }
}
