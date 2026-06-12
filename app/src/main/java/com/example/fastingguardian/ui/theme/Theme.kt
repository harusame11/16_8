package com.example.fastingguardian.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Green80,
    onPrimary = GrayLight,
    primaryContainer = Green20,
    secondary = Orange80,
    onSecondary = GrayLight,
    secondaryContainer = Orange40,
    error = RiskRed,
    errorContainer = RiskRedLight,
    background = GrayLight,
    surface = GrayLight,
    onBackground = GrayDark,
    onSurface = GrayDark
)

private val DarkColorScheme = darkColorScheme(
    primary = Green60,
    onPrimary = GrayDark,
    primaryContainer = Green80,
    secondary = Orange60,
    onSecondary = GrayDark,
    secondaryContainer = Orange80,
    error = RiskRedLight,
    errorContainer = RiskRedDark,
    background = GrayDark,
    surface = GrayDark,
    onBackground = GrayLight,
    onSurface = GrayLight
)

@Composable
fun FastingGuardianTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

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
        typography = Typography,
        content = content
    )
}
