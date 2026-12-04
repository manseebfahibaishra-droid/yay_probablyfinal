package com.example.expensetracker

import android.content.Context
import android.graphics.Color
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.expensetracker.ui.ExpenseApp
import com.example.expensetracker.ui.ExpenseTheme
import kotlin.math.roundToInt

/** Size of the whole app compared with the phone's setting. 1.0 is normal; 0.95 shrinks it slightly. */
private const val UI_SCALE = 1.0f

/** Fixed text scale for the whole app, whatever the phone is set to. */
private const val FONT_SCALE = 1.0f

class MainActivity : ComponentActivity() {
    // The phone's font size setting is ignored on purpose: the font scale is pinned to 1, so a large
    // system font can never push text or numbers out of their boxes.
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.densityDpi = (config.densityDpi * UI_SCALE).roundToInt()
        config.fontScale = FONT_SCALE
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ExpenseTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ExpenseApp()
                }
            }
        }
    }
}
