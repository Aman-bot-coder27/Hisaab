package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Hisaab — Tactile Obsidian & Brushed Gold Design System Tokens (DESIGN.md)
// ============================================================================

val ObsidianBackground = Color(0xFF0B0D11)
val ObsidianOnBackground = Color(0xFFF4F5F8)

val TitaniumSurface = Color(0xFF151820)
val TitaniumOnSurface = Color(0xFFF4F5F8)

val RecessedSurface = Color(0xFF0F1218)
val RecessedOnSurface = Color(0xFFE0E2ED)

val ElevatedSurface = Color(0xFF1B1F2A)
val ElevatedOnSurface = Color(0xFFF4F5F8)

val MutedText = Color(0xFF949AA8)
val SpecularHighlight = Color(0xFF2C3240)
val TitaniumOutline = Color(0xFF242936)

val BrushedGoldPrimary = Color(0xFFE5A93C)
val BrushedGoldTopSheen = Color(0xFFF0B94E)
val BrushedGoldBottomSheen = Color(0xFFD99B2B)
val BrushedGoldOnPrimary = Color(0xFF1F1400)
val BrushedGoldContainer = Color(0xFF2B2110)
val BrushedGoldOnContainer = Color(0xFFFABC4D)

val MintEmeraldReceivable = Color(0xFF2CEAA3)
val MintEmeraldOnReceivable = Color(0xFF002113)
val MintEmeraldContainer = Color(0xFF0B241C)
val MintEmeraldOnContainer = Color(0xFF2CEAA3)

val CoralRedPayable = Color(0xFFFF5A65)
val CoralRedOnPayable = Color(0xFF400009)
val CoralRedContainer = Color(0xFF2A1217)
val CoralRedOnContainer = Color(0xFFFF5A65)

val Neutral70 = Color(0xFFA9ABB6)
val Neutral50 = Color(0xFF747781)

// Semantic Status Colors (Mapped to Tactile Obsidian tokens)
val HisaabSuccess = MintEmeraldReceivable
val HisaabOnSuccess = MintEmeraldOnReceivable
val HisaabSuccessContainer = MintEmeraldContainer
val HisaabOnSuccessContainer = MintEmeraldOnContainer

val HisaabWarning = BrushedGoldPrimary
val HisaabOnWarning = BrushedGoldOnPrimary
val HisaabWarningContainer = BrushedGoldContainer
val HisaabOnWarningContainer = BrushedGoldOnContainer

// Core Material 3 Token Mappings (Obsidian & Brushed Gold)
val DarkPrimary = BrushedGoldPrimary
val DarkOnPrimary = BrushedGoldOnPrimary
val DarkPrimaryContainer = BrushedGoldContainer
val DarkOnPrimaryContainer = BrushedGoldOnContainer

val DarkSecondary = MintEmeraldReceivable
val DarkOnSecondary = MintEmeraldOnReceivable
val DarkSecondaryContainer = MintEmeraldContainer
val DarkOnSecondaryContainer = MintEmeraldOnContainer

val DarkTertiary = BrushedGoldOnContainer
val DarkOnTertiary = BrushedGoldOnPrimary
val DarkTertiaryContainer = BrushedGoldContainer
val DarkOnTertiaryContainer = BrushedGoldOnContainer

val DarkError = CoralRedPayable
val DarkOnError = CoralRedOnPayable
val DarkErrorContainer = CoralRedContainer
val DarkOnErrorContainer = CoralRedOnContainer

val DarkBackground = ObsidianBackground
val DarkOnBackground = ObsidianOnBackground
val DarkSurface = TitaniumSurface
val DarkSurfaceDim = ObsidianBackground
val DarkSurfaceBright = ElevatedSurface
val DarkSurfaceContainerLowest = RecessedSurface
val DarkSurfaceContainerLow = TitaniumSurface
val DarkSurfaceContainer = TitaniumSurface
val DarkSurfaceContainerHigh = ElevatedSurface
val DarkSurfaceContainerHighest = ElevatedSurface
val DarkOnSurface = TitaniumOnSurface
val DarkSurfaceVariant = ElevatedSurface
val DarkOnSurfaceVariant = MutedText
val DarkOutline = SpecularHighlight
val DarkOutlineVariant = TitaniumOutline
val DarkInverseSurface = TitaniumOnSurface
val DarkInverseOnSurface = ObsidianBackground
val DarkInversePrimary = BrushedGoldBottomSheen

// Light mode aliases use the same Tactile Obsidian & Brushed Gold tokens so the design system
// remains consistent even if a legacy profile has darkMode = false stored in Firestore.
val LightPrimary = DarkPrimary
val LightOnPrimary = DarkOnPrimary
val LightPrimaryContainer = DarkPrimaryContainer
val LightOnPrimaryContainer = DarkOnPrimaryContainer
val LightSecondary = DarkSecondary
val LightOnSecondary = DarkOnSecondary
val LightSecondaryContainer = DarkSecondaryContainer
val LightOnSecondaryContainer = DarkOnSecondaryContainer
val LightTertiary = DarkTertiary
val LightOnTertiary = DarkOnTertiary
val LightTertiaryContainer = DarkTertiaryContainer
val LightOnTertiaryContainer = DarkOnTertiaryContainer
val LightError = DarkError
val LightOnError = DarkOnError
val LightErrorContainer = DarkErrorContainer
val LightOnErrorContainer = DarkOnErrorContainer
val LightBackground = DarkBackground
val LightOnBackground = DarkOnBackground
val LightSurface = DarkSurface
val LightSurfaceDim = DarkSurfaceDim
val LightSurfaceBright = DarkSurfaceBright
val LightSurfaceContainerLowest = DarkSurfaceContainerLowest
val LightSurfaceContainerLow = DarkSurfaceContainerLow
val LightSurfaceContainer = DarkSurfaceContainer
val LightSurfaceContainerHigh = DarkSurfaceContainerHigh
val LightSurfaceContainerHighest = DarkSurfaceContainerHighest
val LightOnSurface = DarkOnSurface
val LightSurfaceVariant = DarkSurfaceVariant
val LightOnSurfaceVariant = DarkOnSurfaceVariant
val LightOutline = DarkOutline
val LightOutlineVariant = DarkOutlineVariant
val LightInverseSurface = DarkInverseSurface
val LightInverseOnSurface = DarkInverseOnSurface
val LightInversePrimary = DarkInversePrimary
