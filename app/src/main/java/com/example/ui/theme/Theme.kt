package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage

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
    content: @Composable () -> Unit
) {
    val typography = buildAppTypography(fontFamilyFor(language))
    MaterialTheme(
        colorScheme = KadaiLightColorScheme,
        typography = typography,
        shapes = KadaiShapes,
        content = content
    )
}
