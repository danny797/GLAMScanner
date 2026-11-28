package com.coafina.glamscanner.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = AzulPrusia,
    onPrimary = Color.White,
    primaryContainer = AzulPrusiaContainer,
    onPrimaryContainer = OnAzulPrusiaContainer,
    secondary = OcreTostado,
    onSecondary = Color.White,
    secondaryContainer = OcreTostadoContainer,
    onSecondaryContainer = OnOcreTostadoContainer,
    tertiary = VerdePatrimonial,
    onTertiary = Color.White,
    background = PiedraCaliza,
    onBackground = TintaFerrogalica,
    surface = LinoCrudo,
    onSurface = TintaFerrogalica,
    surfaceVariant = LinoCrudoVariante,
    onSurfaceVariant = GrafitoSuave,
    surfaceContainer = PiedraCaliza,
    surfaceContainerLow = PiedraCaliza,
    surfaceContainerHigh = LinoCrudo,
    surfaceContainerHighest = LinoCrudoVariante,
    outline = LinoCrudoBorde,
    outlineVariant = LinoCrudoBorde
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7CB6D8),
    onPrimary = CarbonDeGaleria,
    primaryContainer = AzulPrusia,
    onPrimaryContainer = Color(0xFFD6E4EE),
    secondary = OcreTostadoLight,
    onSecondary = CarbonDeGaleria,
    secondaryContainer = Color(0xFF5A360D),
    onSecondaryContainer = OcreTostadoContainer,
    tertiary = Color(0xFF81C784),
    onTertiary = CarbonDeGaleria,
    background = Color(0xFF111214),
    onBackground = Color(0xFFEDEAE4),
    surface = CarbonDeGaleria,
    onSurface = Color(0xFFEDEAE4),
    surfaceVariant = Color(0xFF232528),
    onSurfaceVariant = GrafitoAtenuado,
    outline = Color(0xFF383C42),
    outlineVariant = Color(0xFF2D3035)
)

@Composable
fun GLAMScannerTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
                val barColor = if (darkTheme) CarbonDeGaleria.toArgb() else PiedraCaliza.toArgb()
                window.statusBarColor = barColor
                window.navigationBarColor = barColor
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
