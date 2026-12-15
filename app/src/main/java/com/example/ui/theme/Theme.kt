package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// Enforce consistent 24dp rounded corners across all UI surfaces as requested
val ChromeCornerRadius = 24.dp

val ChromeShapes = Shapes(
    extraSmall = RoundedCornerShape(ChromeCornerRadius),
    small = RoundedCornerShape(ChromeCornerRadius),
    medium = RoundedCornerShape(ChromeCornerRadius),
    large = RoundedCornerShape(ChromeCornerRadius),
    extraLarge = RoundedCornerShape(ChromeCornerRadius)
)

private val LightColorScheme = lightColorScheme(
    primary = ChromeBlue,
    onPrimary = Color.White,
    primaryContainer = ChromeBlueLight,
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF535F70),
    onSecondary = Color.White,
    secondaryContainer = ChromeSurfaceContainerHighLight,
    onSecondaryContainer = ChromeOnSurfaceLight,
    tertiary = BrandGreen,
    background = ChromeSurfaceLight,
    onBackground = ChromeOnSurfaceLight,
    surface = ChromeSurfaceLight,
    onSurface = ChromeOnSurfaceLight,
    surfaceVariant = ChromeSurfaceContainerLight,
    onSurfaceVariant = ChromeOnSurfaceVariantLight,
    surfaceContainerLowest = ChromeSurfaceLight,
    surfaceContainerLow = ChromeSurfaceContainerLowLight,
    surfaceContainer = ChromeSurfaceContainerLight,
    surfaceContainerHigh = ChromeSurfaceContainerHighLight,
    surfaceContainerHighest = Color(0xFFE1E5EC),
    outline = ChromeOutlineLight,
    outlineVariant = ChromeOutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = ChromeBlueDark,
    onPrimary = ChromeOnBlueDark,
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = ChromeBlueLight,
    secondary = Color(0xFFBCC7DC),
    onSecondary = Color(0xFF263141),
    secondaryContainer = ChromeSurfaceContainerHighDark,
    onSecondaryContainer = ChromeOnSurfaceDark,
    tertiary = Color(0xFF81C995),
    background = ChromeSurfaceDark,
    onBackground = ChromeOnSurfaceDark,
    surface = ChromeSurfaceDark,
    onSurface = ChromeOnSurfaceDark,
    surfaceVariant = ChromeSurfaceContainerDark,
    onSurfaceVariant = ChromeOnSurfaceVariantDark,
    surfaceContainerLowest = Color(0xFF141414),
    surfaceContainerLow = ChromeSurfaceContainerLowDark,
    surfaceContainer = ChromeSurfaceContainerDark,
    surfaceContainerHigh = ChromeSurfaceContainerHighDark,
    surfaceContainerHighest = Color(0xFF3E4042),
    outline = ChromeOutlineDark,
    outlineVariant = ChromeOutlineVariantDark
)

private val IncognitoColorScheme = darkColorScheme(
    primary = IncognitoAccent,
    onPrimary = Color(0xFF17202A),
    primaryContainer = IncognitoSurfaceHigh,
    onPrimaryContainer = IncognitoOnSurface,
    secondary = IncognitoOnSurfaceVariant,
    onSecondary = IncognitoBackground,
    secondaryContainer = IncognitoSurface,
    onSecondaryContainer = IncognitoOnSurface,
    background = IncognitoBackground,
    onBackground = IncognitoOnSurface,
    surface = IncognitoBackground,
    onSurface = IncognitoOnSurface,
    surfaceVariant = IncognitoSurface,
    onSurfaceVariant = IncognitoOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF17181B),
    surfaceContainerLow = IncognitoBackground,
    surfaceContainer = IncognitoSurface,
    surfaceContainerHigh = IncognitoSurfaceHigh,
    surfaceContainerHighest = Color(0xFF4A4E52),
    outline = IncognitoOnSurfaceVariant,
    outlineVariant = Color(0xFF5F6368)
)

@Composable
fun ChromaBrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isIncognito: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        isIncognito -> IncognitoColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChromeTypography,
        shapes = ChromeShapes,
        content = content
    )
}
