package com.example.spendly

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.example.spendly.ui.theme.SpendlyTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Starts with the phone's setting; the app bar button overrides it.
            val systemDark = isSystemInDarkTheme()
            var darkOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
            val darkTheme = darkOverride ?: systemDark

            // Keep status/navigation bar icons readable after a manual switch.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT, Color.TRANSPARENT, detectDarkMode = { darkTheme }
                    ),
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT, Color.TRANSPARENT, detectDarkMode = { darkTheme }
                    )
                )
                onDispose { }
            }

            // Same idea for language: null = follow the phone, else "en" / "km".
            val baseContext = LocalContext.current
            val systemLang = LocalConfiguration.current.locales[0].language
            var langOverride by rememberSaveable { mutableStateOf<String?>(null) }
            val lang = langOverride ?: systemLang
            val isKhmer = lang == "km"

            // Every stringResource() below reads from this locale-specific context.
            val localizedContext = remember(baseContext, lang) {
                val config = Configuration(baseContext.resources.configuration)
                config.setLocale(Locale(lang))
                baseContext.createConfigurationContext(config)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalResources provides localizedContext.resources
            ) {
                SpendlyTheme(darkTheme = darkTheme) {
                    DashboardRoute(
                        darkTheme = darkTheme,
                        onToggleTheme = { darkOverride = !darkTheme },
                        onToggleLanguage = { langOverride = if (isKhmer) "en" else "km" }
                    )
                }
            }
        }
    }
}

// The caller owns the state; DashboardScreen stays stateless.
@Composable
fun DashboardRoute(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val expenses = remember { mutableStateListOf<Expense>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var sampleIndex by remember { mutableIntStateOf(0) }

    val deletedMsg = stringResource(R.string.expense_deleted)
    val undoLabel = stringResource(R.string.undo)

    // category key, amount, currency
    val samples = listOf(
        Triple("food", 3.5, "USD"),
        Triple("transport", 8000.0, "KHR"),
        Triple("study", 12.0, "USD"),
        Triple("fun", 20000.0, "KHR")
    )

    DashboardScreen(
        expenses = expenses,
        snackbarHostState = snackbarHostState,
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
        onToggleLanguage = onToggleLanguage,
        onAdd = {
            val (cat, amt, cur) = samples[sampleIndex++ % samples.size]
            val e = Expense(UUID.randomUUID().toString(), amt, cur, cat, LocalDate.now())
            expenses.add(e)
            Log.d(TAG, "Added expense ${e.id} ($cat)")
        },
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
