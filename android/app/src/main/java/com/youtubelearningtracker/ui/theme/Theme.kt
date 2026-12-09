package com.youtubelearningtracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun Theme(
    darkColorScheme: androidx.compose.material3.ColorScheme = DarkColorScheme,
    lightColorScheme: androidx.compose.material3.ColorScheme = LightColorScheme,
    content: @Composable () -> Unit
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val colorScheme = if (isDark) darkColorScheme else lightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
