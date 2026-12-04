package ir.pestoo.vault.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6C8CFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF243052),
    onPrimaryContainer = Color(0xFFD9E1FF),
    secondary = Color(0xFF8FA6FF),
    background = Color(0xFF0D0F13),
    onBackground = Color(0xFFEEF1F6),
    surface = Color(0xFF151922),
    onSurface = Color(0xFFEEF1F6),
    surfaceVariant = Color(0xFF1A1F2B),
    onSurfaceVariant = Color(0xFF97A1B3),
    outline = Color(0xFF354052),
    outlineVariant = Color(0xFF262D3B),
    error = Color(0xFFEF5F6B),
    onError = Color.White,
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4F6EF2),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E6FF),
    onPrimaryContainer = Color(0xFF0F1B4D),
    secondary = Color(0xFF5A6B9E),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF141A24),
    surface = Color.White,
    onSurface = Color(0xFF141A24),
    surfaceVariant = Color(0xFFEFF1F7),
    onSurfaceVariant = Color(0xFF5B6577),
    outline = Color(0xFFCFD6E4),
    outlineVariant = Color(0xFFE2E6EE),
    error = Color(0xFFD1434F),
    onError = Color.White,
)

/**
 * System font is used deliberately: Android's default font renders Persian
 * well, and bundling a Persian typeface would add megabytes to the APK.
 */
private val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 38.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 30.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 24.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun PestooTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkScheme else LightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
}
