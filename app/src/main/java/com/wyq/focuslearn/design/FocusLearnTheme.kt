package com.wyq.focuslearn.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FocusLearnColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF115E59),
    secondary = Color(0xFF0E7490),
    onSecondary = Color.White,
    background = Color(0xFFF5F8F8),
    onBackground = Color(0xFF17202A),
    surface = Color.White,
    onSurface = Color(0xFF17202A),
    surfaceVariant = Color(0xFFE7EEEE),
    onSurfaceVariant = Color(0xFF536261),
    outline = Color(0xFFDDE6E5),
    error = Color(0xFFB42318),
)

@Composable
fun FocusLearnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FocusLearnColors,
        typography = Typography(),
        content = content,
    )
}
