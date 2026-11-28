package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

/**
 * Extended glassmorphic surface and accent tokens paired with Fasynq's custom [MaterialTheme].
 * Anchored to deep studio charcoal (#0B0F17), dark graphite glass (#131A26),
 * luminous cyan-teal (#14B8A6), and electric blue (#3B82F6).
 */
@Immutable
data class GlassmorphicColors(
    val isDark: Boolean,
    val surfaceBase: Color,
    val surfaceGlass: Color,
    val surfaceCardContainer: Color,
    val surfaceCardFillTop: Color,
    val surfaceCardFillBottom: Color,
    val surfaceModal: Color,
    val surfaceNavCapsule: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val glowCyan: Color,
    val glowIndigo: Color,
    val ambientTeal: Color,
    val ambientIndigo: Color,
    val borderSubtle: Color,
    val borderHighlight: Color,
    val frostedIconTop: Color,
    val frostedIconMid: Color,
    val frostedIconBottom: Color,
)

val DarkGlassmorphicColors = GlassmorphicColors(
    isDark = true,
    surfaceBase = DeepCharcoal,                   // #0B0F17
    surfaceGlass = DarkGraphite,                  // #131A26
    surfaceCardContainer = Color(0xD9131A26),     // Translucent #131A26 frosted glass
    surfaceCardFillTop = GlassDarkFillTop,
    surfaceCardFillBottom = GlassDarkFillBottom,
    surfaceModal = Color(0xF5131A26),             // High-contrast frosted #131A26 modal
    surfaceNavCapsule = Color(0xE00E1522),
    accentPrimary = VibrantTeal,                  // #14B8A6
    accentSecondary = StudioBlue,                 // #3B82F6
    glowCyan = LuminousCyan,
    glowIndigo = LuminousIndigo,
    ambientTeal = AmbientTealDeep,
    ambientIndigo = AmbientIndigoDeep,
    borderSubtle = FrostedIceMid.copy(alpha = 0.25f),
    borderHighlight = LuminousCyan.copy(alpha = 0.85f),
    frostedIconTop = FrostedIceHighlight,
    frostedIconMid = FrostedIceMid,
    frostedIconBottom = FrostedIceShadow,
)

val LightGlassmorphicColors = GlassmorphicColors(
    isDark = false,
    surfaceBase = StudioLightBg,
    surfaceGlass = StudioLightSurface,
    surfaceCardContainer = Color(0xF0FFFFFF),
    surfaceCardFillTop = Color(0xFAFFFFFF),
    surfaceCardFillBottom = StudioLightElevated.copy(alpha = 0.55f),
    surfaceModal = StudioLightSurface,
    surfaceNavCapsule = Color(0xF2FFFFFF),
    accentPrimary = StudioTealLight,
    accentSecondary = StudioBlueLight,
    glowCyan = StudioTealLight,
    glowIndigo = StudioBlueLight,
    ambientTeal = StudioTealLight,
    ambientIndigo = StudioBlueLight,
    borderSubtle = StudioLightOutline,
    borderHighlight = StudioTealLight.copy(alpha = 0.55f),
    frostedIconTop = FrostedLightIconTop,
    frostedIconMid = FrostedLightIconTop,
    frostedIconBottom = FrostedLightIconBottom,
)

val LocalGlassmorphicColors = staticCompositionLocalOf { DarkGlassmorphicColors }

/**
 * Convenience theme accessor for Fasynq's custom glassmorphic tokens alongside [MaterialTheme].
 */
object FasynqTheme {
    val glass: GlassmorphicColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassmorphicColors.current
}

val EveryToolDarkColorScheme = darkColorScheme(
    primary = VibrantTeal,                        // #14B8A6
    onPrimary = OnVibrantTealDark,
    primaryContainer = VibrantTealContainerDark,
    onPrimaryContainer = VibrantTeal,
    inversePrimary = StudioTealLight,
    secondary = StudioBlue,                       // #3B82F6
    onSecondary = Color.White,
    secondaryContainer = StudioBlueContainerDark,
    onSecondaryContainer = OnStudioBlueContainerDark,
    tertiary = SemanticSuccess,
    onTertiary = Color(0xFF042211),
    tertiaryContainer = SemanticSuccessContainerDark,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = DeepCharcoal,                    // #0B0F17
    onBackground = OffWhite,
    surface = DarkGraphite,                       // #131A26
    onSurface = OffWhite,
    surfaceVariant = ElevatedDark,
    onSurfaceVariant = MutedSlate,
    surfaceTint = VibrantTeal,
    inverseSurface = OffWhite,
    inverseOnSurface = DeepCharcoal,
    surfaceContainerLowest = DeepCharcoal,        // #0B0F17
    surfaceContainerLow = DarkGraphite,           // #131A26
    surfaceContainer = ElevatedDark,
    surfaceContainerHigh = HigherDarkSurface,
    surfaceContainerHighest = Color(0xFF2D384B),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    scrim = Color(0xB305080E),
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorContainerDark,
    onErrorContainer = Color(0xFFFCA5A5),
)

val EveryToolLightColorScheme = lightColorScheme(
    primary = StudioTealLight,
    onPrimary = Color.White,
    primaryContainer = StudioTealContainerLight,
    onPrimaryContainer = Color(0xFF115E59),
    inversePrimary = VibrantTeal,
    secondary = StudioBlueLight,
    onSecondary = Color.White,
    secondaryContainer = StudioBlueContainerLight,
    onSecondaryContainer = OnStudioBlueContainerLight,
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF14532D),
    background = StudioLightBg,
    onBackground = StudioTextPrimaryLight,
    surface = StudioLightSurface,
    onSurface = StudioTextPrimaryLight,
    surfaceVariant = StudioLightElevated,
    onSurfaceVariant = StudioTextSecondaryLight,
    surfaceTint = StudioTealLight,
    inverseSurface = DarkGraphite,
    inverseOnSurface = OffWhite,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudioLightBg,
    surfaceContainer = StudioLightSurface,
    surfaceContainerHigh = StudioLightElevated,
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = StudioLightOutline,
    outlineVariant = StudioLightOutlineSubtle,
    scrim = Color(0x800B0F17),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

val EveryToolShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FasynqTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    EveryToolTheme(
        themeMode = themeMode,
        content = content,
    )
}

@Composable
fun EveryToolTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) EveryToolDarkColorScheme else EveryToolLightColorScheme
    val glassColors = if (useDarkTheme) DarkGlassmorphicColors else LightGlassmorphicColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalGlassmorphicColors provides glassColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = EveryToolShapes,
            content = content,
        )
    }
}
