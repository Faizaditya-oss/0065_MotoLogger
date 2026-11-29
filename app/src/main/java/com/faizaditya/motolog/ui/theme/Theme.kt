package com.faizaditya.motolog.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary          = OrangePrimary,
    onPrimary        = SurfaceLight,
    primaryContainer = OrangeVariant,
    secondary        = SteelBlue,
    onSecondary      = SurfaceLight,
    tertiary         = CharcoalGrey,
    background       = LightBackground,
    surface          = SurfaceLight,
    error            = ErrorRed
)

private val DarkColors = darkColorScheme(
    primary          = OrangeVariant,
    onPrimary        = DarkBackground,
    primaryContainer = OrangePrimary,
    secondary        = SteelBlue,
    onSecondary      = DarkBackground,
    tertiary         = CharcoalGrey,
    background       = DarkBackground,
    surface          = SurfaceDark,
    error            = ErrorRed
)

/**
 * MotoLogTheme — Material 3 theme untuk aplikasi MotoLog.
 * Dynamic color dinonaktifkan agar brand color konsisten.
 */
@Composable
fun MotoLogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,         // Nonaktif: pakai brand color MotoLog
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else      -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content
    )
}
