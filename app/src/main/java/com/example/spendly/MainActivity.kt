package com.example.spendly

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.example.spendly.ui.theme.SpendlyTheme
import java.util.Locale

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
                    SpendlyApp(
                        darkTheme = darkTheme,
                        onToggleTheme = { darkOverride = !darkTheme },
                        onToggleLanguage = { langOverride = if (isKhmer) "en" else "km" }
                    )
                }
            }
        }
    }
}
