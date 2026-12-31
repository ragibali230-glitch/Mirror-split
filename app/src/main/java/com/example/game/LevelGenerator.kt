package com.example.game

import com.example.data.GameMode
import com.example.data.PowerUpType
import com.example.data.WorldTheme
import kotlin.math.PI
import kotlin.math.min
import kotlin.random.Random

enum class ObstacleType {
    STATIC_BLOCK,
    MOVING_WALL,
    COLOR_GATE,
    SPINNER,
    LASER_GATE
}

data class Obstacle(
    val id: Int,
    val side: Int, // 0 = left, 1 = right
    val type: ObstacleType,
    var x: Float, // center x normalized [0..1] within its half
    var y: Float, // center y normalized [0..1] on screen
    val width: Float, // normalized within half
    val height: Float, // normalized relative to screen height
    val requiredPolarity: Int = 0, // 0 = left/light color, 1 = right/shadow color
    val moveAmp: Float = 0f,
    val moveSpeed: Float = 0f,
    val movePhase: Float = 0f,
    val baseX: Float = x,
    var angleRad: Float = 0f,
    val spinSpeed: Float = 0f,
    val laserPeriod: Float = 2.4f,
    val laserPhase: Float = 0f,
    var nearMissed: Boolean = false,
    var passed: Boolean = false,
    var gateCleared: Boolean = false
) {
    fun isLaserActive(timeSec: Float): Boolean {
        if (type != ObstacleType.LASER_GATE) return true
        val cycle = ((timeSec + laserPhase) % laserPeriod) / laserPeriod
        return cycle < 0.56f
    }

    fun isLaserWarning(timeSec: Float): Boolean {
        if (type != ObstacleType.LASER_GATE) return false
        val cycle = ((timeSec + laserPhase) % laserPeriod) / laserPeriod
        return cycle >= 0.80f
    }
}

data class Coin(
    val id: Int,
    val side: Int,
    var x: Float,
    var y: Float,
    var collected: Boolean = false,
    var magnetized: Boolean = false
)

data class PowerUpItem(
    val id: Int,
    val side: Int,
    val type: PowerUpType,
    var x: Float,
    var y: Float,
    var collected: Boolean = false
)

data class LevelSpec(
    val level: Int,
    val targetDistance: Float,
    val baseSpeed: Float,
    val theme: WorldTheme,
    val label: String,
    val hasMovingWalls: Boolean,
    val hasColorGates: Boolean,
    val hasSpinners: Boolean,
    val hasLasers: Boolean,
    val hasAsymmetry: Boolean,
    val hasSpeedSurges: Boolean,
    val rowSpacing: Float,
    val gapWidth: Float
)

object LevelGenerator {
    const val PRESET_LEVEL_COUNT = 50

    fun specForLevel(level: Int): LevelSpec {
        val lvl = level.coerceAtLeast(1)
        val theme = when {
            lvl <= 5 -> WorldTheme.DAYLIGHT
            lvl <= 10 -> WorldTheme.SUNSET
            lvl <= 15 -> WorldTheme.CYBER_GLASS
            lvl <= 22 -> WorldTheme.DAYLIGHT
            lvl <= 30 -> WorldTheme.SUNSET
            lvl <= 40 -> WorldTheme.CYBER_GLASS
            else -> WorldTheme.entries[(lvl / 4) % WorldTheme.entries.size]
        }

        val label = when {
            lvl <= 5 -> "Warm-Up"
            lvl <= 15 -> "Rising Pace"
            lvl <= 30 -> "Action Twist"
            else -> "Master Rush"
        }

        val baseSpeed = when {
            lvl <= 5 -> 0.27f + (lvl - 1) * 0.014f
            lvl <= 15 -> 0.33f + (lvl - 5) * 0.011f
            lvl <= 30 -> 0.44f + (lvl - 15) * 0.008f
            else -> (0.56f + (lvl - 30) * 0.0045f).coerceAtMost(0.72f)
        }

        val gapWidth = when {
            lvl <= 5 -> 0.34f - (lvl - 1) * 0.008f
            lvl <= 15 -> 0.30f - (lvl - 5) * 0.004f
            lvl <= 30 -> 0.26f - (lvl - 15) * 0.002f
            else -> (0.23f - (lvl - 30) * 0.0007f).coerceAtLeast(0.20f)
        }

        val rowSpacing = when {
            lvl <= 5 -> 0.36f
            lvl <= 15 -> 0.32f
            lvl <= 30 -> 0.29f
            else -> 0.26f
        }

        val targetDistance = when {
            lvl <= 5 -> 3.6f + (lvl - 1) * 0.45f
            lvl <= 15 -> 5.6f + (lvl - 5) * 0.35f
            lvl <= 30 -> 9.0f + (lvl - 15) * 0.32f
            else -> (13.8f + (lvl - 30) * 0.25f).coerceAtMost(21f)
        }

        return LevelSpec(
            level = lvl,
            targetDistance = targetDistance,
            baseSpeed = baseSpeed,
            theme = theme,
            label = label,
            hasMovingWalls = lvl >= 6,
            hasColorGates = lvl >= 7,
            hasSpinners = lvl >= 16,
            hasLasers = lvl >= 18,
            hasAsymmetry = lvl >= 19,
            hasSpeedSurges = lvl >= 31,
            rowSpacing = rowSpacing,
            gapWidth = gapWidth
        )
    }

    fun specForEndless(distanceMeters: Int): LevelSpec {
        val tier = (distanceMeters / 250).coerceAtLeast(0)
        val theme = WorldTheme.entries[tier % WorldTheme.entries.size]
        val speed = (0.31f + tier * 0.045f).coerceAtMost(0.74f)
        val gap = (0.32f - tier * 0.015f).coerceAtLeast(0.20f)
        val spacing = (0.34f - tier * 0.012f).coerceAtLeast(0.25f)
        return LevelSpec(
            level = tier + 1,
            targetDistance = Float.MAX_VALUE,
            baseSpeed = speed,
            theme = theme,
            label = "Tier ${tier + 1}",
            hasMovingWalls = tier >= 1 || distanceMeters >= 110,
            hasColorGates = tier >= 1 || distanceMeters >= 80,
            hasSpinners = tier >= 2,
            hasLasers = tier >= 2,
            hasAsymmetry = tier >= 3,
            hasSpeedSurges = tier >= 4,
            rowSpacing = spacing,
            gapWidth = gap
        )
    }

    data class SpawnChunk(
        val obstacles: List<Obstacle>,
        val coins: List<Coin>,
        val powerUps: List<PowerUpItem>,
        val nextDelayDistance: Float
    )

    fun generateRow(
        nextId: () -> Int,
        mode: GameMode,
        spec: LevelSpec,
        spawnY: Float,
        rowIndex: Int,
        timeSec: Float,
        rng: Random
    ): SpawnChunk {
        val obs = mutableListOf<Obstacle>()
        val coins = mutableListOf<Coin>()
        val powerUps = mutableListOf<PowerUpItem>()

        // Pick a safe lane for the LEFT orb first; RIGHT orb mirror is automatically (1f - safeLeftX).
        val margin = spec.gapWidth * 0.5f + 0.08f
        val safeLeftX = margin + rng.nextFloat() * (1f - margin * 2f)
        val safeRightX = 1f - safeLeftX

        // First two rows in Level 1..2 are always super welcoming warm-up gates
        val roll = if (mode == GameMode.LEVELS && spec.level <= 2 && rowIndex < 2) {
            0.1f
        } else {
            rng.nextFloat()
        }

        val chooseColorGate = spec.hasColorGates && (
            (spec.level in 7..10 && rowIndex % 3 == 2) ||
                (roll in 0.58f..0.78f)
            )
        val chooseMoving = spec.hasMovingWalls && !chooseColorGate && roll in 0.34f..0.58f
        val chooseSpinner = spec.hasSpinners && !chooseColorGate && !chooseMoving && roll in 0.78f..0.90f
        val chooseLaser = spec.hasLasers && !chooseColorGate && !chooseMoving && !chooseSpinner && roll >= 0.90f

        when {
            chooseColorGate -> {
                val leftReq = if (rng.nextBoolean()) 0 else 1
                // Always pair opposite polarities on opposite sides so a single SWAP matches both or stays consistent
                val rightReq = 1 - leftReq
                obs += Obstacle(
                    id = nextId(),
                    side = 0,
                    type = ObstacleType.COLOR_GATE,
                    x = 0.5f,
                    y = spawnY,
                    width = 1.0f,
                    height = 0.026f,
                    requiredPolarity = leftReq
                )
                obs += Obstacle(
                    id = nextId(),
                    side = 1,
                    type = ObstacleType.COLOR_GATE,
                    x = 0.5f,
                    y = spawnY,
                    width = 1.0f,
                    height = 0.026f,
                    requiredPolarity = rightReq
                )
                // Coins line through safe lane just before gate
                coins += Coin(nextId(), 0, safeLeftX, spawnY + 0.09f)
                coins += Coin(nextId(), 1, safeRightX, spawnY + 0.09f)
            }

            chooseMoving -> {
                val wallWidth = (0.34f + (1f - spec.gapWidth) * 0.14f).coerceAtMost(0.46f)
                val amp = 0.22f
                val speed = (1.3f + min(spec.level, 50) * 0.032f).coerceAtMost(2.8f)
                val phase = rng.nextFloat() * (2f * PI.toFloat())
                val startLeftX = 0.5f
                val startRightX = 1f - startLeftX
                obs += Obstacle(
                    id = nextId(),
                    side = 0,
                    type = ObstacleType.MOVING_WALL,
                    x = startLeftX,
                    y = spawnY,
                    width = wallWidth,
                    height = 0.038f,
                    moveAmp = amp,
                    moveSpeed = speed,
                    movePhase = phase,
                    baseX = 0.5f
                )
                // Mirror phase opposite so center/edge lanes open rhythmically for mirrored orbs!
                obs += Obstacle(
                    id = nextId(),
                    side = 1,
                    type = ObstacleType.MOVING_WALL,
                    x = startRightX,
                    y = spawnY,
                    width = wallWidth,
                    height = 0.038f,
                    moveAmp = amp,
                    moveSpeed = speed,
                    movePhase = phase + PI.toFloat(),
                    baseX = 0.5f
                )
                coins += Coin(nextId(), 0, 0.22f, spawnY - 0.10f)
                coins += Coin(nextId(), 1, 0.78f, spawnY - 0.10f)
            }

            chooseSpinner -> {
                val spinDir = if (rng.nextBoolean()) 1f else -1f
                val spinRate = spinDir * (1.8f + min(spec.level, 50) * 0.025f).coerceAtMost(3.1f)
                // Keep spinner away from safeLeftX edge
                val spinnerLeftX = if (safeLeftX < 0.5f) 0.72f else 0.28f
                val spinnerRightX = 1f - spinnerLeftX
                obs += Obstacle(
                    id = nextId(),
                    side = 0,
                    type = ObstacleType.SPINNER,
                    x = spinnerLeftX,
                    y = spawnY,
                    width = 0.34f,
                    height = 0.024f,
                    spinSpeed = spinRate,
                    angleRad = rng.nextFloat() * PI.toFloat()
                )
                obs += Obstacle(
                    id = nextId(),
                    side = 1,
                    type = ObstacleType.SPINNER,
                    x = spinnerRightX,
                    y = spawnY,
                    width = 0.34f,
                    height = 0.024f,
                    spinSpeed = -spinRate,
                    angleRad = rng.nextFloat() * PI.toFloat()
                )
                coins += Coin(nextId(), 0, safeLeftX, spawnY)
                coins += Coin(nextId(), 1, safeRightX, spawnY)
            }

            chooseLaser -> {
                val period = (2.35f - min(spec.level, 50) * 0.015f).coerceAtLeast(1.55f)
                val phase = (timeSec * 0.3f + rng.nextFloat() * period)
                val laserSideBlock = safeLeftX > 0.5f
                obs += Obstacle(
                    id = nextId(),
                    side = 0,
                    type = ObstacleType.LASER_GATE,
                    x = if (laserSideBlock) 0.28f else 0.72f,
                    y = spawnY,
                    width = 0.52f,
                    height = 0.020f,
                    laserPeriod = period,
                    laserPhase = phase
                )
                obs += Obstacle(
                    id = nextId(),
                    side = 1,
                    type = ObstacleType.LASER_GATE,
                    x = if (laserSideBlock) 0.72f else 0.28f,
                    y = spawnY,
                    width = 0.52f,
                    height = 0.020f,
                    laserPeriod = period,
                    laserPhase = phase + period * 0.15f
                )
                coins += Coin(nextId(), 0, safeLeftX, spawnY)
                coins += Coin(nextId(), 1, safeRightX, spawnY)
            }

            else -> {
                // Static dual-lane blocks with guaranteed navigable mirrored gap
                addGapRow(nextId, obs, side = 0, y = spawnY, gapCenter = safeLeftX, gapWidth = spec.gapWidth)
                if (spec.hasAsymmetry && rng.nextFloat() < 0.48f) {
                    // Asymmetric right side: slightly wider gap shifted within guaranteed overlap with safeRightX
                    val rightGapWidth = (spec.gapWidth + 0.05f).coerceAtMost(0.39f)
                    val offset = (rng.nextFloat() - 0.5f) * 0.06f
                    val rightCenter = (safeRightX + offset).coerceIn(rightGapWidth * 0.5f + 0.04f, 1f - rightGapWidth * 0.5f - 0.04f)
                    addGapRow(nextId, obs, side = 1, y = spawnY, gapCenter = rightCenter, gapWidth = rightGapWidth)
                } else {
                    addGapRow(nextId, obs, side = 1, y = spawnY, gapCenter = safeRightX, gapWidth = spec.gapWidth)
                }

                // Reward coin arc inside the safe gap
                coins += Coin(nextId(), 0, safeLeftX, spawnY)
                coins += Coin(nextId(), 1, safeRightX, spawnY)
                if (rng.nextFloat() < 0.55f) {
                    coins += Coin(nextId(), 0, safeLeftX, spawnY - 0.095f)
                    coins += Coin(nextId(), 1, safeRightX, spawnY - 0.095f)
                }
            }
        }

        // Spawn power-ups generously every few rows so runs feel juicy & strategic
        val powerUpChance = if (spec.level >= 16) 0.24f else 0.17f
        if (rowIndex > 1 && rowIndex % 5 == 3 && rng.nextFloat() < 0.72f || rng.nextFloat() < powerUpChance * 0.35f) {
            val type = when (rng.nextInt(3)) {
                0 -> PowerUpType.SHIELD
                1 -> PowerUpType.SLOW_MO
                else -> PowerUpType.MAGNET
            }
            val side = rng.nextInt(2)
            val px = if (side == 0) safeLeftX else safeRightX
            powerUps += PowerUpItem(nextId(), side, type, px, spawnY - 0.145f)
        }

        val spacingJitter = (rng.nextFloat() - 0.5f) * 0.045f
        val extraDelay = if (chooseColorGate) 0.06f else 0f
        return SpawnChunk(
            obstacles = obs,
            coins = coins,
            powerUps = powerUps,
            nextDelayDistance = (spec.rowSpacing + spacingJitter + extraDelay).coerceAtLeast(0.22f)
        )
    }

    private fun addGapRow(
        nextId: () -> Int,
        out: MutableList<Obstacle>,
        side: Int,
        y: Float,
        gapCenter: Float,
        gapWidth: Float
    ) {
        val leftEdge = (gapCenter - gapWidth * 0.5f).coerceAtLeast(0f)
        val rightEdge = (gapCenter + gapWidth * 0.5f).coerceAtMost(1f)
        val blockHeight = 0.040f

        if (leftEdge > 0.04f) {
            out += Obstacle(
                id = nextId(),
                side = side,
                type = ObstacleType.STATIC_BLOCK,
                x = leftEdge * 0.5f,
                y = y,
                width = leftEdge,
                height = blockHeight
            )
        }
        val rightW = 1f - rightEdge
        if (rightW > 0.04f) {
            out += Obstacle(
                id = nextId(),
                side = side,
                type = ObstacleType.STATIC_BLOCK,
                x = rightEdge + rightW * 0.5f,
                y = y,
                width = rightW,
                height = blockHeight
            )
        }
    }
}
