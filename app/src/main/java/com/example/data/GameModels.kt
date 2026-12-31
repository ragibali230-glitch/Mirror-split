package com.example.data

import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class GameMode {
    LEVELS,
    ENDLESS
}

enum class ScreenState {
    HOME,
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER
}

enum class WorldTheme(
    val displayName: String,
    val leftBgTop: Color,
    val leftBgBottom: Color,
    val rightBgTop: Color,
    val rightBgBottom: Color,
    val dividerColor: Color,
    val leftOrbColor: Color,
    val leftOrbGlow: Color,
    val rightOrbColor: Color,
    val rightOrbGlow: Color,
    val leftHazardColor: Color,
    val leftHazardEdge: Color,
    val rightHazardColor: Color,
    val rightHazardEdge: Color,
    val gridLineLeft: Color,
    val gridLineRight: Color,
    val hudTint: Color
) {
    DAYLIGHT(
        displayName = "Daylight Minimal",
        leftBgTop = Color(0xFFF8FAFC),
        leftBgBottom = Color(0xFFE0F2FE),
        rightBgTop = Color(0xFF1E293B),
        rightBgBottom = Color(0xFF0F172A),
        dividerColor = Color(0xFF38BDF8),
        leftOrbColor = Color(0xFF0284C7),
        leftOrbGlow = Color(0xFF38BDF8),
        rightOrbColor = Color(0xFFF8FAFC),
        rightOrbGlow = Color(0xFF7DD3FC),
        leftHazardColor = Color(0xFF0F172A),
        leftHazardEdge = Color(0xFF334155),
        rightHazardColor = Color(0xFFE2E8F0),
        rightHazardEdge = Color(0xFF94A3B8),
        gridLineLeft = Color(0x140284C7),
        gridLineRight = Color(0x1438BDF8),
        hudTint = Color(0xFF38BDF8)
    ),
    SUNSET(
        displayName = "Golden Sunset",
        leftBgTop = Color(0xFFFFF7ED),
        leftBgBottom = Color(0xFFFED7AA),
        rightBgTop = Color(0xFF3B0764),
        rightBgBottom = Color(0xFF1E1B4B),
        dividerColor = Color(0xFFF97316),
        leftOrbColor = Color(0xFFEA580C),
        leftOrbGlow = Color(0xFFFBBF24),
        rightOrbColor = Color(0xFFFB7185),
        rightOrbGlow = Color(0xFFFDA4AF),
        leftHazardColor = Color(0xFF4C1D95),
        leftHazardEdge = Color(0xFF7C3AED),
        rightHazardColor = Color(0xFFFDE68A),
        rightHazardEdge = Color(0xFFF59E0B),
        gridLineLeft = Color(0x1AEA580C),
        gridLineRight = Color(0x1AFBBF24),
        hudTint = Color(0xFFFB923C)
    ),
    CYBER_GLASS(
        displayName = "Cyber Glass",
        leftBgTop = Color(0xFF111827),
        leftBgBottom = Color(0xFF082F49),
        rightBgTop = Color(0xFF1E1B4B),
        rightBgBottom = Color(0xFF4A044E),
        dividerColor = Color(0xFF22D3EE),
        leftOrbColor = Color(0xFF22D3EE),
        leftOrbGlow = Color(0xFF67E8F9),
        rightOrbColor = Color(0xFFF472B6),
        rightOrbGlow = Color(0xFFEC4899),
        leftHazardColor = Color(0xFFEC4899),
        leftHazardEdge = Color(0xFFF9A8D4),
        rightHazardColor = Color(0xFF06B6D4),
        rightHazardEdge = Color(0xFFA5F3FC),
        gridLineLeft = Color(0x1822D3EE),
        gridLineRight = Color(0x18EC4899),
        hudTint = Color(0xFF22D3EE)
    );

    fun next(): WorldTheme {
        val vals = entries
        return vals[(ordinal + 1) % vals.size]
    }
}

enum class OrbShape(val id: String, val displayName: String, val cost: Int) {
    CIRCLE("circle", "Nova Orb", 0),
    DIAMOND("diamond", "Prism Cut", 120),
    STAR("star", "Starburst", 260),
    HEX("hex", "Hex Core", 420)
}

enum class TrailStyle(val id: String, val displayName: String, val cost: Int) {
    SOFT_GLOW("glow", "Mist Trail", 0),
    SPARKS("sparks", "Ember Sparks", 150),
    PRISM("prism", "Neon Prism", 300),
    RIBBON("ribbon", "Twin Ribbon", 480)
}

enum class PowerUpType(val displayName: String, val durationSec: Float, val color: Color) {
    SHIELD("SHIELD", 0f, Color(0xFF3B82F6)),
    SLOW_MO("SLOW-MO", 4.0f, Color(0xFF06B6D4)),
    MAGNET("MAGNET", 5.0f, Color(0xFFFBBF24))
}

enum class DailyGoalType {
    REACH_LEVEL,
    NEAR_MISSES,
    COINS_IN_RUN
}

data class DailyChallenge(
    val id: String,
    val title: String,
    val description: String,
    val type: DailyGoalType,
    val target: Int,
    val rewardCoins: Int
) {
    companion object {
        fun forToday(): DailyChallenge {
            val cal = Calendar.getInstance()
            val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
            val index = cal.get(Calendar.DAY_OF_YEAR) % 4
            return when (index) {
                0 -> DailyChallenge(
                    id = dayKey,
                    title = "Level Climber",
                    description = "Reach Level 5 today",
                    type = DailyGoalType.REACH_LEVEL,
                    target = 5,
                    rewardCoins = 90
                )
                1 -> DailyChallenge(
                    id = dayKey,
                    title = "Edge Dancer",
                    description = "Trigger 5 Near-Misses",
                    type = DailyGoalType.NEAR_MISSES,
                    target = 5,
                    rewardCoins = 100
                )
                2 -> DailyChallenge(
                    id = dayKey,
                    title = "Gold Rush",
                    description = "Collect 40 coins in one run",
                    type = DailyGoalType.COINS_IN_RUN,
                    target = 40,
                    rewardCoins = 120
                )
                else -> DailyChallenge(
                    id = dayKey,
                    title = "Close Calls",
                    description = "Trigger 8 Near-Misses",
                    type = DailyGoalType.NEAR_MISSES,
                    target = 8,
                    rewardCoins = 140
                )
            }
        }
    }
}

data class PlayerProgress(
    val unlockedLevel: Int = 1,
    val highScore: Int = 0,
    val coins: Int = 0,
    val ownedShapes: Set<String> = setOf(OrbShape.CIRCLE.id),
    val equippedShape: OrbShape = OrbShape.CIRCLE,
    val ownedTrails: Set<String> = setOf(TrailStyle.SOFT_GLOW.id),
    val equippedTrail: TrailStyle = TrailStyle.SOFT_GLOW,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val completedRuns: Int = 0,
    val dailyId: String = "",
    val dailyProgress: Int = 0,
    val dailyClaimed: Boolean = false,
    val totalNearMisses: Int = 0
)
