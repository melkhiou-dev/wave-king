package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LagoonColorScheme = darkColorScheme(
    primary = AdriaticCyan,
    onPrimary = LagoonDeep,
    secondary = VenetianGold,
    onSecondary = LagoonDeep,
    tertiary = VenetianCrimson,
    onTertiary = MarbleIvory,
    background = LagoonDeep,
    onBackground = MarbleIvory,
    surface = LagoonSurface,
    onSurface = MarbleIvory,
    surfaceVariant = LagoonGlass,
    onSurfaceVariant = MutedMist,
    outline = LagoonBorder
)

@Composable
fun LagoonApexTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LagoonColorScheme,
        typography = AppTypography,
        content = content
    )
}
