package com.pdm0126.overload.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Overload es nativamente oscuro como el universo de DC
private val VaneColorScheme = darkColorScheme(
    primary = primary,
    primaryFixed = primaryVariant,
    onPrimary = onPrimary,


    secondary = secondary,
    secondaryFixed = secondaryVariant,
    onSecondary = onSecondary,

    tertiary = tertiary,
    onTertiary = onTertiary,

    background = background,
    onBackground = onBackground,

    surface = surface,
    surfaceVariant = surfaceVariant,
    onSurface = onSurface,

    outline = outline,

    error = error,
    onError = onError,

)

@Composable
fun VaneTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VaneColorScheme,
        typography = VaneTypography,
        content = content
    )
}