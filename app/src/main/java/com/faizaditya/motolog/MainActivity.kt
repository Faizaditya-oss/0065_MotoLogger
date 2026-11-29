package com.faizaditya.motolog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.faizaditya.motolog.ui.navigation.AppNavGraph
import com.faizaditya.motolog.ui.theme.MotoLogTheme

/**
 * MainActivity — Entry point tunggal aplikasi MotoLog.
 *
 * Seluruh UI di-render melalui Jetpack Compose + Navigation Compose.
 * Tidak ada XML layout.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MotoLogTheme {
                AppNavGraph()
            }
        }
    }
}
