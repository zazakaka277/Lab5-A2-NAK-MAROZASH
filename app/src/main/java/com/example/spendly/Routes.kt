package com.example.spendly

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// One NavKey per screen. Keys carry only the expense id, never the whole expense.
@Serializable
data object DashboardKey : NavKey

@Serializable
data class DetailKey(val id: String) : NavKey

@Serializable
data class FormKey(val id: String? = null) : NavKey   // null = add, id = edit

// Part 5: the fixed rate, written once.
const val USD_TO_KHR = 4000

const val FILTER_ALL = "all"
val CATEGORY_KEYS = listOf("food", "transport", "study", "fun", "other")
