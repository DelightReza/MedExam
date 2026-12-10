package com.medexam.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Clinical Teal (#006A6A) Seed Material 3 Tonal Palette — Light
val md_theme_light_primary = Color(0xFF006A6A)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFF9CF1F0)
val md_theme_light_onPrimaryContainer = Color(0xFF002020)

val md_theme_light_secondary = Color(0xFF4A6363)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFCCE8E7)
val md_theme_light_onSecondaryContainer = Color(0xFF051F1F)

val md_theme_light_tertiary = Color(0xFF5D4B8A)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFE6DEFF)
val md_theme_light_onTertiaryContainer = Color(0xFF1A0743)

val md_theme_light_error = Color(0xFFBA1A1A)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFFFDAD6)
val md_theme_light_onErrorContainer = Color(0xFF410002)

val md_theme_light_background = Color(0xFFF4FBF9)
val md_theme_light_onBackground = Color(0xFF161D1D)
val md_theme_light_surface = Color(0xFFF4FBF9)
val md_theme_light_onSurface = Color(0xFF161D1D)
val md_theme_light_surfaceVariant = Color(0xFFDAE5E4)
val md_theme_light_onSurfaceVariant = Color(0xFF3F4948)
val md_theme_light_outline = Color(0xFF6F7979)
val md_theme_light_outlineVariant = Color(0xFFBEC9C8)

val md_theme_light_surfaceContainerLowest = Color(0xFFFFFFFF)
val md_theme_light_surfaceContainerLow = Color(0xFFEEF5F4)
val md_theme_light_surfaceContainer = Color(0xFFE9EFEE)
val md_theme_light_surfaceContainerHigh = Color(0xFFE3EAE8)
val md_theme_light_surfaceContainerHighest = Color(0xFFDDE4E3)

// Clinical Teal (#006A6A) Seed Material 3 Tonal Palette — Dark
val md_theme_dark_primary = Color(0xFF80D5D4)
val md_theme_dark_onPrimary = Color(0xFF003737)
val md_theme_dark_primaryContainer = Color(0xFF004F50)
val md_theme_dark_onPrimaryContainer = Color(0xFF9CF1F0)

val md_theme_dark_secondary = Color(0xFFB0CCCB)
val md_theme_dark_onSecondary = Color(0xFF1B3534)
val md_theme_dark_secondaryContainer = Color(0xFF324B4B)
val md_theme_dark_onSecondaryContainer = Color(0xFFCCE8E7)

val md_theme_dark_tertiary = Color(0xFFCBB6FF)
val md_theme_dark_onTertiary = Color(0xFF2F1D59)
val md_theme_dark_tertiaryContainer = Color(0xFF463471)
val md_theme_dark_onTertiaryContainer = Color(0xFFE6DEFF)

val md_theme_dark_error = Color(0xFFFFB4AB)
val md_theme_dark_onError = Color(0xFF690005)
val md_theme_dark_errorContainer = Color(0xFF93000A)
val md_theme_dark_onErrorContainer = Color(0xFFFFDAD6)

val md_theme_dark_background = Color(0xFF0E1514)
val md_theme_dark_onBackground = Color(0xFFDDE4E3)
val md_theme_dark_surface = Color(0xFF0E1514)
val md_theme_dark_onSurface = Color(0xFFDDE4E3)
val md_theme_dark_surfaceVariant = Color(0xFF3F4948)
val md_theme_dark_onSurfaceVariant = Color(0xFFBEC9C8)
val md_theme_dark_outline = Color(0xFF889392)
val md_theme_dark_outlineVariant = Color(0xFF3F4948)

val md_theme_dark_surfaceContainerLowest = Color(0xFF090F0F)
val md_theme_dark_surfaceContainerLow = Color(0xFF161D1D)
val md_theme_dark_surfaceContainer = Color(0xFF1A2121)
val md_theme_dark_surfaceContainerHigh = Color(0xFF252B2B)
val md_theme_dark_surfaceContainerHighest = Color(0xFF2F3636)

val MedExamLightColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
    surfaceContainerLowest = md_theme_light_surfaceContainerLowest,
    surfaceContainerLow = md_theme_light_surfaceContainerLow,
    surfaceContainer = md_theme_light_surfaceContainer,
    surfaceContainerHigh = md_theme_light_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_light_surfaceContainerHighest
)

val MedExamDarkColorScheme = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    onError = md_theme_dark_onError,
    errorContainer = md_theme_dark_errorContainer,
    onErrorContainer = md_theme_dark_onErrorContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    outline = md_theme_dark_outline,
    outlineVariant = md_theme_dark_outlineVariant,
    surfaceContainerLowest = md_theme_dark_surfaceContainerLowest,
    surfaceContainerLow = md_theme_dark_surfaceContainerLow,
    surfaceContainer = md_theme_dark_surfaceContainer,
    surfaceContainerHigh = md_theme_dark_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_dark_surfaceContainerHighest
)

// True AMOLED Black canvas (#000000) with elevated dark tonal containers
val MedExamAmoledColorScheme = MedExamDarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0D1313),
    surfaceContainer = Color(0xFF141B1B),
    surfaceContainerHigh = Color(0xFF1E2626),
    surfaceContainerHighest = Color(0xFF283131)
)

@Immutable
data class MedExamSemanticColors(
    val correct: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val guessed: Color,
    val guessedContainer: Color,
    val onGuessedContainer: Color,
    val marked: Color,
    val markedContainer: Color,
    val onMarkedContainer: Color,
    val highlightYellow: Color,
    val highlightGreen: Color,
    val highlightPink: Color,
    val heatmapLow: Color,
    val onHeatmapLow: Color,
    val heatmapMid: Color,
    val onHeatmapMid: Color,
    val heatmapHigh: Color,
    val onHeatmapHigh: Color,
    val streakFlame: Color,
    val syncGreen: Color
)

val LightMedExamSemanticColors = MedExamSemanticColors(
    correct = Color(0xFF0F7A4D),
    correctContainer = Color(0xFFCFF7E2),
    onCorrectContainer = Color(0xFF002112),
    guessed = Color(0xFF9A6100),
    guessedContainer = Color(0xFFFFE5B4),
    onGuessedContainer = Color(0xFF331C00),
    marked = Color(0xFF5D4B8A),
    markedContainer = Color(0xFFE6DEFF),
    onMarkedContainer = Color(0xFF1A0743),
    highlightYellow = Color(0x99FFE066),
    highlightGreen = Color(0x8869F0AE),
    highlightPink = Color(0x88FF80AB),
    heatmapLow = Color(0xFFFFDAD6),
    onHeatmapLow = Color(0xFF410002),
    heatmapMid = Color(0xFFFFE5B4),
    onHeatmapMid = Color(0xFF331C00),
    heatmapHigh = Color(0xFFCFF7E2),
    onHeatmapHigh = Color(0xFF002112),
    streakFlame = Color(0xFFE65100),
    syncGreen = Color(0xFF16A34A)
)

val DarkMedExamSemanticColors = MedExamSemanticColors(
    correct = Color(0xFF6EE7B7),
    correctContainer = Color(0xFF064E3B),
    onCorrectContainer = Color(0xFFD1FAE5),
    guessed = Color(0xFFFBBF24),
    guessedContainer = Color(0xFF5C3A00),
    onGuessedContainer = Color(0xFFFFE5B4),
    marked = Color(0xFFCBB6FF),
    markedContainer = Color(0xFF463471),
    onMarkedContainer = Color(0xFFE6DEFF),
    highlightYellow = Color(0x66FFD54F),
    highlightGreen = Color(0x5534D399),
    highlightPink = Color(0x55F472B6),
    heatmapLow = Color(0xFF691A1F),
    onHeatmapLow = Color(0xFFFFDAD6),
    heatmapMid = Color(0xFF5C3A00),
    onHeatmapMid = Color(0xFFFFE5B4),
    heatmapHigh = Color(0xFF064E3B),
    onHeatmapHigh = Color(0xFFD1FAE5),
    streakFlame = Color(0xFFFF8A50),
    syncGreen = Color(0xFF4ADE80)
)

val LocalMedExamColors = staticCompositionLocalOf { LightMedExamSemanticColors }
