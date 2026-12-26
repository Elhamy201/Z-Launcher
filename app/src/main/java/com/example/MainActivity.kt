package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.core.view.WindowCompat
import com.example.ui.screens.ELauncherDashboard
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.ELauncherTheme

private val AmbientAccentPalette = listOf(
    AccentCrimson,
    ComposeColor(0xFF3B82F6),
    ComposeColor(0xFF10B981),
    ComposeColor(0xFFFF9F0A),
)

class MainActivity : ComponentActivity() {

    private var homeTriggerNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            var isDarkMode by remember { mutableStateOf(true) }
            var accentIndex by remember { mutableIntStateOf(0) }
            val accent = AmbientAccentPalette[accentIndex % AmbientAccentPalette.size]

            // Dynamically flip status/nav bar icon luminance whenever Day/Night toggles
            LaunchedEffect(isDarkMode) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDarkMode
                controller.isAppearanceLightNavigationBars = !isDarkMode
            }

            ELauncherTheme(
                darkTheme = isDarkMode,
                accentColor = accent,
            ) {
                ELauncherDashboard(
                    isDarkMode = isDarkMode,
                    accentColor = accent,
                    homeTriggerNonce = homeTriggerNonce,
                    onToggleDayNight = { isDarkMode = !isDarkMode },
                    onCycleAccent = { accentIndex = (accentIndex + 1) % AmbientAccentPalette.size },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Reset dashboard overlays cleanly when the user presses Android's Home button
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            homeTriggerNonce++
        }
    }
}
