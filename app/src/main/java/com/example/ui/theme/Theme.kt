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

private val LightColorScheme = lightColorScheme(
    primary = CeruleanPrimary,
    onPrimary = OnCeruleanPrimary,
    primaryContainer = CeruleanContainer,
    onPrimaryContainer = OnCeruleanContainer,
    secondary = AquaSecondary,
    onSecondary = OnAquaSecondary,
    secondaryContainer = AquaContainer,
    onSecondaryContainer = OnAquaContainer,
    tertiary = SeafoamTertiary,
    onTertiary = OnSeafoamTertiary,
    tertiaryContainer = SeafoamContainer,
    onTertiaryContainer = OnSeafoamContainer,
    background = GlacierBackground,
    onBackground = OnGlacierBackground,
    surface = GlacierSurface,
    onSurface = OnGlacierSurface,
    surfaceVariant = GlacierSurfaceVariant,
    onSurfaceVariant = OnGlacierSurfaceVariant,
    outline = GlacierOutline,
    outlineVariant = GlacierOutlineVariant,
    error = CoralError
)

private val DarkColorScheme = darkColorScheme(
    primary = AquaDarkPrimary,
    onPrimary = OnAquaDarkPrimary,
    primaryContainer = AquaDarkContainer,
    onPrimaryContainer = OnAquaDarkContainer,
    secondary = TealDarkSecondary,
    onSecondary = OnTealDarkSecondary,
    secondaryContainer = TealDarkContainer,
    onSecondaryContainer = OnTealDarkContainer,
    tertiary = MintDarkTertiary,
    onTertiary = OnMintDarkTertiary,
    tertiaryContainer = MintDarkContainer,
    onTertiaryContainer = OnMintDarkContainer,
    background = AbyssBackground,
    onBackground = OnAbyssBackground,
    surface = AbyssSurface,
    onSurface = OnAbyssSurface,
    surfaceVariant = AbyssSurfaceVariant,
    onSurfaceVariant = OnAbyssSurfaceVariant,
    outline = AbyssOutline,
    outlineVariant = AbyssOutlineVariant
)

@Composable
fun AquaTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AquaTrackTypography,
        content = content
    )
}
