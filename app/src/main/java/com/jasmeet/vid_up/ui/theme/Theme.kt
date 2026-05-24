package com.jasmeet.vid_up.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = Rose600,
    onPrimary = Color.White,
    primaryContainer = Rose800,
    onPrimaryContainer = Rose200,
    secondary = Rose400,
    onSecondary = Rose950,
    secondaryContainer = Rose800,
    onSecondaryContainer = Rose200,
    tertiary = Blue500,
    onTertiary = Color.White,
    tertiaryContainer = Blue700,
    onTertiaryContainer = Blue200,
    background = DarkBg,
    onBackground = Slate50,
    surface = DarkSurface,
    onSurface = Slate100,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = Slate300,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = Color(0xFF3D3A6E),
    outline = Slate600,
    outlineVariant = Slate700,
)

private val LightColorScheme = lightColorScheme(
    primary = Rose600,
    onPrimary = Color.White,
    primaryContainer = Rose100,
    onPrimaryContainer = Rose900,
    secondary = Rose400,
    onSecondary = Color.White,
    secondaryContainer = Rose100,
    onSecondaryContainer = Rose800,
    tertiary = Blue600,
    onTertiary = Color.White,
    tertiaryContainer = Blue100,
    onTertiaryContainer = Blue700,
    background = LightBg,
    onBackground = Slate900,
    surface = LightSurface,
    onSurface = Slate900,
    surfaceVariant = Slate50,
    onSurfaceVariant = Slate600,
    surfaceContainerLow = Slate50,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    outline = Slate300,
    outlineVariant = Slate200,
)

@Composable
fun Vid_upTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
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
        content = content
    )
}
