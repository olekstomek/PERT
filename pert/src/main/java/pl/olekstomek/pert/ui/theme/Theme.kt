package pl.olekstomek.pert.ui.theme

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

// Brand colour taken from the launcher icon background (#6B1FA6).
private val LightColors = lightColorScheme(
    primary = Color(0xFF6B1FA6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF2DAFF),
    onPrimaryContainer = Color(0xFF2E004E),
    secondary = Color(0xFF665A6F),
    secondaryContainer = Color(0xFFEDDDF6),
    onSecondaryContainer = Color(0xFF211829),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE0B6FF),
    onPrimary = Color(0xFF4A0077),
    primaryContainer = Color(0xFF5F1199),
    onPrimaryContainer = Color(0xFFF2DAFF),
    secondary = Color(0xFFD0C1DA),
    secondaryContainer = Color(0xFF4D4357),
    onSecondaryContainer = Color(0xFFEDDDF6),
)

@Composable
fun PertTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Material You colours from the wallpaper on Android 12+.
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
