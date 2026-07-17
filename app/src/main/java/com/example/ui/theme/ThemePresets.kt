package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class ThemeStyle(
    val id: String,
    val name: String,
    val primary: Color,
    val background: Color,
    val cardBg: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val batteryOk: Color,
    val batteryWarn: Color,
    val accentGlow: Color,
    val title: String,
    val description: String,
    val batteryEmoji: String,
    val friendlyGreeting: String
)

fun getThemeStyle(preset: String): ThemeStyle {
    return when (preset) {
        "forest_mint" -> ThemeStyle(
            id = "forest_mint",
            name = "Forest Mint (Calm Green)",
            primary = Color(0xFF81C784),
            background = Color(0xFF111411),
            cardBg = Color(0xFF1E231E),
            border = Color(0xFF3B443B),
            textPrimary = Color(0xFFE1E5E1),
            textSecondary = Color(0xFF8FA38F),
            batteryOk = Color(0xFFA5D6A7),
            batteryWarn = Color(0xFFEF9A9A),
            accentGlow = Color(0xFF1B5E20),
            title = "Green Spark",
            description = "Eco-Friendly Power Care",
            batteryEmoji = "💚",
            friendlyGreeting = "Hello! Your battery is safe and peaceful in Forest Mint."
        )
        "sunset_peach" -> ThemeStyle(
            id = "sunset_peach",
            name = "Sunset Peach (Cozy Coral)",
            primary = Color(0xFFFFAB91),
            background = Color(0xFF1A1311),
            cardBg = Color(0xFF2C201D),
            border = Color(0xFF4D3B37),
            textPrimary = Color(0xFFEBE1DF),
            textSecondary = Color(0xFFA69390),
            batteryOk = Color(0xFFFFCC80),
            batteryWarn = Color(0xFFEF9A9A),
            accentGlow = Color(0xFFBF360C),
            title = "Warm Sunset",
            description = "Gentle Peach Charger Companion",
            batteryEmoji = "🧡",
            friendlyGreeting = "Good day! Warm vibes and cozy charging for you."
        )
        "sky_ocean" -> ThemeStyle(
            id = "sky_ocean",
            name = "Sky Ocean (Fresh Blue)",
            primary = Color(0xFF90CAF9),
            background = Color(0xFF0F141C),
            cardBg = Color(0xFF1B2330),
            border = Color(0xFF35445A),
            textPrimary = Color(0xFFE1E8F5),
            textSecondary = Color(0xFF8FA3C2),
            batteryOk = Color(0xFF80DEEA),
            batteryWarn = Color(0xFFFFCDD2),
            accentGlow = Color(0xFF0D47A1),
            title = "Sky Ocean",
            description = "Fresh & Simple Power Flow",
            batteryEmoji = "💙",
            friendlyGreeting = "Welcome back! Clean skies, fresh battery today."
        )
        "kids_canary" -> ThemeStyle(
            id = "kids_canary",
            name = "Toy Sparky (Bright Yellow - Kids & Elders)",
            primary = Color(0xFFFFF176),
            background = Color(0xFF1E1C12),
            cardBg = Color(0xFF322E1D),
            border = Color(0xFF5C5435),
            textPrimary = Color(0xFFFFFDE7),
            textSecondary = Color(0xFFC5BFA3),
            batteryOk = Color(0xFF81C784),
            batteryWarn = Color(0xFFFF8A80),
            accentGlow = Color(0xFFFBC02D),
            title = "Toy Sparky",
            description = "Super Simple Battery Buddy!",
            batteryEmoji = "💛",
            friendlyGreeting = "Yay! Welcome back, let's play with Sparky the battery!"
        )
        else -> ThemeStyle(
            id = "pastel_lavender",
            name = "Pastel Lavender (Soft Purple)",
            primary = Color(0xFFD0BCFF),
            background = Color(0xFF131118),
            cardBg = Color(0xFF211F26),
            border = Color(0xFF49454F),
            textPrimary = Color(0xFFE6E1E5),
            textSecondary = Color(0xFF938F99),
            batteryOk = Color(0xFFB3FFB3),
            batteryWarn = Color(0xFFF2B8B5),
            accentGlow = Color(0xFF381E72),
            title = "Plug Point",
            description = "Cozy Lavender Assistant",
            batteryEmoji = "💜",
            friendlyGreeting = "Welcome back! Your battery is doing great."
        )
    }
}
