package com.asmody.ordinarynotes.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightScheme = lightColorScheme(
    primary = Accent400,
    onPrimary = Neutral0,
    primaryContainer = Accent100,
    onPrimaryContainer = Accent500,
    secondary = Neutral700,
    onSecondary = Neutral0,
    background = Neutral0,
    onBackground = Neutral700,
    surface = Neutral0,
    onSurface = Neutral700,
    surfaceVariant = Neutral100,
    onSurfaceVariant = Neutral500,
    outline = Neutral300,
    outlineVariant = Neutral200,
    error = Color(0xFFDC2626),
    onError = Neutral0,
)

private val DarkScheme = darkColorScheme(
    primary = DAccent300,
    onPrimary = DNeutral900,
    primaryContainer = DAccent800,
    onPrimaryContainer = DAccent300,
    secondary = DNeutral300,
    onSecondary = DNeutral900,
    background = DNeutral850,
    onBackground = DNeutral300,
    surface = DNeutral850,
    onSurface = DNeutral300,
    surfaceVariant = DNeutral800,
    onSurfaceVariant = DNeutral500,
    outline = DNeutral700,
    outlineVariant = DNeutral700,
    error = Color(0xFFF87171),
    onError = DNeutral900,
)

@Composable
fun NotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // off by default to keep the warm-neutral Notion look stable
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = NotesTypography,
        shapes = NotesShapes,
        content = content,
    )
}
