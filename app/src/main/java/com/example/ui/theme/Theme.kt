package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = FactoryAmber,
    onPrimary = Color.White,
    primaryContainer = FactoryAmberLight,
    onPrimaryContainer = FactoryAmberDark,
    secondary = SteelBlue,
    onSecondary = Color.White,
    secondaryContainer = SteelBlueLight,
    onSecondaryContainer = FactorySlate,
    tertiary = ProfitGreen,
    onTertiary = Color.White,
    background = SurfaceBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFBBF24),
    onPrimary = FactoryNavy,
    primaryContainer = FactoryAmberDark,
    onPrimaryContainer = FactoryAmberLight,
    secondary = Color(0xFF60A5FA),
    onSecondary = FactoryNavy,
    tertiary = Color(0xFF34D399),
    onTertiary = FactoryNavy,
    background = FactoryNavy,
    onBackground = Color(0xFFF8FAFC),
    surface = FactorySlate,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
