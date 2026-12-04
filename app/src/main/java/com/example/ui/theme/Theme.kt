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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class HisaabSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val isDark: Boolean
)

val LocalHisaabColors = staticCompositionLocalOf {
    HisaabSemanticColors(
        success = HisaabSuccess,
        onSuccess = HisaabOnSuccess,
        successContainer = HisaabSuccessContainer,
        onSuccessContainer = HisaabOnSuccessContainer,
        warning = HisaabWarning,
        onWarning = HisaabOnWarning,
        warningContainer = HisaabWarningContainer,
        onWarningContainer = HisaabOnWarningContainer,
        isDark = false
    )
}

private val HisaabLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary
)

private val HisaabDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary
)

val HisaabShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(9999.dp)
)

@Composable
fun HisaabTheme(
    themeMode: String = "LIGHT", // "LIGHT", "DARK", "SYSTEM"
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "SYSTEM" -> systemDark
        else -> false
    }

    val colorScheme = if (darkTheme) HisaabDarkColorScheme else HisaabLightColorScheme
    val semanticColors = if (darkTheme) {
        HisaabSemanticColors(
            success = Color(0xFF4ADE80),
            onSuccess = Color(0xFF052E16),
            successContainer = Color(0xFF14532D),
            onSuccessContainer = Color(0xFFDCFCE7),
            warning = Color(0xFFFBBF24),
            onWarning = Color(0xFF451A03),
            warningContainer = Color(0xFF78350F),
            onWarningContainer = Color(0xFFFEF3C7),
            isDark = true
        )
    } else {
        HisaabSemanticColors(
            success = HisaabSuccess,
            onSuccess = HisaabOnSuccess,
            successContainer = HisaabSuccessContainer,
            onSuccessContainer = HisaabOnSuccessContainer,
            warning = HisaabWarning,
            onWarning = HisaabOnWarning,
            warningContainer = HisaabWarningContainer,
            onWarningContainer = HisaabOnWarningContainer,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalHisaabColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HisaabShapes,
            content = content
        )
    }
}

@Composable
fun HisaabTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    HisaabTheme(
        themeMode = if (darkTheme) "DARK" else "LIGHT",
        content = content
    )
}

object HisaabColors {
    val surfaceContainerLowest: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLowest
    val surfaceContainerLow: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceContainer: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer
    val surfaceContainerHigh: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceContainerHighest: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest
    val success: Color
        @Composable get() = LocalHisaabColors.current.success
    val successContainer: Color
        @Composable get() = LocalHisaabColors.current.successContainer
    val warning: Color
        @Composable get() = LocalHisaabColors.current.warning
    val warningContainer: Color
        @Composable get() = LocalHisaabColors.current.warningContainer
    val error: Color
        @Composable get() = MaterialTheme.colorScheme.error
    val errorContainer: Color
        @Composable get() = MaterialTheme.colorScheme.errorContainer
}

