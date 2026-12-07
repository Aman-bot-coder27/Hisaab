package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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
        success = MintEmeraldReceivable,
        onSuccess = MintEmeraldOnReceivable,
        successContainer = MintEmeraldContainer,
        onSuccessContainer = MintEmeraldOnContainer,
        warning = BrushedGoldPrimary,
        onWarning = BrushedGoldOnPrimary,
        warningContainer = BrushedGoldContainer,
        onWarningContainer = BrushedGoldOnContainer,
        isDark = true
    )
}

private val HisaabObsidianColorScheme = darkColorScheme(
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
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun HisaabTheme(
    themeMode: String = "DARK", // Tactile Obsidian & Brushed Gold
    content: @Composable () -> Unit
) {
    val semanticColors = HisaabSemanticColors(
        success = MintEmeraldReceivable,
        onSuccess = MintEmeraldOnReceivable,
        successContainer = MintEmeraldContainer,
        onSuccessContainer = MintEmeraldOnContainer,
        warning = BrushedGoldPrimary,
        onWarning = BrushedGoldOnPrimary,
        warningContainer = BrushedGoldContainer,
        onWarningContainer = BrushedGoldOnContainer,
        isDark = true
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(LocalHisaabColors provides semanticColors) {
        MaterialTheme(
            colorScheme = HisaabObsidianColorScheme,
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
        themeMode = if (darkTheme) "DARK" else "DARK",
        content = content
    )
}

object HisaabColors {
    val background: Color
        @Composable get() = ObsidianBackground
    val surface: Color
        @Composable get() = TitaniumSurface
    val onSurface: Color
        @Composable get() = DarkOnSurface
    val surfaceRecessed: Color
        @Composable get() = RecessedSurface
    val surfaceElevated: Color
        @Composable get() = ElevatedSurface
    val surfaceMuted: Color
        @Composable get() = MutedText
    val specular: Color
        @Composable get() = SpecularHighlight
    val outline: Color
        @Composable get() = TitaniumOutline
    val primary: Color
        @Composable get() = BrushedGoldPrimary
    val onPrimary: Color
        @Composable get() = BrushedGoldOnPrimary
    val primaryContainer: Color
        @Composable get() = BrushedGoldContainer
    val onPrimaryContainer: Color
        @Composable get() = BrushedGoldOnContainer
    val receivable: Color
        @Composable get() = MintEmeraldReceivable
    val onReceivable: Color
        @Composable get() = MintEmeraldOnReceivable
    val receivableContainer: Color
        @Composable get() = MintEmeraldContainer
    val payable: Color
        @Composable get() = CoralRedPayable
    val onPayable: Color
        @Composable get() = CoralRedOnPayable
    val payableContainer: Color
        @Composable get() = CoralRedContainer

    // Standard M3 container accessors mapped to Tactile Obsidian tokens
    val surfaceContainerLowest: Color
        @Composable get() = TitaniumSurface
    val surfaceContainerLow: Color
        @Composable get() = RecessedSurface
    val surfaceContainer: Color
        @Composable get() = TitaniumSurface
    val surfaceContainerHigh: Color
        @Composable get() = ElevatedSurface
    val surfaceContainerHighest: Color
        @Composable get() = ElevatedSurface
    val success: Color
        @Composable get() = LocalHisaabColors.current.success
    val onSuccess: Color
        @Composable get() = LocalHisaabColors.current.onSuccess
    val successContainer: Color
        @Composable get() = LocalHisaabColors.current.successContainer
    val warning: Color
        @Composable get() = LocalHisaabColors.current.warning
    val onWarning: Color
        @Composable get() = LocalHisaabColors.current.onWarning
    val warningContainer: Color
        @Composable get() = LocalHisaabColors.current.warningContainer
    val error: Color
        @Composable get() = MaterialTheme.colorScheme.error
    val errorContainer: Color
        @Composable get() = MaterialTheme.colorScheme.errorContainer
}
