package com.kajian.transcriber.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E5740),
    secondary = Color(0xFF8C7B3F),
    background = Color(0xFFFDFCF7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CC4A8),
    secondary = Color(0xFFE2CD86),
    background = Color(0xFF131614),
)

@Composable
fun KajianTheme(
    useDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = KajianTypography,
        content = content,
    )
}
