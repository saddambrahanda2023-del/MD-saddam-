package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AppFontSize
import com.example.core.AppThemeMode
import com.example.core.RoyalThemePreset

@Immutable
data class RoyalPalette(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glowPrimary: Color,
    val glowGold: Color,
    val surface: Color,
    val card: Color,
    val selectedCard: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val goldAccent: Color,
    val goldHighlight: Color,
    val borderSubtle: Color,
    val navBarContainer: Color,
    val danger: Color,
)

private fun buildRoyalPalette(
    themeMode: AppThemeMode,
    preset: RoyalThemePreset,
): RoyalPalette {
    val goldPrimary = when (preset) {
        RoyalThemePreset.IMPERIAL_GOLD -> GoldImperial
        RoyalThemePreset.SAPPHIRE_CROWN -> GoldChampagne
        RoyalThemePreset.REGAL_BRONZE -> RegalBronzeGold
        RoyalThemePreset.ROYAL_BLACK_GOLD -> GoldImperial
    }
    val goldLight = when (preset) {
        RoyalThemePreset.IMPERIAL_GOLD -> GoldChampagne
        RoyalThemePreset.SAPPHIRE_CROWN -> GoldImperial
        RoyalThemePreset.REGAL_BRONZE -> RegalBronzeLight
        RoyalThemePreset.ROYAL_BLACK_GOLD -> GoldChampagne
    }

    return if (themeMode == AppThemeMode.LIGHT) {
        RoyalPalette(
            isDark = false,
            backgroundTop = when (preset) {
                RoyalThemePreset.SAPPHIRE_CROWN -> Color(0xFFEDF2FC)
                RoyalThemePreset.ROYAL_BLACK_GOLD -> Color(0xFFF5F3EC)
                else -> RoyalIvoryBg
            },
            backgroundBottom = RoyalIvoryBg,
            glowPrimary = when (preset) {
                RoyalThemePreset.SAPPHIRE_CROWN -> SapphireGlowAccent.copy(alpha = 0.16f)
                RoyalThemePreset.ROYAL_BLACK_GOLD -> GoldBurnished.copy(alpha = 0.14f)
                else -> RoyalSapphire.copy(alpha = 0.12f)
            },
            glowGold = goldPrimary.copy(alpha = 0.16f),
            surface = RoyalPearlSurface,
            card = RoyalCreamCard,
            selectedCard = RoyalSapphireTint,
            textPrimary = RoyalInkPrimary,
            textSecondary = RoyalInkSecondary,
            goldAccent = GoldLightAccent,
            goldHighlight = RoyalInkPrimary,
            borderSubtle = RoyalLightBorder,
            navBarContainer = RoyalPearlSurface,
            danger = ErrorCrimsonLight,
        )
    } else {
        val isObsidian = preset == RoyalThemePreset.ROYAL_BLACK_GOLD
        RoyalPalette(
            isDark = true,
            backgroundTop = when (preset) {
                RoyalThemePreset.IMPERIAL_GOLD -> RoyalNavyDeep
                RoyalThemePreset.SAPPHIRE_CROWN -> SapphireBrightBg
                RoyalThemePreset.REGAL_BRONZE -> RegalObsidianBg
                RoyalThemePreset.ROYAL_BLACK_GOLD -> RoyalObsidianBlack
            },
            backgroundBottom = when (preset) {
                RoyalThemePreset.REGAL_BRONZE -> RegalObsidianBg
                RoyalThemePreset.ROYAL_BLACK_GOLD -> RoyalObsidianBlack
                else -> RoyalMidnight
            },
            glowPrimary = when (preset) {
                RoyalThemePreset.SAPPHIRE_CROWN -> SapphireGlowAccent.copy(alpha = 0.3f)
                RoyalThemePreset.ROYAL_BLACK_GOLD -> GoldBurnished.copy(alpha = 0.16f)
                else -> RoyalIndigoGlow.copy(alpha = 0.24f)
            },
            glowGold = goldPrimary.copy(alpha = if (isObsidian) 0.18f else 0.14f),
            surface = if (isObsidian) RoyalObsidianSurface else RoyalBlueSurface,
            card = if (isObsidian) RoyalObsidianCard else RoyalBlueCard,
            selectedCard = if (isObsidian) RoyalObsidianBorder else RoyalSapphire,
            textPrimary = IvoryWhite,
            textSecondary = SilverMist,
            goldAccent = goldPrimary,
            goldHighlight = goldLight,
            borderSubtle = if (isObsidian) RoyalObsidianBorder else SubtleRoyalBorder,
            navBarContainer = if (isObsidian) RoyalObsidianSurface else RoyalNavyDeep,
            danger = ErrorCrimson,
        )
    }
}

val LocalRoyalPalette = staticCompositionLocalOf {
    buildRoyalPalette(AppThemeMode.DARK, RoyalThemePreset.IMPERIAL_GOLD)
}

private fun buildColorScheme(palette: RoyalPalette): ColorScheme =
    if (palette.isDark) {
        darkColorScheme(
            primary = palette.goldAccent,
            onPrimary = GoldInk,
            primaryContainer = GoldAntique,
            onPrimaryContainer = palette.goldHighlight,
            secondary = RoyalSapphire,
            onSecondary = IvoryWhite,
            secondaryContainer = palette.card,
            onSecondaryContainer = palette.goldHighlight,
            tertiary = RoyalIndigoGlow,
            onTertiary = IvoryWhite,
            tertiaryContainer = palette.surface,
            onTertiaryContainer = IvoryWhite,
            background = palette.backgroundBottom,
            onBackground = palette.textPrimary,
            surface = palette.backgroundTop,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = palette.backgroundBottom,
            surfaceContainerLow = palette.backgroundTop,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.card,
            surfaceContainerHighest = palette.selectedCard,
            outline = GoldBurnished,
            outlineVariant = palette.borderSubtle,
            error = ErrorCrimson,
            onError = GoldInk,
            errorContainer = ErrorContainerDark,
            onErrorContainer = IvoryWhite,
        )
    } else {
        lightColorScheme(
            primary = palette.goldAccent,
            onPrimary = RoyalPearlSurface,
            primaryContainer = RoyalSapphireTint,
            onPrimaryContainer = RoyalInkPrimary,
            secondary = RoyalSapphire,
            onSecondary = RoyalPearlSurface,
            secondaryContainer = RoyalCreamCard,
            onSecondaryContainer = RoyalInkPrimary,
            tertiary = RoyalIndigoGlow,
            onTertiary = RoyalPearlSurface,
            tertiaryContainer = RoyalPearlSurface,
            onTertiaryContainer = RoyalInkPrimary,
            background = palette.backgroundBottom,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary,
            surfaceContainerLowest = RoyalPearlSurface,
            surfaceContainerLow = RoyalIvoryBg,
            surfaceContainer = RoyalPearlSurface,
            surfaceContainerHigh = RoyalCreamCard,
            surfaceContainerHighest = RoyalSapphireTint,
            outline = GoldLightAccent,
            outlineVariant = palette.borderSubtle,
            error = ErrorCrimsonLight,
            onError = RoyalPearlSurface,
            errorContainer = ErrorContainerLight,
            onErrorContainer = ErrorCrimsonLight,
        )
    }

private val SaddamShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object RoyalBrushes {
    val backgroundGradient: Brush
        get() = Brush.verticalGradient(
            colors = listOf(RoyalNavyDeep, RoyalMidnight, RoyalMidnight),
        )

    val goldShimmerGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(GoldChampagne, GoldImperial, GoldBurnished),
        )

    val goldBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                GoldChampagne.copy(alpha = 0.7f),
                GoldBurnished.copy(alpha = 0.35f),
                GoldImperial.copy(alpha = 0.65f),
            ),
        )

    val cardGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(RoyalBlueCard, RoyalBlueSurface),
        )
}

@Composable
fun SaddamAiProTheme(
    isHindi: Boolean = false,
    themeMode: AppThemeMode = AppThemeMode.DARK,
    royalPreset: RoyalThemePreset = RoyalThemePreset.IMPERIAL_GOLD,
    fontSize: AppFontSize = AppFontSize.NORMAL,
    content: @Composable () -> Unit,
) {
    val palette = remember(themeMode, royalPreset) {
        buildRoyalPalette(themeMode = themeMode, preset = royalPreset)
    }
    val colorScheme = remember(palette) { buildColorScheme(palette) }
    val typography = remember(isHindi, fontSize) {
        buildSaddamTypography(isHindi = isHindi, fontScale = fontSize.scale)
    }
    CompositionLocalProvider(LocalRoyalPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SaddamShapes,
            content = content,
        )
    }
}
