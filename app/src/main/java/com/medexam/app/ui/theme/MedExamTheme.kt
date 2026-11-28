package com.medexam.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.medexam.app.domain.ThemeMode

@Composable
fun MedExamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val context = LocalContext.current
    val baseColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (useAmoled) {
                dynamic.copy(
                    background = Color(0xFF000000),
                    surface = Color(0xFF000000),
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF0D1111),
                    surfaceContainer = Color(0xFF141919),
                    surfaceContainerHigh = Color(0xFF1E2424),
                    surfaceContainerHighest = Color(0xFF282F2F)
                )
            } else dynamic
        }
        useAmoled -> MedExamAmoledColorScheme
        useDark -> MedExamDarkColorScheme
        else -> MedExamLightColorScheme
    }

    val semanticColors = if (useDark) DarkMedExamSemanticColors else LightMedExamSemanticColors

    CompositionLocalProvider(LocalMedExamColors provides semanticColors) {
        MaterialTheme(
            colorScheme = baseColorScheme,
            typography = MedExamTypography,
            shapes = MedExamShapes,
            content = content
        )
    }
}
