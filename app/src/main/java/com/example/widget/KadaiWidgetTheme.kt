package com.example.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider

object KadaiWidgetPalette {
    val KolamWhiteDay = Color(0xFFF8FAF7)
    val KolamWhiteNight = Color(0xFF0E0F11)

    val SurfaceWhiteDay = Color(0xFFFFFFFF)
    val SurfaceWhiteNight = Color(0xFF17191C)

    val SurfaceMutedDay = Color(0xFFEEF2EF)
    val SurfaceMutedNight = Color(0xFF202327)

    val SteelDay = Color(0xFFDDE3E1)
    val SteelNight = Color(0xFF2C3036)

    val BananaLeafDay = Color(0xFF1E6B45)
    val BananaLeafNight = Color(0xFF47B07B)

    val BananaLeafSoftDay = Color(0xFFE6F2EC)
    val BananaLeafSoftNight = Color(0xFF153325)

    val TurmericDay = Color(0xFFD99A10)
    val TurmericNight = Color(0xFFF4BD3E)

    val TurmericSoftDay = Color(0xFFFFF5DB)
    val TurmericSoftNight = Color(0xFF332910)

    val FilterCoffeeDay = Color(0xFF3B2A20)
    val FilterCoffeeNight = Color(0xFFF4F5F7)

    val FilterCoffeeMutedDay = Color(0xFF6B584C)
    val FilterCoffeeMutedNight = Color(0xFF9CA3AF)

    val cardCanvas: ColorProvider = ColorProvider(day = KolamWhiteDay, night = KolamWhiteNight)
    val cardSurface: ColorProvider = ColorProvider(day = SurfaceWhiteDay, night = SurfaceWhiteNight)
    val cardMuted: ColorProvider = ColorProvider(day = SurfaceMutedDay, night = SurfaceMutedNight)
    val borderSubtle: ColorProvider = ColorProvider(day = SteelDay, night = SteelNight)
    val primaryGreen: ColorProvider = ColorProvider(day = BananaLeafDay, night = BananaLeafNight)
    val primaryGreenSoft: ColorProvider = ColorProvider(day = BananaLeafSoftDay, night = BananaLeafSoftNight)
    val onPrimary: ColorProvider = ColorProvider(day = Color.White, night = Color.White)
    val turmericAccent: ColorProvider = ColorProvider(day = TurmericDay, night = TurmericNight)
    val turmericSoft: ColorProvider = ColorProvider(day = TurmericSoftDay, night = TurmericSoftNight)
    val textPrimary: ColorProvider = ColorProvider(day = FilterCoffeeDay, night = FilterCoffeeNight)
    val textMuted: ColorProvider = ColorProvider(day = FilterCoffeeMutedDay, night = FilterCoffeeMutedNight)
}
