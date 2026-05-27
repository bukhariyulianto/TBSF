package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = TikTokCyan,
    secondary = TikTokMagenta,
    tertiary = TikTokYellow,
    background = TikTokBlack,
    surface = TikTokDarkGray,
    onPrimary = TikTokBlack,
    onSecondary = TikTokWhite,
    onTertiary = TikTokBlack,
    onBackground = TikTokWhite,
    onSurface = TikTokWhite,
    surfaceVariant = TikTokMutedGray,
    onSurfaceVariant = TikTokGray,
    outline = TikTokBorder
)

private val LightColorScheme = lightColorScheme(
    primary = TikTokMagenta,
    secondary = TikTokCyan,
    tertiary = TikTokYellow,
    background = TikTokLightBg,
    surface = TikTokLightSurface,
    onPrimary = TikTokWhite,
    onSecondary = TikTokBlack,
    onTertiary = TikTokBlack,
    onBackground = TikTokBlack,
    onSurface = TikTokBlack,
    surfaceVariant = TikTokWhite,
    onSurfaceVariant = TikTokGray,
    outline = TikTokBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // We override dynamicColor to always enforce on-brand aesthetic colors
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme // Enforce cool dark theme for premium feel

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
