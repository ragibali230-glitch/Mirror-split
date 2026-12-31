package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.GameMode
import com.example.data.PowerUpType
import com.example.data.WorldTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var side: Int, // -1 for full screen (confetti), 0 = left, 1 = right
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    val maxLife: Float,
    val isConfetti: Boolean = false,
    var rotation: Float = 0f,
    var rotSpeed: Float = 0f
)

data class FloatingCallout(
    val id: Int,
    val text: String,
    val xNorm: Float, // full screen normalized [0..1]
    var yNorm: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class TrailSample(
    val side: Int,
    val x: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

data class FlipWave(
    var life: Float,
    val maxLife: Float = 0.36f
)

interface GameCallbacks {
    fun onSwap()
    fun onCoin(combo: Int)
    fun onNearMiss(combo: Int)
    fun onPowerUp(type: PowerUpType)
    fun onShieldBreak()
    fun onGatePass()
    fun onShatter()
    fun onLevelComplete(coinsEarned: Int, score: Int, nearMisses: Int)
    fun onGameOver(coinsEarned: Int, score: Int, distanceMeters: Int, nearMisses: Int)
}

class GameEngine(private val callbacks: GameCallbacks) {
    private var idCounter = 1
    private val rng = Random(System.currentTimeMillis())

    var mode: GameMode = GameMode.LEVELS
        private set
    var currentLevel: Int = 1
        private set
    var spec: LevelSpec = LevelGenerator.specForLevel(1)
        private set
    var theme: WorldTheme = WorldTheme.DAYLIGHT
        private set

    // Mirror orb coordinates (normalized within each half [0..1])
    var leftOrbX: Float = 0.5f
        private set
    var targetLeftOrbX: Float = 0.5f
    val rightOrbX: Float
        get() = 1f - leftOrbX
    val orbY: Float = 0.74f
    val orbRadiusNorm: Float = 0.056f // relative to one half-width

    // Polarity: false = left side light color, right side shadow color; true = swapped
    var isPolaritySwapped: Boolean = false
        private set

    // Active run stats
    var running: Boolean = false
        private set
    var ambientDemo: Boolean = true
    var distanceTraveled: Float = 0f
        private set
    var distanceMeters: Int = 0
        private set
    var score: Int = 0
        private set
    var runCoins: Int = 0
        private set
    var runNearMisses: Int = 0
        private set
    var nearMissCombo: Int = 1
        private set
    private var comboDecayTimer: Float = 0f

    // Power-ups
    var hasShield: Boolean = false
        private set
    var slowMoTimer: Float = 0f
        private set
    var magnetTimer: Float = 0f
        private set
    var invulnTimer: Float = 0f
        private set

    // Juice
    var screenShake: Float = 0f
        private set
    var hitFlash: Float = 0f
        private set
    var worldTimeSec: Float = 0f
        private set
    var scrollOffset: Float = 0f
        private set
    var tutorialHintTimer: Float = 0f
        private set
    var frameRevision: Int = 0
        private set

    // Entities
    val obstacles = mutableListOf<Obstacle>()
    val coins = mutableListOf<Coin>()
    val powerUps = mutableListOf<PowerUpItem>()
    val particles = mutableListOf<Particle>()
    val callouts = mutableListOf<FloatingCallout>()
    val trails = mutableListOf<TrailSample>()
    val flipWaves = mutableListOf<FlipWave>()

    private var spawnAccumulator: Float = 0f
    private var nextRowDistance: Float = 0.25f
    private var rowIndex: Int = 0
    private var trailEmitTimer: Float = 0f
    private var speedSurgePhase: Float = 0f
    private var lastEndlessTier: Int = 0

    // Snapshot for HUD throttling
    val progressRatio: Float
        get() = if (mode == GameMode.LEVELS) {
            (distanceTraveled / spec.targetDistance).coerceIn(0f, 1f)
        } else {
            ((distanceMeters % 250) / 250f).coerceIn(0f, 1f)
        }

    val currentSpeedFactor: Float
        get() {
            val slow = if (slowMoTimer > 0f) 0.52f else 1.0f
            val surge = if (spec.hasSpeedSurges) {
                1f + 0.14f * sin(speedSurgePhase).coerceAtLeast(0f)
            } else 1f
            return slow * surge
        }

    fun startAmbientHome() {
        ambientDemo = true
        running = false
        theme = WorldTheme.CYBER_GLASS
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        particles.clear()
        callouts.clear()
        trails.clear()
        flipWaves.clear()
        leftOrbX = 0.5f
        targetLeftOrbX = 0.5f
        isPolaritySwapped = false
    }

    fun startRun(gameMode: GameMode, level: Int) {
        mode = gameMode
        currentLevel = level.coerceAtLeast(1)
        spec = if (mode == GameMode.LEVELS) {
            LevelGenerator.specForLevel(currentLevel)
        } else {
            LevelGenerator.specForEndless(0)
        }
        theme = spec.theme
        ambientDemo = false
        running = true

        leftOrbX = 0.5f
        targetLeftOrbX = 0.5f
        isPolaritySwapped = false

        distanceTraveled = 0f
        distanceMeters = 0
        score = 0
        runCoins = 0
        runNearMisses = 0
        nearMissCombo = 1
        comboDecayTimer = 0f

        hasShield = false
        slowMoTimer = 0f
        magnetTimer = 0f
        invulnTimer = 0f
        screenShake = 0f
        hitFlash = 0f
        worldTimeSec = 0f
        scrollOffset = 0f
        spawnAccumulator = 0f
        nextRowDistance = 0.22f
        rowIndex = 0
        speedSurgePhase = 0f
        lastEndlessTier = 0
        tutorialHintTimer = if (mode == GameMode.LEVELS && currentLevel == 1) 4.2f else 0f

        obstacles.clear()
        coins.clear()
        powerUps.clear()
        particles.clear()
        callouts.clear()
        trails.clear()
        flipWaves.clear()
    }

    fun reviveWithShield() {
        running = true
        hasShield = true
        invulnTimer = 2.2f
        screenShake = 0f
        hitFlash = 0.35f
        // Clear obstacles dangerously close to the orbs so revive is always fair
        obstacles.removeAll { it.y > 0.45f && it.y < 0.90f }
        spawnCallout("REVIVED!", 0.5f, 0.52f, Color(0xFF38BDF8))
        emitBurst(0, leftOrbX, orbY, Color(0xFF3B82F6), 14)
        emitBurst(1, rightOrbX, orbY, Color(0xFF3B82F6), 14)
        callbacks.onPowerUp(PowerUpType.SHIELD)
    }

    fun resume() {
        if (!ambientDemo) running = true
    }

    fun pause() {
        running = false
    }

    fun setDragPositionNormalized(fullScreenXNorm: Float) {
        // Player can slide anywhere smoothly across the screen; left half controls directly,
        // dragging across full width also maps gracefully with sensitive response.
        val mapped = (fullScreenXNorm * 2f).coerceIn(0.09f, 0.91f)
        targetLeftOrbX = mapped
    }

    fun shiftDragDeltaNormalized(deltaFullWidthNorm: Float) {
        targetLeftOrbX = (targetLeftOrbX + deltaFullWidthNorm * 1.9f).coerceIn(0.09f, 0.91f)
    }

    fun swapPolarity() {
        if (!running) return
        isPolaritySwapped = !isPolaritySwapped
        flipWaves += FlipWave(life = 0.36f)
        emitBurst(0, leftOrbX, orbY, currentOrbColor(0), 6)
        emitBurst(1, rightOrbX, orbY, currentOrbColor(1), 6)
        callbacks.onSwap()
    }

    fun currentOrbColor(side: Int): Color {
        val leftVisual = if (isPolaritySwapped) theme.rightOrbColor else theme.leftOrbColor
        val rightVisual = if (isPolaritySwapped) theme.leftOrbColor else theme.rightOrbColor
        return if (side == 0) leftVisual else rightVisual
    }

    fun currentOrbGlow(side: Int): Color {
        val leftGlow = if (isPolaritySwapped) theme.rightOrbGlow else theme.leftOrbGlow
        val rightGlow = if (isPolaritySwapped) theme.leftOrbGlow else theme.rightOrbGlow
        return if (side == 0) leftGlow else rightGlow
    }

    private fun currentOrbPolarity(side: Int): Int {
        // 0 = left/light polarity, 1 = right/shadow polarity
        return if (side == 0) {
            if (isPolaritySwapped) 1 else 0
        } else {
            if (isPolaritySwapped) 0 else 1
        }
    }

    fun step(rawDt: Float, halfWidthToHeightRatio: Float) {
        val dt = rawDt.coerceIn(0f, 0.045f)
        worldTimeSec += dt
        frameRevision++

        // Update particles & callouts even after game over / level clear for confetti & shatter bursts
        updateEffects(dt)

        if (ambientDemo) {
            // Silky gentle mirrored sine dance on Home screen
            leftOrbX = 0.5f + sin(worldTimeSec * 1.35f) * 0.28f
            scrollOffset = (scrollOffset + dt * 0.16f) % 1f
            trailEmitTimer += dt
            if (trailEmitTimer >= 0.032f) {
                trailEmitTimer = 0f
                trails += TrailSample(0, leftOrbX, orbY, 0.48f, 0.48f, theme.leftOrbGlow)
                trails += TrailSample(1, rightOrbX, orbY, 0.48f, 0.48f, theme.rightOrbGlow)
            }
            return
        }

        if (!running) return

        // Smooth responsive orb tracking
        val lerpAlpha = (1f - kotlin.math.exp(-26f * dt)).coerceIn(0f, 1f)
        leftOrbX += (targetLeftOrbX - leftOrbX) * lerpAlpha

        // Timers
        if (tutorialHintTimer > 0f) tutorialHintTimer = (tutorialHintTimer - dt).coerceAtLeast(0f)
        if (slowMoTimer > 0f) slowMoTimer = (slowMoTimer - dt).coerceAtLeast(0f)
        if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (comboDecayTimer > 0f) {
            comboDecayTimer -= dt
            if (comboDecayTimer <= 0f) nearMissCombo = 1
        }

        speedSurgePhase += dt * 1.1f
        val effectiveSpeed = spec.baseSpeed * currentSpeedFactor
        val dy = effectiveSpeed * dt

        scrollOffset = (scrollOffset + dy) % 1f
        distanceTraveled += dy
        val newMeters = (distanceTraveled * 58f).toInt()
        if (newMeters > distanceMeters) {
            score += (newMeters - distanceMeters)
            distanceMeters = newMeters
        }

        // Dynamic Endless tiering every 250m
        if (mode == GameMode.ENDLESS) {
            val tier = distanceMeters / 250
            if (tier > lastEndlessTier) {
                lastEndlessTier = tier
                spec = LevelGenerator.specForEndless(distanceMeters)
                theme = spec.theme
                spawnCallout("WORLD SHIFT!", 0.5f, 0.34f, theme.dividerColor)
                emitConfettiBurst(26)
            } else {
                spec = LevelGenerator.specForEndless(distanceMeters)
            }
        }

        // Check Level Clear
        if (mode == GameMode.LEVELS && distanceTraveled >= spec.targetDistance) {
            running = false
            val bonusCoins = 20 + currentLevel * 3
            runCoins += bonusCoins
            score += 150 + currentLevel * 25
            emitConfettiBurst(64)
            callbacks.onLevelComplete(runCoins, score, runNearMisses)
            return
        }

        // Trail emission
        trailEmitTimer += dt
        if (trailEmitTimer >= 0.025f) {
            trailEmitTimer = 0f
            trails += TrailSample(0, leftOrbX, orbY, 0.38f, 0.38f, currentOrbGlow(0))
            trails += TrailSample(1, rightOrbX, orbY, 0.38f, 0.38f, currentOrbGlow(1))
        }

        // Spawn upcoming rows
        spawnAccumulator += dy
        if (spawnAccumulator >= nextRowDistance) {
            spawnAccumulator -= nextRowDistance
            val chunk = LevelGenerator.generateRow(
                nextId = { idCounter++ },
                mode = mode,
                spec = spec,
                spawnY = -0.10f,
                rowIndex = rowIndex++,
                timeSec = worldTimeSec,
                rng = rng
            )
            obstacles.addAll(chunk.obstacles)
            coins.addAll(chunk.coins)
            powerUps.addAll(chunk.powerUps)
            nextRowDistance = chunk.nextDelayDistance
        }

        val aspect = halfWidthToHeightRatio.coerceIn(0.22f, 0.85f)
        val orbRadiusY = orbRadiusNorm * aspect

        // Move & collide obstacles
        var collided = false
        for (obs in obstacles) {
            obs.y += dy
            when (obs.type) {
                ObstacleType.MOVING_WALL -> {
                    obs.x = (obs.baseX + sin(worldTimeSec * obs.moveSpeed + obs.movePhase) * obs.moveAmp)
                        .coerceIn(obs.width * 0.5f, 1f - obs.width * 0.5f)
                }
                ObstacleType.SPINNER -> {
                    obs.angleRad += obs.spinSpeed * dt * (if (slowMoTimer > 0f) 0.55f else 1f)
                }
                else -> Unit
            }

            val orbX = if (obs.side == 0) leftOrbX else rightOrbX

            // Check collision
            if (obs.y > orbY - 0.18f && obs.y < orbY + 0.18f) {
                val hit = checkObstacleHit(obs, orbX, orbY, orbRadiusNorm, orbRadiusY, aspect)
                if (hit) {
                    if (obs.type == ObstacleType.COLOR_GATE) {
                        if (!obs.gateCleared) {
                            obs.gateCleared = true
                            if (currentOrbPolarity(obs.side) == obs.requiredPolarity) {
                                // Perfect polarity match!
                                score += 12 * nearMissCombo
                                emitBurst(obs.side, orbX, orbY, currentOrbGlow(obs.side), 8)
                                callbacks.onGatePass()
                            } else {
                                if (handleImpact(obs.side, orbX, orbY)) {
                                    collided = true
                                    break
                                }
                            }
                        }
                    } else if (obs.type == ObstacleType.LASER_GATE && !obs.isLaserActive(worldTimeSec)) {
                        // Laser safely turned off
                    } else {
                        if (handleImpact(obs.side, orbX, orbY)) {
                            collided = true
                            break
                        }
                    }
                } else if (!obs.nearMissed && obs.y >= orbY + 0.015f && obs.type != ObstacleType.COLOR_GATE) {
                    // Check Near-Miss margin
                    if (obs.type != ObstacleType.LASER_GATE || obs.isLaserActive(worldTimeSec)) {
                        val clearance = obstacleClearance(obs, orbX, orbY, orbRadiusNorm, orbRadiusY, aspect)
                        if (clearance in 0f..0.095f) {
                            obs.nearMissed = true
                            obs.passed = true
                            runNearMisses++
                            nearMissCombo = (nearMissCombo + 1).coerceAtMost(5)
                            comboDecayTimer = 4.2f
                            score += 20 * nearMissCombo
                            val fullX = if (obs.side == 0) orbX * 0.5f else 0.5f + orbX * 0.5f
                            spawnCallout(
                                text = "CLOSE! x$nearMissCombo",
                                xNorm = fullX.coerceIn(0.18f, 0.82f),
                                yNorm = orbY - 0.06f,
                                color = Color(0xFFFBBF24)
                            )
                            emitBurst(obs.side, orbX, orbY, Color(0xFFFBBF24), 10)
                            callbacks.onNearMiss(nearMissCombo)
                        }
                    }
                }
            }
        }

        if (collided) return

        // Update coins (with Magnet pull!)
        for (coin in coins) {
            if (coin.collected) continue
            coin.y += dy
            val orbX = if (coin.side == 0) leftOrbX else rightOrbX
            val dx = orbX - coin.x
            val dyC = (orbY - coin.y) / aspect
            val dist = hypot(dx, dyC)

            if (magnetTimer > 0f && dist < 0.90f) {
                coin.magnetized = true
                val pullSpeed = 2.6f * dt
                if (dist > 0.001f) {
                    coin.x += (dx / dist) * pullSpeed
                    coin.y += (dyC / dist) * pullSpeed * aspect
                }
            }

            if (dist <= orbRadiusNorm + 0.055f) {
                coin.collected = true
                val coinGain = if (nearMissCombo >= 2) 2 else 1
                runCoins += coinGain
                score += 10 * nearMissCombo
                emitBurst(coin.side, coin.x, coin.y, Color(0xFFFBBF24), 7)
                callbacks.onCoin(nearMissCombo)
            }
        }

        // Update power-ups
        for (item in powerUps) {
            if (item.collected) continue
            item.y += dy
            val orbX = if (item.side == 0) leftOrbX else rightOrbX
            val dx = orbX - item.x
            val dyP = (orbY - item.y) / aspect
            val dist = hypot(dx, dyP)
            if (dist <= orbRadiusNorm + 0.075f) {
                item.collected = true
                activatePowerUp(item.type, item.side, item.x, item.y)
            }
        }

        // Prune off-screen entities
        obstacles.removeAll { it.y > 1.18f }
        coins.removeAll { it.collected || it.y > 1.15f }
        powerUps.removeAll { it.collected || it.y > 1.15f }
    }

    private fun activatePowerUp(type: PowerUpType, side: Int, x: Float, y: Float) {
        when (type) {
            PowerUpType.SHIELD -> hasShield = true
            PowerUpType.SLOW_MO -> slowMoTimer = type.durationSec
            PowerUpType.MAGNET -> magnetTimer = type.durationSec
        }
        val fullX = if (side == 0) x * 0.5f else 0.5f + x * 0.5f
        spawnCallout(type.displayName, fullX.coerceIn(0.2f, 0.8f), y - 0.04f, type.color)
        emitBurst(side, x, y, type.color, 14)
        callbacks.onPowerUp(type)
    }

    /** Returns true if run ended, false if absorbed by Shield/invulnerability. */
    private fun handleImpact(side: Int, orbX: Float, orbY: Float): Boolean {
        if (invulnTimer > 0f) return false
        if (hasShield) {
            hasShield = false
            invulnTimer = 1.05f
            screenShake = 0.024f
            hitFlash = 0.45f
            emitBurst(side, orbX, orbY, Color(0xFF3B82F6), 22)
            spawnCallout("SHIELD SAVED!", 0.5f, orbY - 0.11f, Color(0xFF60A5FA))
            callbacks.onShieldBreak()
            return false
        }
        // Shatter!
        running = false
        screenShake = 0.042f
        hitFlash = 0.85f
        emitBurst(0, leftOrbX, orbY, currentOrbGlow(0), 28)
        emitBurst(1, rightOrbX, orbY, currentOrbGlow(1), 28)
        callbacks.onShatter()
        callbacks.onGameOver(runCoins, score, distanceMeters, runNearMisses)
        return true
    }

    private fun checkObstacleHit(
        obs: Obstacle,
        orbX: Float,
        orbY: Float,
        rX: Float,
        rY: Float,
        aspect: Float
    ): Boolean {
        // Slight forgiving inset so grazing feels fair and exciting
        val hitRX = rX * 0.84f
        val hitRY = rY * 0.84f
        return when (obs.type) {
            ObstacleType.SPINNER -> {
                // Transform orb point into spinner's local unrotated space (in uniform aspect coords)
                val dx = (orbX - obs.x)
                val dy = (orbY - obs.y) / aspect
                val cosA = cos(-obs.angleRad)
                val sinA = sin(-obs.angleRad)
                val localX = dx * cosA - dy * sinA
                val localY = dx * sinA + dy * cosA
                val halfLen = obs.width * 0.5f
                val halfThick = (obs.height / aspect) * 0.5f
                val cx = localX.coerceIn(-halfLen, halfLen)
                val cy = localY.coerceIn(-halfThick, halfThick)
                hypot(localX - cx, localY - cy) < hitRX
            }
            ObstacleType.COLOR_GATE -> {
                abs(orbY - obs.y) <= (obs.height * 0.5f + hitRY)
            }
            else -> {
                val halfW = obs.width * 0.5f
                val halfH = obs.height * 0.5f
                val closestX = orbX.coerceIn(obs.x - halfW, obs.x + halfW)
                val closestY = orbY.coerceIn(obs.y - halfH, obs.y + halfH)
                val dx = (orbX - closestX)
                val dy = (orbY - closestY) / aspect
                hypot(dx, dy) < hitRX
            }
        }
    }

    private fun obstacleClearance(
        obs: Obstacle,
        orbX: Float,
        orbY: Float,
        rX: Float,
        rY: Float,
        aspect: Float
    ): Float {
        return when (obs.type) {
            ObstacleType.SPINNER -> {
                val dx = (orbX - obs.x)
                val dy = (orbY - obs.y) / aspect
                val cosA = cos(-obs.angleRad)
                val sinA = sin(-obs.angleRad)
                val localX = dx * cosA - dy * sinA
                val localY = dx * sinA + dy * cosA
                val halfLen = obs.width * 0.5f
                val halfThick = (obs.height / aspect) * 0.5f
                val cx = localX.coerceIn(-halfLen, halfLen)
                val cy = localY.coerceIn(-halfThick, halfThick)
                hypot(localX - cx, localY - cy) - rX * 0.84f
            }
            else -> {
                val halfW = obs.width * 0.5f
                val halfH = obs.height * 0.5f
                val closestX = orbX.coerceIn(obs.x - halfW, obs.x + halfW)
                val closestY = orbY.coerceIn(obs.y - halfH, obs.y + halfH)
                val dx = (orbX - closestX)
                val dy = (orbY - closestY) / aspect
                hypot(dx, dy) - rX * 0.84f
            }
        }
    }

    private fun updateEffects(dt: Float) {
        if (screenShake > 0f) screenShake = (screenShake - dt * 0.14f).coerceAtLeast(0f)
        if (hitFlash > 0f) hitFlash = (hitFlash - dt * 2.2f).coerceAtLeast(0f)

        for (p in particles) {
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.isConfetti) {
                p.vy += 0.58f * dt
                p.rotation += p.rotSpeed * dt
            } else {
                p.vx *= 0.96f
                p.vy *= 0.96f
            }
            p.life -= dt
        }
        particles.removeAll { it.life <= 0f }

        for (c in callouts) {
            c.yNorm -= dt * 0.085f
            c.life -= dt
        }
        callouts.removeAll { it.life <= 0f }

        for (t in trails) {
            t.life -= dt
        }
        trails.removeAll { it.life <= 0f }

        for (w in flipWaves) {
            w.life -= dt
        }
        flipWaves.removeAll { it.life <= 0f }
    }

    private fun spawnCallout(text: String, xNorm: Float, yNorm: Float, color: Color) {
        callouts += FloatingCallout(
            id = idCounter++,
            text = text,
            xNorm = xNorm,
            yNorm = yNorm,
            color = color,
            life = 0.85f,
            maxLife = 0.85f
        )
    }

    private fun emitBurst(side: Int, x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.20f + rng.nextFloat() * 0.55f
            particles += Particle(
                side = side,
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed * 0.55f,
                size = 0.012f + rng.nextFloat() * 0.016f,
                color = color,
                life = 0.35f + rng.nextFloat() * 0.35f,
                maxLife = 0.70f
            )
        }
    }

    private fun emitConfettiBurst(count: Int) {
        val palette = listOf(
            Color(0xFF38BDF8),
            Color(0xFFFBBF24),
            Color(0xFFEC4899),
            Color(0xFF10B981),
            Color(0xFFF8FAFC)
        )
        repeat(count) {
            particles += Particle(
                side = -1,
                x = 0.15f + rng.nextFloat() * 0.70f,
                y = 0.18f + rng.nextFloat() * 0.20f,
                vx = (rng.nextFloat() - 0.5f) * 0.75f,
                vy = -0.35f - rng.nextFloat() * 0.45f,
                size = 0.014f + rng.nextFloat() * 0.014f,
                color = palette[rng.nextInt(palette.size)],
                life = 1.6f + rng.nextFloat() * 1.1f,
                maxLife = 2.7f,
                isConfetti = true,
                rotation = rng.nextFloat() * 360f,
                rotSpeed = (rng.nextFloat() - 0.5f) * 420f
            )
        }
    }
}
