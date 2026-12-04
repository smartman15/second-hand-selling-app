package com.example.mtsaol.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = AmberGold,
    background = LightCream,
    surface = SurfaceWhite,
    onPrimary = DarkTeal,
    onBackground = TextDark,
    onSurface = TextDark
)

@Composable
fun LoopyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
