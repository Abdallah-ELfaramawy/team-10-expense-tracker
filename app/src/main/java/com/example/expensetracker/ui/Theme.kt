package com.example.expensetracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun ExpenseTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF8BD2B5),
            onPrimary = Color(0xFF073B2E),
            secondary = Color(0xFFE4B96A),
            background = Color(0xFF101A17),
            surface = Color(0xFF17231F),
            surfaceVariant = Color(0xFF24332E)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF176B52),
            onPrimary = Color(0xFFFFFFFF),
            secondary = Color(0xFF9A6410),
            background = Color(0xFFF5F7F3),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFEAF0EB),
            onSurfaceVariant = Color(0xFF53645B)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
