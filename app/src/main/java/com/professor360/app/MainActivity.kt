package com.professor360.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.professor360.app.core.designsystem.Professor360Theme
import com.professor360.app.core.viewmodel.AppStateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("p360_prefs", Context.MODE_PRIVATE)
        setContent {
            var isDark by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }
            Professor360Theme(
                darkTheme = isDark,
                onToggleTheme = {
                    val next = !isDark
                    isDark = next
                    prefs.edit().putBoolean("dark_mode", next).apply()
                }
            ) {
                val appViewModel: AppStateViewModel = viewModel()
                Professor360Root(appViewModel = appViewModel)
            }
        }
    }
}
