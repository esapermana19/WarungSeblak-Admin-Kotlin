package com.esa.warungseblak.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = WarungRed,
    onPrimary = Color.White,
    primaryContainer = WarungRedLight,
    onPrimaryContainer = WarungRed,
    secondary = WarungTextSecondary,
    onSecondary = Color.White,
    background = WarungBg,
    onBackground = WarungTextPrimary,
    surface = WarungSurface,
    onSurface = WarungTextPrimary,
    surfaceVariant = WarungBg,
    onSurfaceVariant = WarungTextSecondary,
    outline = WarungBorder,
    outlineVariant = WarungBorder
)

@Composable
fun WarungSeblakTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
