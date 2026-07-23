package com.aj.campusalert.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
    darkColorScheme(
        primary = DarkPrimary,
        onPrimary = DarkOnPrimary,
        primaryContainer = DarkPrimaryContainer,
        background = DarkBackground,
        surface = DarkSurface,
        error = DarkError,
        onBackground = DarkOnBackground,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = LightPrimary,
        onPrimary = LightOnPrimary,
        primaryContainer = LightPrimaryContainer,
        background = LightBackground,
        surface = LightSurface,
        error = LightError,
        onBackground = LightOnBackground,
    )

private val StudentLightColorScheme =
    lightColorScheme(
        primary = LightStudentPrimary,
        onPrimary = LightStudentOnPrimary,
        primaryContainer = LightStudentPrimaryContainer,
        onPrimaryContainer = LightStudentOnPrimaryContainer,
        secondary = LightStudentSecondary,
        secondaryContainer = LightStudentSecondaryContainer,
        tertiary = LightStudentTertiary,
        tertiaryContainer = LightStudentTertiaryContainer,
        background = LightStudentBackground,
        surface = LightStudentSurface,
        onBackground = LightStudentOnBackground,
        onSurface = LightStudentOnSurface,
        error = LightStudentError,
        onError = LightStudentOnError,
    )

private val StudentDarkColorScheme =
    darkColorScheme(
        primary = DarkStudentPrimary,
        onPrimary = DarkStudentOnPrimary,
        primaryContainer = DarkStudentPrimaryContainer,
        onPrimaryContainer = DarkStudentOnPrimaryContainer,
        secondary = DarkStudentSecondary,
        secondaryContainer = DarkStudentSecondaryContainer,
        tertiary = DarkStudentTertiary,
        tertiaryContainer = DarkStudentTertiaryContainer,
        background = DarkStudentBackground,
        surface = DarkStudentSurface,
        onBackground = DarkStudentOnBackground,
        onSurface = DarkStudentOnSurface,
        error = DarkStudentError,
        onError = DarkStudentOnError,
    )

@Composable
fun CampusAlertTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}

/**
 * Secondary theme for the student UI.
 * Uses a calm teal/blue safety-oriented palette distinct from the teacher alert UI.
 * Per spec §5.2: "Students use a calmer, safety-oriented palette (e.g., blues, teals, greens)."
 */
@Composable
fun StudentTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StudentDarkColorScheme else StudentLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
