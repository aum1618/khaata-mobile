package com.example.khaata.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Maps the system's wallpaper-derived (Material You) dark scheme onto Khaata's palette slots. */
private fun ColorScheme.toKhaataPalette() = KhaataPalette(
    background = surface,
    surface = surfaceContainer,
    surfaceHigh = surfaceContainerHigh,
    sheet = surfaceContainerLow,
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    onBackground = onSurface,
    muted = onSurfaceVariant,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
)

private fun KhaataPalette.toMaterialScheme() = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onBackground,
    surfaceVariant = surfaceHigh,
    onSurfaceVariant = muted,
    error = KhaataColors.Negative,
    errorContainer = KhaataColors.NegativeContainer,
    outline = muted,
)

/** True when the device can supply wallpaper colours (Android 12+). */
val dynamicColorSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * The design is dark-only. With [dynamicColor] on (default) and Android 12+, the accent colours follow
 * the wallpaper; otherwise the original Khaata palette is used.
 */
@Composable
fun KhaataTheme(dynamicColor: Boolean = true, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val palette = remember(dynamicColor, context) {
        if (dynamicColor && dynamicColorSupported) dynamicDarkColorScheme(context).toKhaataPalette()
        else StaticKhaataPalette
    }
    CompositionLocalProvider(LocalKhaataPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toMaterialScheme(),
            typography = KhaataTypography,
            content = content,
        )
    }
}
