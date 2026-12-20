package com.fgcam.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FgCamDarkColors = darkColorScheme(
    primary = FgCamAccent,
    onPrimary = FgCamBackground,
    secondary = FgCamSuccess,
    onSecondary = FgCamBackground,
    tertiary = FgCamWarning,
    background = FgCamBackground,
    onBackground = FgCamTextPrimary,
    surface = FgCamGlassSurface,
    onSurface = FgCamTextPrimary,
    onSurfaceVariant = FgCamTextSecondary,
    error = FgCamDanger,
    onError = FgCamBackground
)

@Composable
fun FgCamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FgCamDarkColors,
        typography = FgCamTypography,
        content = content
    )
}
