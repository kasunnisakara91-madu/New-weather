package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppLanguage
import com.example.data.local.ThemeMode
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalizedStrings

private val DarkColorScheme = darkColorScheme(
    primary = SkyCyan,
    onPrimary = NavyDeep,
    primaryContainer = NavyElevated,
    onPrimaryContainer = IceWhite,
    secondary = SkyAzure,
    onSecondary = NavyDeep,
    secondaryContainer = Color(0xFF1A2F5C),
    onSecondaryContainer = IceWhite,
    tertiary = SolarGold,
    onTertiary = NavyDeep,
    background = NavyDeep,
    onBackground = IceWhite,
    surface = NavySurface,
    onSurface = IceWhite,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = SlateMuted,
    outline = NavyBorder,
    error = CoralAlert,
    onError = NavyDeep,
)

private val LightColorScheme = lightColorScheme(
    primary = OceanPrimary,
    onPrimary = Color.White,
    primaryContainer = SkyCardTint,
    onPrimaryContainer = InkNavy,
    secondary = CobaltSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0ECFF),
    onSecondaryContainer = InkNavy,
    tertiary = AmberDeep,
    onTertiary = Color.White,
    background = SkyMist,
    onBackground = InkNavy,
    surface = CloudWhite,
    onSurface = InkNavy,
    surfaceVariant = Color(0xFFE2EEFF),
    onSurfaceVariant = SlateDark,
    outline = Color(0xFFBFDBFE),
    error = RedError,
    onError = Color.White,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val LocalAppStrings = staticCompositionLocalOf { AppStrings.forLanguage(AppLanguage.ENGLISH) }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

@Composable
fun NewWeatherTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val strings = AppStrings.forLanguage(language)
    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalAppLanguage provides language,
        LocalIsDarkTheme provides isDark,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(language),
            shapes = AppShapes,
            content = content,
        )
    }
}
