package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val CaffeineDarkColorScheme = darkColorScheme(
    primary = AmberGlow,
    onPrimary = OnAmberDark,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = OnAmberContainerDark,
    secondary = AmberLight,
    onSecondary = OnAmberDark,
    secondaryContainer = EspressoSurfaceHighest,
    onSecondaryContainer = CremaText,
    tertiary = SageSuccessDark,
    onTertiary = EspressoVoid,
    tertiaryContainer = SageContainerDark,
    onTertiaryContainer = SageSuccessDark,
    background = EspressoVoid,
    onBackground = CremaText,
    surface = EspressoSurface,
    onSurface = CremaText,
    surfaceVariant = EspressoSurfaceHigh,
    onSurfaceVariant = CremaMuted,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurfaceHigh,
    surfaceContainerHigh = EspressoSurfaceHighest,
    outline = EspressoOutline,
    outlineVariant = EspressoOutlineSubtle,
)

private val CaffeineLightColorScheme = lightColorScheme(
    primary = AmberDeep,
    onPrimary = OnAmberLight,
    primaryContainer = AmberContainerLight,
    onPrimaryContainer = OnAmberContainerLight,
    secondary = AmberGlow,
    onSecondary = OnAmberDark,
    secondaryContainer = ParchmentSurfaceHigh,
    onSecondaryContainer = RoastInk,
    tertiary = SageSuccessLight,
    onTertiary = OnAmberLight,
    tertiaryContainer = SageContainerLight,
    onTertiaryContainer = SageSuccessLight,
    background = ParchmentBg,
    onBackground = RoastInk,
    surface = ParchmentSurface,
    onSurface = RoastInk,
    surfaceVariant = ParchmentSurfaceHigh,
    onSurfaceVariant = RoastMuted,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = ParchmentSurfaceHigh,
    surfaceContainerHigh = ParchmentSurfaceHigh,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutline,
)

@Composable
fun CaffeineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> CaffeineDarkColorScheme
        else -> CaffeineLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CaffeineTypography,
        content = content,
    )
}
