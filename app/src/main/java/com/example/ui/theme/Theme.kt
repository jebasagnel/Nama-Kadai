package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppLanguage

@Immutable
data class KadaiColors(
    val bananaLeaf: Color,
    val onBananaLeaf: Color,
    val bananaLeafDark: Color,
    val bananaLeafHeader: Color,
    val bananaLeafSoft: Color,
    val turmeric: Color,
    val onTurmeric: Color,
    val turmericDark: Color,
    val turmericSoft: Color,
    val kolamWhite: Color,
    val surfaceWhite: Color,
    val surfaceMuted: Color,
    val steel: Color,
    val filterCoffee: Color,
    val filterCoffeeMuted: Color,
    val chilli: Color,
    val chilliSoft: Color,
    val isDark: Boolean
)

val LightKadaiColors = KadaiColors(
    bananaLeaf = BananaLeaf,
    onBananaLeaf = Color.White,
    bananaLeafDark = BananaLeafDark,
    bananaLeafHeader = BananaLeaf,
    bananaLeafSoft = BananaLeafSoft,
    turmeric = Turmeric,
    onTurmeric = FilterCoffee,
    turmericDark = TurmericDark,
    turmericSoft = TurmericSoft,
    kolamWhite = KolamWhite,
    surfaceWhite = SurfaceWhite,
    surfaceMuted = SurfaceMuted,
    steel = Steel,
    filterCoffee = FilterCoffee,
    filterCoffeeMuted = FilterCoffeeMuted,
    chilli = Chilli,
    chilliSoft = ChilliSoft,
    isDark = false
)

val DarkKadaiColors = KadaiColors(
    bananaLeaf = BananaLeafNight,
    onBananaLeaf = OnBananaLeafNight,
    bananaLeafDark = BananaLeafHeaderNight,
    bananaLeafHeader = BananaLeafHeaderNight,
    bananaLeafSoft = BananaLeafSoftNight,
    turmeric = TurmericNight,
    onTurmeric = OnTurmericNight,
    turmericDark = TurmericDarkNight,
    turmericSoft = TurmericSoftNight,
    kolamWhite = KolamDark,
    surfaceWhite = SurfaceDark,
    surfaceMuted = SurfaceMutedDark,
    steel = SteelDark,
    filterCoffee = FilterCoffeeLightInk,
    filterCoffeeMuted = FilterCoffeeMutedLightInk,
    chilli = ChilliNight,
    chilliSoft = ChilliSoftNight,
    isDark = true
)

val LocalKadaiColors = staticCompositionLocalOf { LightKadaiColors }

object KadaiTheme {
    val colors: KadaiColors
        @Composable
        get() = LocalKadaiColors.current
}

private val KadaiLightColorScheme = lightColorScheme(
    primary = BananaLeaf,
    onPrimary = Color.White,
    primaryContainer = BananaLeafSoft,
    onPrimaryContainer = BananaLeafDark,
    secondary = Turmeric,
    onSecondary = FilterCoffee,
    secondaryContainer = TurmericSoft,
    onSecondaryContainer = FilterCoffee,
    tertiary = BananaLeafDark,
    onTertiary = Color.White,
    background = KolamWhite,
    onBackground = FilterCoffee,
    surface = SurfaceWhite,
    onSurface = FilterCoffee,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = FilterCoffeeMuted,
    outline = Steel,
    outlineVariant = Steel,
    error = Chilli,
    onError = Color.White,
    errorContainer = ChilliSoft,
    onErrorContainer = Chilli
)

private val KadaiDarkColorScheme = darkColorScheme(
    primary = BananaLeafNight,
    onPrimary = OnBananaLeafNight,
    primaryContainer = BananaLeafSoftNight,
    onPrimaryContainer = Color(0xFFB8EBD0),
    secondary = TurmericNight,
    onSecondary = OnTurmericNight,
    secondaryContainer = TurmericSoftNight,
    onSecondaryContainer = FilterCoffeeLightInk,
    tertiary = BananaLeafHeaderNight,
    onTertiary = Color.White,
    background = KolamDark,
    onBackground = FilterCoffeeLightInk,
    surface = SurfaceDark,
    onSurface = FilterCoffeeLightInk,
    surfaceVariant = SurfaceMutedDark,
    onSurfaceVariant = FilterCoffeeMutedLightInk,
    outline = SteelDark,
    outlineVariant = SteelDark,
    error = ChilliNight,
    onError = OnChilliNight,
    errorContainer = ChilliSoftNight,
    onErrorContainer = Color(0xFFFFB4AB)
)

// Different corner roundness by importance (Section 3.4)
val KadaiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KadaiOrderTheme(
    language: AppLanguage = AppLanguage.ENGLISH,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val typography = buildAppTypography(fontFamilyFor(language))
    val colorScheme = if (darkTheme) KadaiDarkColorScheme else KadaiLightColorScheme
    val kadaiColors = if (darkTheme) DarkKadaiColors else LightKadaiColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalKadaiColors provides kadaiColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = KadaiShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
