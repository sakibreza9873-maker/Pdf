package com.example.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DarkGlassmorphicColors
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkOutlineSubtle
import com.example.ui.theme.ElevatedDark
import com.example.ui.theme.EveryToolShapes
import com.example.ui.theme.HigherDarkSurface
import com.example.ui.theme.LightGlassmorphicColors
import com.example.ui.theme.LocalGlassmorphicColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.OffWhite
import com.example.ui.theme.OnStudioBlueContainerDark
import com.example.ui.theme.OnStudioBlueContainerLight
import com.example.ui.theme.OnVibrantTealDark
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticErrorContainerDark
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticSuccessContainerDark
import com.example.ui.theme.StudioBlueContainerDark
import com.example.ui.theme.StudioBlueContainerLight
import com.example.ui.theme.StudioBlueLight
import com.example.ui.theme.StudioLightBg
import com.example.ui.theme.StudioLightElevated
import com.example.ui.theme.StudioLightOutline
import com.example.ui.theme.StudioLightOutlineSubtle
import com.example.ui.theme.StudioLightSurface
import com.example.ui.theme.StudioTealContainerLight
import com.example.ui.theme.StudioTealLight
import com.example.ui.theme.StudioTextPrimaryLight
import com.example.ui.theme.StudioTextSecondaryLight
import com.example.ui.theme.Typography
import com.example.ui.theme.VibrantTealContainerDark

/**
 * Core glassmorphic surface and primary accent colors for Fasynq's MaterialTheme.
 */
object GlassThemeColors {
    val SurfaceBase = Color(0xFF0B0F17)       // #0B0F17 Deep dark backdrop
    val SurfaceGlass = Color(0xFF131A26)      // #131A26 Frosted dark glass surface
    val AccentPrimary = Color(0xFF14B8A6)     // #14B8A6 Luminous cyan-teal accent
    val AccentSecondary = Color(0xFF3B82F6)   // #3B82F6 Electric blue accent
}

val GlassmorphicDarkColorScheme = darkColorScheme(
    primary = GlassThemeColors.AccentPrimary,
    onPrimary = OnVibrantTealDark,
    primaryContainer = VibrantTealContainerDark,
    onPrimaryContainer = GlassThemeColors.AccentPrimary,
    inversePrimary = StudioTealLight,
    secondary = GlassThemeColors.AccentSecondary,
    onSecondary = Color.White,
    secondaryContainer = StudioBlueContainerDark,
    onSecondaryContainer = OnStudioBlueContainerDark,
    tertiary = SemanticSuccess,
    onTertiary = Color(0xFF042211),
    tertiaryContainer = SemanticSuccessContainerDark,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = GlassThemeColors.SurfaceBase,
    onBackground = OffWhite,
    surface = GlassThemeColors.SurfaceGlass,
    onSurface = OffWhite,
    surfaceVariant = ElevatedDark,
    onSurfaceVariant = MutedSlate,
    surfaceTint = GlassThemeColors.AccentPrimary,
    inverseSurface = OffWhite,
    inverseOnSurface = GlassThemeColors.SurfaceBase,
    surfaceContainerLowest = GlassThemeColors.SurfaceBase,
    surfaceContainerLow = GlassThemeColors.SurfaceGlass,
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

val GlassmorphicLightColorScheme = lightColorScheme(
    primary = StudioTealLight,
    onPrimary = Color.White,
    primaryContainer = StudioTealContainerLight,
    onPrimaryContainer = Color(0xFF115E59),
    inversePrimary = GlassThemeColors.AccentPrimary,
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
    inverseSurface = GlassThemeColors.SurfaceGlass,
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

/**
 * Application-wide glassmorphic [MaterialTheme] for Fasynq built around
 * #0B0F17, #131A26, #14B8A6, and #3B82F6.
 */
@Composable
fun FasynqGlassTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) GlassmorphicDarkColorScheme else GlassmorphicLightColorScheme
    val glassTokens = if (useDarkTheme) DarkGlassmorphicColors else LightGlassmorphicColors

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

    CompositionLocalProvider(LocalGlassmorphicColors provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = EveryToolShapes,
            content = content,
        )
    }
}
