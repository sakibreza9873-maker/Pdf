package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppColorTheme
import com.example.ui.screens.LocalSplashAuthPalette
import com.example.ui.screens.SplashAuthColors
import com.example.ui.screens.SplashAuthPalette

enum class AppThemeMode {
    DARK,
    LIGHT,
    AMOLED,
    SYSTEM,
}

@Immutable
data class GlassmorphicColors(
    val isDark: Boolean,
    val isAmoled: Boolean = false,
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
    val iconAccent: Color = FasynqIconAccent,
    val supportingText: Color = FasynqSupportingText,
)

val DarkGlassmorphicColors = GlassmorphicColors(
    isDark = true,
    isAmoled = false,
    surfaceBase = DeepCharcoal,
    surfaceGlass = DarkGraphite,
    surfaceCardContainer = DarkGraphite,
    surfaceCardFillTop = DarkGraphite,
    surfaceCardFillBottom = DarkGraphite,
    surfaceModal = ElevatedDark,
    surfaceNavCapsule = DarkGraphite,
    accentPrimary = VibrantTeal,
    accentSecondary = StudioBlue,
    glowCyan = FasynqIconAccent,
    glowIndigo = LuminousIndigo,
    ambientTeal = AmbientTealDeep,
    ambientIndigo = AmbientIndigoDeep,
    borderSubtle = FasynqIconAccent.copy(alpha = 0.16f),
    borderHighlight = VibrantTeal,
    frostedIconTop = OffWhite,
    frostedIconMid = FasynqIconAccent,
    frostedIconBottom = FasynqSupportingText,
    iconAccent = FasynqIconAccent,
    supportingText = FasynqSupportingText,
)

val LightGlassmorphicColors = GlassmorphicColors(
    isDark = false,
    isAmoled = false,
    surfaceBase = StudioLightBg,
    surfaceGlass = StudioLightSurface,
    surfaceCardContainer = StudioLightSurface,
    surfaceCardFillTop = StudioLightSurface,
    surfaceCardFillBottom = StudioLightSurface,
    surfaceModal = StudioLightSurface,
    surfaceNavCapsule = StudioLightSurface,
    accentPrimary = StudioTealLight,
    accentSecondary = StudioTealAccentLight,
    glowCyan = StudioTealLight,
    glowIndigo = StudioTealAccentLight,
    ambientTeal = StudioLightGlow,
    ambientIndigo = StudioLightElevated,
    borderSubtle = StudioTealLight.copy(alpha = 0.14f),
    borderHighlight = StudioTealLight,
    frostedIconTop = FrostedLightIconTop,
    frostedIconMid = FrostedLightIconTop,
    frostedIconBottom = StudioTextSecondaryLight,
    iconAccent = StudioTealLight,
    supportingText = StudioTextSecondaryLight,
)

val LocalGlassmorphicColors = staticCompositionLocalOf { LightGlassmorphicColors }

object FasynqTheme {
    val glass: GlassmorphicColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassmorphicColors.current
}

val EveryToolDarkColorScheme = darkColorScheme(
    primary = VibrantTeal,
    onPrimary = Color(0xFF04221F),
    primaryContainer = VibrantTealContainerDark,
    onPrimaryContainer = FasynqIconAccent,
    inversePrimary = StudioTealLight,
    secondary = StudioBlue,
    onSecondary = Color.White,
    secondaryContainer = StudioBlueContainerDark,
    onSecondaryContainer = OnStudioBlueContainerDark,
    tertiary = SemanticSuccess,
    onTertiary = Color(0xFF042211),
    tertiaryContainer = SemanticSuccessContainerDark,
    onTertiaryContainer = Color(0xFF86EFAC),
    background = DeepCharcoal,
    onBackground = OffWhite,
    surface = DarkGraphite,
    onSurface = OffWhite,
    surfaceVariant = ElevatedDark,
    onSurfaceVariant = FasynqSupportingText,
    surfaceTint = VibrantTeal,
    inverseSurface = OffWhite,
    inverseOnSurface = DeepCharcoal,
    surfaceContainerLowest = DeepCharcoal,
    surfaceContainerLow = DarkGraphite,
    surfaceContainer = ElevatedDark,
    surfaceContainerHigh = HigherDarkSurface,
    surfaceContainerHighest = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    scrim = Color(0xC004070D),
    error = SemanticError,
    onError = Color.White,
    errorContainer = SemanticErrorContainerDark,
    onErrorContainer = Color(0xFFFCA5A5),
)

val EveryToolLightColorScheme = lightColorScheme(
    primary = StudioTealLight,
    onPrimary = Color.White,
    primaryContainer = StudioTealContainerLight,
    onPrimaryContainer = Color(0xFF005F55),
    inversePrimary = VibrantTeal,
    secondary = StudioTealAccentLight,
    onSecondary = Color.White,
    secondaryContainer = StudioBlueContainerLight,
    onSecondaryContainer = OnStudioBlueContainerLight,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = StudioLightBg,
    onBackground = StudioTextPrimaryLight,
    surface = StudioLightSurface,
    onSurface = StudioTextPrimaryLight,
    surfaceVariant = StudioLightElevated,
    onSurfaceVariant = StudioTextSecondaryLight,
    surfaceTint = Color.White,
    inverseSurface = DarkGraphite,
    inverseOnSurface = OffWhite,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudioLightBg,
    surfaceContainer = StudioLightSurface,
    surfaceContainerHigh = StudioLightElevated,
    surfaceContainerHighest = StudioLightOutline,
    outline = StudioLightOutline,
    outlineVariant = StudioLightOutlineSubtle,
    scrim = Color(0x800F172A),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

val EveryToolShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FasynqTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    colorTheme: AppColorTheme = AppColorTheme.FASYNQ_NIGHT,
    content: @Composable () -> Unit,
) {
    EveryToolTheme(
        themeMode = themeMode,
        colorTheme = colorTheme,
        content = content,
    )
}

@Composable
fun EveryToolTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    colorTheme: AppColorTheme = AppColorTheme.FASYNQ_NIGHT,
    content: @Composable () -> Unit,
) {
    val isAmoled = themeMode == AppThemeMode.AMOLED
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val reducedMotion = rememberReducedMotion()
    val themeAnimSpec = tween<Color>(durationMillis = if (reducedMotion) 0 else FasynqMotion.ThemeTransitionMs)

    val darkPrimary = Color(colorTheme.primaryHex)
    val darkSecondary = Color(colorTheme.secondaryHex)
    val darkGlowPrimary = Color(colorTheme.glowPrimaryHex)
    val darkGlowSecondary = Color(colorTheme.glowSecondaryHex)
    val lightPrimary = Color(colorTheme.lightPrimaryHex)
    val lightSecondary = Color(colorTheme.lightSecondaryHex)

    val targetDarkBg = if (isAmoled) AmoledBlack else Color(colorTheme.darkBgHex)
    val targetDarkSurface = if (isAmoled) AmoledSurface else Color(colorTheme.darkSurfaceHex)
    val targetDarkElevated = if (isAmoled) AmoledElevated else lerp(targetDarkSurface, darkPrimary, 0.08f)
    val targetDarkHigher = if (isAmoled) Color(0xFF141C27) else lerp(targetDarkSurface, darkPrimary, 0.14f)
    val targetDarkOutline = if (isAmoled) AmoledOutline else FasynqIconAccent.copy(alpha = 0.13f)
    val targetDarkOutlineSubtle = if (isAmoled) AmoledOutlineSubtle else FasynqIconAccent.copy(alpha = 0.08f)

    val targetLightBg = lerp(StudioLightBg, Color(colorTheme.lightBgHex), 0.35f)
    val targetLightSurface = Color.White
    val targetLightElevated = lerp(StudioLightElevated, lightPrimary, 0.04f)
    val targetLightOutline = lightPrimary.copy(alpha = 0.11f)
    val targetLightOutlineSubtle = lightPrimary.copy(alpha = 0.07f)

    val targetPrimary = if (useDarkTheme) darkPrimary else lightPrimary
    val targetSecondary = if (useDarkTheme) darkSecondary else lightSecondary
    val targetBg = if (useDarkTheme) targetDarkBg else targetLightBg
    val targetSurface = if (useDarkTheme) targetDarkSurface else targetLightSurface
    val targetElevated = if (useDarkTheme) targetDarkElevated else targetLightElevated
    val targetOutline = if (useDarkTheme) targetDarkOutline else targetLightOutline
    val targetOutlineSubtle = if (useDarkTheme) targetDarkOutlineSubtle else targetLightOutlineSubtle

    // Smooth 250-350ms theme color transitions with zero white-flash or flicker
    val animPrimary by animateColorAsState(targetPrimary, themeAnimSpec, label = "theme_primary")
    val animSecondary by animateColorAsState(targetSecondary, themeAnimSpec, label = "theme_secondary")
    val animBg by animateColorAsState(targetBg, themeAnimSpec, label = "theme_bg")
    val animSurface by animateColorAsState(targetSurface, themeAnimSpec, label = "theme_surface")
    val animElevated by animateColorAsState(targetElevated, themeAnimSpec, label = "theme_elevated")
    val animOutline by animateColorAsState(targetOutline, themeAnimSpec, label = "theme_outline")
    val animOutlineSubtle by animateColorAsState(targetOutlineSubtle, themeAnimSpec, label = "theme_outline_subtle")

    val colorScheme = if (useDarkTheme) {
        EveryToolDarkColorScheme.copy(
            primary = animPrimary,
            onPrimary = Color(0xFF04221F),
            primaryContainer = lerp(animSurface, animPrimary, 0.22f),
            onPrimaryContainer = darkGlowPrimary,
            inversePrimary = lightPrimary,
            secondary = animSecondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(animSurface, animSecondary, 0.22f),
            onSecondaryContainer = darkGlowSecondary,
            background = animBg,
            onBackground = Color(0xFFF1F5F9),
            surface = animSurface,
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = animElevated,
            onSurfaceVariant = FasynqSupportingText,
            surfaceTint = animPrimary,
            surfaceContainerLowest = animBg,
            surfaceContainerLow = animSurface,
            surfaceContainer = animElevated,
            surfaceContainerHigh = targetDarkHigher,
            surfaceContainerHighest = lerp(animSurface, animPrimary, 0.24f),
            outline = animOutline,
            outlineVariant = animOutlineSubtle,
        )
    } else {
        EveryToolLightColorScheme.copy(
            primary = animPrimary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, animPrimary, 0.12f),
            onPrimaryContainer = animPrimary,
            inversePrimary = darkPrimary,
            secondary = animSecondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, animSecondary, 0.12f),
            onSecondaryContainer = animSecondary,
            background = animBg,
            onBackground = StudioTextPrimaryLight,
            surface = animSurface,
            onSurface = StudioTextPrimaryLight,
            surfaceVariant = animElevated,
            onSurfaceVariant = StudioTextSecondaryLight,
            surfaceTint = Color.White,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = animBg,
            surfaceContainer = Color.White,
            surfaceContainerHigh = animElevated,
            surfaceContainerHighest = lerp(Color.White, animPrimary, 0.14f),
            outline = animOutline,
            outlineVariant = animOutlineSubtle,
        )
    }

    val baseSplashPalette: SplashAuthPalette = when {
        isAmoled -> SplashAuthColors.Amoled
        useDarkTheme -> SplashAuthColors.Dark
        else -> SplashAuthColors.Light
    }

    val resolvedSplashPalette = baseSplashPalette.copy(
        surface = animBg,
        surfaceContainerLow = animElevated,
        cardSurface = animSurface,
        primary = animPrimary,
        primaryContainer = lerp(animPrimary, Color.Black, if (useDarkTheme) 0.18f else 0.08f),
        secondary = animSecondary,
        secondaryContainer = lerp(animSurface, animPrimary, if (useDarkTheme) 0.18f else 0.14f),
        onSecondaryContainer = if (useDarkTheme) FasynqIconAccent else lerp(animPrimary, Color.Black, 0.32f),
        outlineVariant = animOutline,
        supportingText = if (useDarkTheme) FasynqSupportingText else StudioTextSecondaryLight,
        iconAccent = if (useDarkTheme) FasynqIconAccent else animPrimary,
    )

    val glassColors = if (useDarkTheme) {
        DarkGlassmorphicColors.copy(
            isDark = true,
            isAmoled = isAmoled,
            surfaceBase = animBg,
            surfaceGlass = animSurface,
            surfaceCardContainer = animSurface,
            surfaceCardFillTop = animSurface,
            surfaceCardFillBottom = animSurface,
            surfaceModal = animElevated,
            surfaceNavCapsule = animSurface,
            accentPrimary = animPrimary,
            accentSecondary = animSecondary,
            glowCyan = darkGlowPrimary,
            glowIndigo = darkGlowSecondary,
            ambientTeal = animBg,
            ambientIndigo = animBg,
            borderSubtle = animOutline,
            borderHighlight = animPrimary.copy(alpha = 0.62f),
            frostedIconTop = OffWhite,
            frostedIconMid = FasynqIconAccent,
            frostedIconBottom = FasynqSupportingText,
            iconAccent = FasynqIconAccent,
            supportingText = FasynqSupportingText,
        )
    } else {
        LightGlassmorphicColors.copy(
            isDark = false,
            isAmoled = false,
            surfaceBase = animBg,
            surfaceGlass = Color.White,
            surfaceCardContainer = Color.White,
            surfaceCardFillTop = Color.White,
            surfaceCardFillBottom = Color.White,
            surfaceModal = Color.White,
            surfaceNavCapsule = Color.White,
            accentPrimary = animPrimary,
            accentSecondary = animSecondary,
            glowCyan = animPrimary,
            glowIndigo = animSecondary,
            ambientTeal = animBg,
            ambientIndigo = animElevated,
            borderSubtle = animOutline,
            borderHighlight = animPrimary.copy(alpha = 0.55f),
            frostedIconTop = StudioTextPrimaryLight,
            frostedIconMid = StudioTextPrimaryLight,
            frostedIconBottom = StudioTextSecondaryLight,
            iconAccent = animPrimary,
            supportingText = StudioTextSecondaryLight,
        )
    }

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

    CompositionLocalProvider(
        LocalGlassmorphicColors provides glassColors,
        LocalSplashAuthPalette provides resolvedSplashPalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = EveryToolShapes,
            content = content,
        )
    }
}
