package com.example.travelloop.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = TLBlue,
    onPrimary = TLWhite,
    secondary = TLTeal,
    onSecondary = TLWhite,
    tertiary = TLGreen,
    onTertiary = TLWhite,
    background = TLMist,
    onBackground = TLPrimaryText,
    surface = TLWhite,
    onSurface = TLPrimaryText,
    outline = TLDivider,
    surfaceVariant = TLMist,
    onSurfaceVariant = TLMutedText,
    error = Color(0xFFFF3B30),
    onError = Color.White
)

@Composable
fun TravelLoopTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
