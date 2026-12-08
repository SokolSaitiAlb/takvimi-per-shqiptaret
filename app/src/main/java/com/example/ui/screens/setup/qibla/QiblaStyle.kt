package com.example.ui.screens.setup.qibla

import androidx.compose.ui.graphics.Color

enum class CompassNeedleType {
    STAR_POINTER,     // Dual-tone compass rose star needle (Screenshot default)
    SLIM_MINIMAL,     // Thin elegant line needle
    NAUTICAL_ARROW,   // Classic ornate nautical arrow
    KAABA_POINTER,    // Pointer with mini Kaaba emblem on top
    VINTAGE_SPEAR,    // Copper vintage spear needle
    GEOMETRIC_STAR,   // Islamic star shaped tip
    FUTURISTIC_LASER, // Cyber neon line & crosshair pointer
    LUXURY_CHRONO,    // Gold watch hand with counterweight
    MATERIAL_PILL,    // Modern pill-shaped dual tone needle
    HIGH_CONTRAST,    // Thick bold contrast arrow
    TACTICAL_CROSS    // Military stencil needle with glow tip
}

enum class CompassDialType {
    MODERN_TEAL,        // Dark teal dial with subtle degree numbers (Screenshot #1)
    MINIMAL_WHITE,      // Crisp white clean dial face with dark ticks (Screenshot #4)
    CLASSIC_NAUTICAL,   // Brass & parchment nautical map texture with compass rose
    KAABA_FOCUS,        // Large central Kaaba motif background (Screenshot #2)
    VINTAGE_COPPER,     // Weathered copper metal ring with bronze ticks
    ISLAMIC_GEOMETRIC,  // Intricate 12-point Islamic geometry pattern (Screenshot #3)
    FUTURISTIC_HUD,     // Neon cyan grid radar lines and digital ticks
    LUXURY_GULLOCHE,    // Dark radial Guilloché texture watch face
    MATERIAL_THREE,     // Soft rounded modern M3 pastel container
    HIGH_CONTRAST,      // Deep black backdrop with intense gold ticks
    TACTICAL_MILITARY   // Matte military olive/black grid with compass bearing ticks
}

sealed class QiblaStyle(
    val id: String,
    val index: Int,
    val name: String,
    val description: String,
    val dialType: CompassDialType,
    val needleType: CompassNeedleType,
    val backgroundColor: Color,
    val outerRingColor: Color,
    val innerDialColor: Color,
    val tickColor: Color,
    val cardinalTextColor: Color,
    val needlePrimaryColor: Color,
    val needleSecondaryColor: Color,
    val centerHubColor: Color,
    val kaabaIconColor: Color
) {
    object ModernMinimalist : QiblaStyle(
        id = "modern_minimalist",
        index = 0,
        name = "Modern Minimalist",
        description = "Clean dark teal dial with gold cardinal accents and compass rose star",
        dialType = CompassDialType.MODERN_TEAL,
        needleType = CompassNeedleType.STAR_POINTER,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFE2C068),
        innerDialColor = Color(0xFF072E34),
        tickColor = Color(0x66E2C068),
        cardinalTextColor = Color(0xFF00E5FF),
        needlePrimaryColor = Color(0xFFFFFFFF),
        needleSecondaryColor = Color(0xFFE2C068),
        centerHubColor = Color(0xFFFFA726),
        kaabaIconColor = Color(0xFFE2C068)
    )

    object MinimalWhite : QiblaStyle(
        id = "minimal_white",
        index = 1,
        name = "Minimal White",
        description = "Crisp white dial face with refined dark indicators and gold rim",
        dialType = CompassDialType.MINIMAL_WHITE,
        needleType = CompassNeedleType.SLIM_MINIMAL,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFE2C068),
        innerDialColor = Color(0xFFF5F7FA),
        tickColor = Color(0xFF2C3E50),
        cardinalTextColor = Color(0xFF8E6D26),
        needlePrimaryColor = Color(0xFF1E293B),
        needleSecondaryColor = Color(0xFFE2C068),
        centerHubColor = Color(0xFFE2C068),
        kaabaIconColor = Color(0xFF1E293B)
    )

    object ClassicNautical : QiblaStyle(
        id = "classic_nautical",
        index = 2,
        name = "Classic Nautical",
        description = "Antique brass nautical rose dial inspired by classic seafaring compasses",
        dialType = CompassDialType.CLASSIC_NAUTICAL,
        needleType = CompassNeedleType.NAUTICAL_ARROW,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFD4AF37),
        innerDialColor = Color(0xFF1C2826),
        tickColor = Color(0xFFD4AF37),
        cardinalTextColor = Color(0xFFF3E5AB),
        needlePrimaryColor = Color(0xFFE6C280),
        needleSecondaryColor = Color(0xFF8B5A2B),
        centerHubColor = Color(0xFFD4AF37),
        kaabaIconColor = Color(0xFFD4AF37)
    )

    object KaabaIconFocus : QiblaStyle(
        id = "kaaba_focus",
        index = 3,
        name = "Kaaba Icon Focus",
        description = "Prominent central Kaaba emblem with gold cardinal ring",
        dialType = CompassDialType.KAABA_FOCUS,
        needleType = CompassNeedleType.KAABA_POINTER,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFE2C068),
        innerDialColor = Color(0xFF09252A),
        tickColor = Color(0xFFA0B2B6),
        cardinalTextColor = Color(0xFFE2C068),
        needlePrimaryColor = Color(0xFFE2C068),
        needleSecondaryColor = Color(0xFF021B20),
        centerHubColor = Color(0xFFE2C068),
        kaabaIconColor = Color(0xFFE2C068)
    )

    object VintageCopper : QiblaStyle(
        id = "vintage_copper",
        index = 4,
        name = "Vintage Copper/Brass",
        description = "Warm metallic copper tones with weathered brass markers",
        dialType = CompassDialType.VINTAGE_COPPER,
        needleType = CompassNeedleType.VINTAGE_SPEAR,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFB87333),
        innerDialColor = Color(0xFF1F1412),
        tickColor = Color(0xFFCD7F32),
        cardinalTextColor = Color(0xFFE6C280),
        needlePrimaryColor = Color(0xFFE5AA70),
        needleSecondaryColor = Color(0xFF8B4513),
        centerHubColor = Color(0xFFB87333),
        kaabaIconColor = Color(0xFFE5AA70)
    )

    object GeometricIslamic : QiblaStyle(
        id = "geometric_islamic",
        index = 5,
        name = "Geometric Islamic Pattern",
        description = "Intricate Islamic arabesque star pattern with high-precision dial",
        dialType = CompassDialType.ISLAMIC_GEOMETRIC,
        needleType = CompassNeedleType.GEOMETRIC_STAR,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFE2C068),
        innerDialColor = Color(0xFF0E2F35),
        tickColor = Color(0xFFE2C068),
        cardinalTextColor = Color(0xFFFFFFFF),
        needlePrimaryColor = Color(0xFFFFFFFF),
        needleSecondaryColor = Color(0xFFE2C068),
        centerHubColor = Color(0xFFE2C068),
        kaabaIconColor = Color(0xFFE2C068)
    )

    object FuturisticHud : QiblaStyle(
        id = "futuristic_hud",
        index = 6,
        name = "Futuristic HUD",
        description = "Cyber neon grid with glowing telemetry and digital degree indicators",
        dialType = CompassDialType.FUTURISTIC_HUD,
        needleType = CompassNeedleType.FUTURISTIC_LASER,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFF00E5FF),
        innerDialColor = Color(0xFF02161A),
        tickColor = Color(0xFF00E5FF),
        cardinalTextColor = Color(0xFF00F5D4),
        needlePrimaryColor = Color(0xFF00E5FF),
        needleSecondaryColor = Color(0xFF7B2CBF),
        centerHubColor = Color(0xFF00E5FF),
        kaabaIconColor = Color(0xFF00E5FF)
    )

    object LuxuryWatchDial : QiblaStyle(
        id = "luxury_watch",
        index = 7,
        name = "Luxury Watch Dial",
        description = "Sunburst guilloché dial texture with applied gold hour indexes",
        dialType = CompassDialType.LUXURY_GULLOCHE,
        needleType = CompassNeedleType.LUXURY_CHRONO,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFD4AF37),
        innerDialColor = Color(0xFF0F172A),
        tickColor = Color(0xFFF1F5F9),
        cardinalTextColor = Color(0xFFE2C068),
        needlePrimaryColor = Color(0xFFF1F5F9),
        needleSecondaryColor = Color(0xFFD4AF37),
        centerHubColor = Color(0xFFD4AF37),
        kaabaIconColor = Color(0xFFD4AF37)
    )

    object MaterialThree : QiblaStyle(
        id = "material_three",
        index = 8,
        name = "Flat Design Material 3",
        description = "Modern Material You geometry with soft contrast pastel accents",
        dialType = CompassDialType.MATERIAL_THREE,
        needleType = CompassNeedleType.MATERIAL_PILL,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFF80D8FF),
        innerDialColor = Color(0xFF1E2A38),
        tickColor = Color(0xFF80D8FF),
        cardinalTextColor = Color(0xFFB388FF),
        needlePrimaryColor = Color(0xFF80D8FF),
        needleSecondaryColor = Color(0xFFFF80AB),
        centerHubColor = Color(0xFFFFD740),
        kaabaIconColor = Color(0xFFFFD740)
    )

    object HighContrast : QiblaStyle(
        id = "high_contrast",
        index = 9,
        name = "High Contrast",
        description = "Bold pitch-black backdrop with bright gold numerals and high clarity",
        dialType = CompassDialType.HIGH_CONTRAST,
        needleType = CompassNeedleType.HIGH_CONTRAST,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFFFFD700),
        innerDialColor = Color(0xFF000000),
        tickColor = Color(0xFFFFD700),
        cardinalTextColor = Color(0xFFFFFFFF),
        needlePrimaryColor = Color(0xFFFFFFFF),
        needleSecondaryColor = Color(0xFFFFD700),
        centerHubColor = Color(0xFFFFD700),
        kaabaIconColor = Color(0xFFFFD700)
    )

    object AnalogMilitary : QiblaStyle(
        id = "analog_military",
        index = 10,
        name = "Analog Military",
        description = "Tactical matte olive dial with crosshair reticle and lume indicators",
        dialType = CompassDialType.TACTICAL_MILITARY,
        needleType = CompassNeedleType.TACTICAL_CROSS,
        backgroundColor = Color(0xFF03191D),
        outerRingColor = Color(0xFF4D6A44),
        innerDialColor = Color(0xFF1B2418),
        tickColor = Color(0xFF76A066),
        cardinalTextColor = Color(0xFFA5D6A7),
        needlePrimaryColor = Color(0xFFA5D6A7),
        needleSecondaryColor = Color(0xFF2E3D29),
        centerHubColor = Color(0xFF76A066),
        kaabaIconColor = Color(0xFFA5D6A7)
    )

    companion object {
        val allStyles: List<QiblaStyle>
            get() = listOf(
                ModernMinimalist,
                MinimalWhite,
                ClassicNautical,
                KaabaIconFocus,
                VintageCopper,
                GeometricIslamic,
                FuturisticHud,
                LuxuryWatchDial,
                MaterialThree,
                HighContrast,
                AnalogMilitary
            )

        fun fromIndex(index: Int): QiblaStyle {
            return allStyles.getOrElse(index.coerceIn(0, allStyles.lastIndex)) { ModernMinimalist }
        }

        fun fromId(id: String): QiblaStyle {
            return allStyles.find { it.id == id } ?: ModernMinimalist
        }
    }
}
