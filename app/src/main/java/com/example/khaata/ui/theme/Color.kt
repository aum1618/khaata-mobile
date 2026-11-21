package com.example.khaata.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * The themed colours of the app. On Android 12+ they come from the wallpaper-derived Material You
 * scheme; everywhere else (and as the fallback) they are the original Khaata palette below.
 */
@Immutable
class KhaataPalette(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val sheet: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val onBackground: Color,
    val muted: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
)

/** The original design tokens from the Khaata Figma file, used when dynamic colour is unavailable. */
val StaticKhaataPalette = KhaataPalette(
    background = Color(0xFF101018),
    surface = Color(0xFF1A1A25),
    surfaceHigh = Color(0xFF232331),
    sheet = Color(0xFF1F1F2B),
    primary = Color(0xFFB9B4FF),
    onPrimary = Color(0xFF1E1A5C),
    primaryContainer = Color(0xFF3A3694),
    onPrimaryContainer = Color(0xFFE2DFFF),
    onBackground = Color(0xFFE6E4F0),
    muted = Color(0xFFA9A7BA),
    secondaryContainer = Color(0xFF1F4A57),
    onSecondaryContainer = Color(0xFF8FD8E8),
)

val LocalKhaataPalette = staticCompositionLocalOf { StaticKhaataPalette }

/**
 * Themed colours read from the current [KhaataPalette] (so they follow the wallpaper on Android 12+).
 * The money colours (positive / negative) are semantic and deliberately stay fixed.
 */
object KhaataColors {
    val Background: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.surface
    val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.surfaceHigh
    val Sheet: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.sheet

    val Primary: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.primary
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.onPrimary
    val PrimaryContainer: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.primaryContainer
    val OnPrimaryContainer: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.onPrimaryContainer

    val OnBackground: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.onBackground
    val Muted: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.muted

    val SecondaryContainer: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.secondaryContainer
    val OnSecondaryContainer: Color @Composable @ReadOnlyComposable get() = LocalKhaataPalette.current.onSecondaryContainer

    val Positive = Color(0xFF6EE7A8)
    val PositiveContainer = Color(0xFF14402C)
    val Negative = Color(0xFFFF8A80)
    val NegativeContainer = Color(0xFF4A1F1D)
}

/** Container/content colour pair used for initials avatars. */
data class AvatarTone(val container: Color, val content: Color) {
    companion object {
        /** The "me" avatar follows the theme's primary container. */
        val Indigo: AvatarTone @Composable @ReadOnlyComposable
            get() = LocalKhaataPalette.current.let { AvatarTone(it.primaryContainer, it.onPrimaryContainer) }

        private val fixedTones = listOf(
            AvatarTone(Color(0xFF1F4A57), Color(0xFF8FD3E8)),
            AvatarTone(Color(0xFF5A3A10), Color(0xFFFFC48A)),
            AvatarTone(Color(0xFF14402C), Color(0xFF6EE7A8)),
            AvatarTone(Color(0xFF4A1F1D), Color(0xFFFF8A80)),
        )

        @Composable
        @ReadOnlyComposable
        fun forName(name: String): AvatarTone {
            val index = abs(name.hashCode()) % (fixedTones.size + 1)
            return if (index == 0) Indigo else fixedTones[index - 1]
        }
    }
}
