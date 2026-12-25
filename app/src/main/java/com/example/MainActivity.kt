package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ThemePreferences
import com.example.ui.navigation.NexoraApp
import com.example.ui.theme.NexoraTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { ThemePreferences(applicationContext) }
            val scope = rememberCoroutineScope()
            val darkTheme by prefs.darkThemeFlow.collectAsStateWithLifecycle(initialValue = true)
            val onboardingSeen by prefs.onboardingSeenFlow.collectAsStateWithLifecycle(initialValue = false)

            NexoraTheme(darkTheme = darkTheme) {
                NexoraApp(
                    darkThemeEnabled = darkTheme,
                    onboardingSeen = onboardingSeen,
                    onToggleDarkTheme = { enabled ->
                        scope.launch { prefs.setDarkTheme(enabled) }
                    },
                    onMarkOnboardingSeen = {
                        scope.launch { prefs.setOnboardingSeen(true) }
                    },
                )
            }
        }
    }
}
