package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val EditorDarkColorScheme = darkColorScheme(
    primary = EditorColors.Accent,
    onPrimary = EditorColors.Bg,
    secondary = EditorColors.Pink,
    onSecondary = EditorColors.TextPrimary,
    tertiary = EditorColors.Violet,
    background = EditorColors.Bg,
    onBackground = EditorColors.TextPrimary,
    surface = EditorColors.Panel,
    onSurface = EditorColors.TextPrimary,
    surfaceVariant = EditorColors.Panel2,
    onSurfaceVariant = EditorColors.TextSecondary,
    outline = EditorColors.Line,
    error = EditorColors.Red,
    onError = EditorColors.TextPrimary
)

@Composable
fun AutomationBanglaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EditorDarkColorScheme,
        typography = Typography,
        content = content
    )
}
