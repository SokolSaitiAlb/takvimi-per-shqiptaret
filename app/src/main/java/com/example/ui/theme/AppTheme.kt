package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun AppTheme(
    primaryColor: Color = Color(0xFF062C33),
    accentColor: Color = Color(0xFFE2C068),
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val dynamicColorScheme = darkColorScheme(
        primary = accentColor,
        secondary = accentColor,
        tertiary = accentColor,
        background = primaryColor,
        surface = primaryColor,
        surfaceVariant = primaryColor,
        onPrimary = Color(0xFF021B20),
        onSecondary = Color(0xFF021B20),
        onTertiary = Color(0xFF021B20),
        onBackground = Color(0xFFE0E0E0),
        onSurface = Color(0xFFE0E0E0),
        onSurfaceVariant = Color(0xFFD0E1E4),
        outline = accentColor.copy(alpha = 0.5f)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    val takvimiColors = if (darkTheme) DarkTakvimiColors else LightTakvimiColors

    CompositionLocalProvider(
        LocalTakvimiColors provides takvimiColors,
        LocalSpacing provides Spacing(),
        LocalElevation provides Elevation(),
        LocalContentColor provides accentColor
    ) {
        MaterialTheme(
            colorScheme = dynamicColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
