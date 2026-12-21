package com.personal.biovault.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = CyanMuted,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = WarmGold,
    onTertiary = NavyDeep,
    background = SlateLightBg,
    onBackground = SlateTextDark,
    surface = SlateLightSurface,
    onSurface = SlateTextDark,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = SlateTextMuted,
    outlineVariant = SlateLightContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlueLight,
    onPrimary = NavyDeep,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = ElectricCyan,
    onSecondary = NavyDeep,
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = WarmGold,
    onTertiary = NavyDeep,
    background = NavyDeep,
    onBackground = SlateTextLight,
    surface = NavySurface,
    onSurface = SlateTextLight,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = SlateTextMutedDark,
    outlineVariant = Color(0xFF334155)
)

@Composable
fun BioVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BioVaultTypography,
        content = content
    )
}
