package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.data.OrbShape
import com.example.data.PowerUpType
import com.example.data.TrailStyle
import com.example.game.GameEngine
import com.example.game.Obstacle
import com.example.game.ObstacleType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MirrorSplitCanvas(
    engine: GameEngine,
    equippedShape: OrbShape,
    equippedTrail: TrailStyle,
    isPlaying: Boolean,
    onTick: (Float, Float) -> Unit,
    onDoubleTapSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var frameTrigger by remember { mutableIntStateOf(0) }

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(12f, 0f, 3f, android.graphics.Color.argb(170, 0, 0, 0))
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                } else {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                    lastNanos = nanos
                    val aspect = (canvasSize.width * 0.5f) / canvasSize.height.coerceAtLeast(1)
                    onTick(dt, aspect)
                    frameTrigger = engine.frameRevision
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .then(
                if (isPlaying) {
                    Modifier
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { _, dragAmount ->
                                if (canvasSize.width > 0) {
                                    engine.shiftDragDeltaNormalized(dragAmount / canvasSize.width.toFloat())
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { onDoubleTapSwap() },
                                onPress = { offset ->
                                    if (canvasSize.width > 0) {
                                        val normX = offset.x / canvasSize.width.toFloat()
                                        // Direct intuitive jump when tapping the left half
                                        if (normX < 0.52f) {
                                            engine.setDragPositionNormalized(normX)
                                        }
                                    }
                                    tryAwaitRelease()
                                }
                            )
                        }
                } else {
                    Modifier
                }
            )
    ) {
        // Consume frameTrigger so Compose redraws cleanly at display refresh rate
        val _tick = frameTrigger
        val w = size.width
        val h = size.height
        val halfW = w * 0.5f
        val theme = engine.theme

        // Screen shake offset
        val shakeMag = engine.screenShake * w
        val shakeX = if (shakeMag > 0.2f) sin(engine.worldTimeSec * 92f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) cos(engine.worldTimeSec * 77f) * shakeMag else 0f

        drawContext.canvas.save()
        drawContext.canvas.translate(shakeX, shakeY)

        // 1. Dual World Backgrounds
        drawRect(
            brush = Brush.verticalGradient(listOf(theme.leftBgTop, theme.leftBgBottom)),
            topLeft = Offset.Zero,
            size = Size(halfW, h)
        )
        drawRect(
            brush = Brush.verticalGradient(listOf(theme.rightBgTop, theme.rightBgBottom)),
            topLeft = Offset(halfW, 0f),
            size = Size(halfW, h)
        )

        // 2. Parallax scrolling guide lines (speed feel)
        drawScrollingLines(halfW, h, engine.scrollOffset, theme.gridLineLeft, theme.gridLineRight)

        // 3. Center Glowing Mirror Divider
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    theme.dividerColor.copy(alpha = 0.26f),
                    theme.dividerColor.copy(alpha = 0.85f),
                    theme.dividerColor.copy(alpha = 0.26f),
                    Color.Transparent
                ),
                startX = halfW - 18f,
                endX = halfW + 18f
            ),
            topLeft = Offset(halfW - 18f, 0f),
            size = Size(36f, h)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(halfW, 0f),
            end = Offset(halfW, h),
            strokeWidth = 2.5f
        )

        // 4. Polarity Flip Waves
        for (wave in engine.flipWaves) {
            val p = 1f - (wave.life / wave.maxLife).coerceIn(0f, 1f)
            val rad = p * halfW * 1.15f
            val alpha = (1f - p) * 0.55f
            drawCircle(
                color = engine.currentOrbGlow(0).copy(alpha = alpha),
                radius = rad,
                center = Offset(engine.leftOrbX * halfW, engine.orbY * h),
                style = Stroke(width = 6f * (1f - p) + 1.5f)
            )
            drawCircle(
                color = engine.currentOrbGlow(1).copy(alpha = alpha),
                radius = rad,
                center = Offset(halfW + engine.rightOrbX * halfW, engine.orbY * h),
                style = Stroke(width = 6f * (1f - p) + 1.5f)
            )
        }

        // 5. Obstacles
        for (obs in engine.obstacles) {
            drawObstacle(obs, halfW, h, engine)
        }

        // 6. Coins + Magnet tether
        val orbLeftPx = Offset(engine.leftOrbX * halfW, engine.orbY * h)
        val orbRightPx = Offset(halfW + engine.rightOrbX * halfW, engine.orbY * h)
        for (coin in engine.coins) {
            if (coin.collected) continue
            val cx = if (coin.side == 0) coin.x * halfW else halfW + coin.x * halfW
            val cy = coin.y * h
            val coinCenter = Offset(cx, cy)

            if (coin.magnetized && engine.magnetTimer > 0f) {
                val target = if (coin.side == 0) orbLeftPx else orbRightPx
                drawLine(
                    color = Color(0xFFFBBF24).copy(alpha = 0.35f),
                    start = coinCenter,
                    end = target,
                    strokeWidth = 2.5f
                )
            }

            val pulse = 1f + sin(engine.worldTimeSec * 7f + coin.id) * 0.08f
            val r = (halfW * 0.036f) * pulse
            drawCircle(
                color = Color(0xFFFBBF24).copy(alpha = 0.25f),
                radius = r * 1.65f,
                center = coinCenter
            )
            drawCircle(
                color = Color(0xFFFBBF24),
                radius = r,
                center = coinCenter
            )
            drawCircle(
                color = Color(0xFFFFFBEB),
                radius = r * 0.48f,
                center = coinCenter
            )
        }

        // 7. Power-Ups
        for (item in engine.powerUps) {
            if (item.collected) continue
            val px = if (item.side == 0) item.x * halfW else halfW + item.x * halfW
            val py = item.y * h
            drawPowerUpItem(Offset(px, py), halfW * 0.052f, item.type, engine.worldTimeSec)
        }

        // 8. Trails
        drawOrbTrails(engine, halfW, h, equippedTrail)

        // 9. Dual Glowing Orbs
        val orbRadiusPx = engine.orbRadiusNorm * halfW
        val blinkHidden = engine.invulnTimer > 0f && ((engine.worldTimeSec * 16f).toInt() % 2 == 0)
        if (!blinkHidden) {
            drawMirrorOrb(
                center = orbLeftPx,
                radius = orbRadiusPx,
                fill = engine.currentOrbColor(0),
                glow = engine.currentOrbGlow(0),
                shape = equippedShape,
                hasShield = engine.hasShield,
                hasMagnet = engine.magnetTimer > 0f,
                timeSec = engine.worldTimeSec
            )
            drawMirrorOrb(
                center = orbRightPx,
                radius = orbRadiusPx,
                fill = engine.currentOrbColor(1),
                glow = engine.currentOrbGlow(1),
                shape = equippedShape,
                hasShield = engine.hasShield,
                hasMagnet = engine.magnetTimer > 0f,
                timeSec = engine.worldTimeSec
            )
        }

        // 10. Particles & Confetti
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val px = when (p.side) {
                0 -> p.x * halfW
                1 -> halfW + p.x * halfW
                else -> p.x * w
            }
            val py = p.y * h
            val sz = p.size * halfW
            if (p.isConfetti) {
                rotate(p.rotation, pivot = Offset(px, py)) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - sz, py - sz * 0.45f),
                        size = Size(sz * 2f, sz * 0.9f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            } else {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = sz * (0.4f + alpha * 0.7f),
                    center = Offset(px, py)
                )
            }
        }

        // 11. Slow-Mo Cyan Vignette
        if (engine.slowMoTimer > 0f) {
            val strength = (engine.slowMoTimer / PowerUpType.SLOW_MO.durationSec).coerceIn(0f, 1f) * 0.25f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF06B6D4).copy(alpha = strength)),
                    center = Offset(halfW, h * 0.5f),
                    radius = h * 0.72f
                ),
                size = Size(w, h)
            )
        }

        // 12. Impact Flash
        if (engine.hitFlash > 0f) {
            drawRect(
                color = Color.White.copy(alpha = engine.hitFlash * 0.35f),
                size = Size(w, h)
            )
        }

        // 13. Floating Callouts (CLOSE! x2, etc.)
        for (c in engine.callouts) {
            val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
            textPaint.color = c.color.copy(alpha = alpha).toArgb()
            textPaint.textSize = (w * 0.056f).coerceIn(34f, 64f)
            drawContext.canvas.nativeCanvas.drawText(
                c.text,
                c.xNorm * w,
                c.yNorm * h,
                textPaint
            )
        }

        drawContext.canvas.restore()
    }
}

private fun DrawScope.drawScrollingLines(
    halfW: Float,
    h: Float,
    scrollOffset: Float,
    leftColor: Color,
    rightColor: Color
) {
    // Horizontal scrolling depth lines
    val rows = 10
    val stepY = h / rows
    val offsetPx = (scrollOffset * stepY * 3f) % stepY
    for (i in -1..rows) {
        val y = i * stepY + offsetPx
        drawLine(leftColor, Offset(0f, y), Offset(halfW, y), strokeWidth = 1.6f)
        drawLine(rightColor, Offset(halfW, y), Offset(halfW * 2f, y), strokeWidth = 1.6f)
    }
    // Vertical lane guide hairlines
    val cols = 4
    for (c in 1 until cols) {
        val lx = halfW * (c.toFloat() / cols)
        drawLine(leftColor.copy(alpha = leftColor.alpha * 0.65f), Offset(lx, 0f), Offset(lx, h), 1f)
        drawLine(rightColor.copy(alpha = rightColor.alpha * 0.65f), Offset(halfW + lx, 0f), Offset(halfW + lx, h), 1f)
    }
}

private fun DrawScope.drawObstacle(
    obs: Obstacle,
    halfW: Float,
    h: Float,
    engine: GameEngine
) {
    val startX = if (obs.side == 0) 0f else halfW
    val cx = startX + obs.x * halfW
    val cy = obs.y * h
    val bw = obs.width * halfW
    val bh = obs.height * h
    val theme = engine.theme

    val fillColor = if (obs.side == 0) theme.leftHazardColor else theme.rightHazardColor
    val edgeColor = if (obs.side == 0) theme.leftHazardEdge else theme.rightHazardEdge

    when (obs.type) {
        ObstacleType.STATIC_BLOCK, ObstacleType.MOVING_WALL -> {
            val radius = CornerRadius(12f, 12f)
            // Soft shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f + 5f),
                size = Size(bw, bh),
                cornerRadius = radius
            )
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
                size = Size(bw, bh),
                cornerRadius = radius
            )
            drawRoundRect(
                color = edgeColor,
                topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
                size = Size(bw, bh),
                cornerRadius = radius,
                style = Stroke(width = 2.6f)
            )
            if (obs.type == ObstacleType.MOVING_WALL) {
                // Subtle directional indicator strip
                drawLine(
                    color = theme.dividerColor.copy(alpha = 0.85f),
                    start = Offset(cx - bw * 0.26f, cy),
                    end = Offset(cx + bw * 0.26f, cy),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
        }

        ObstacleType.COLOR_GATE -> {
            val gateColor = if (obs.requiredPolarity == 0) theme.leftOrbColor else theme.rightOrbColor
            val glowColor = if (obs.requiredPolarity == 0) theme.leftOrbGlow else theme.rightOrbGlow
            drawRect(
                color = gateColor.copy(alpha = 0.26f),
                topLeft = Offset(startX, cy - bh * 0.8f),
                size = Size(halfW, bh * 1.6f)
            )
            drawLine(
                color = glowColor,
                start = Offset(startX + 4f, cy),
                end = Offset(startX + halfW - 4f, cy),
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(startX + 10f, cy),
                end = Offset(startX + halfW - 10f, cy),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
            // Center polarity emblem badge
            drawCircle(color = gateColor, radius = 14f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = 6f, center = Offset(cx, cy))
        }

        ObstacleType.SPINNER -> {
            val deg = (obs.angleRad * 180f / PI.toFloat())
            rotate(deg, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = edgeColor,
                    topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2.5f)
                )
                // Glowing tips
                drawCircle(theme.dividerColor, radius = bh * 0.36f, center = Offset(cx - bw * 0.42f, cy))
                drawCircle(theme.dividerColor, radius = bh * 0.36f, center = Offset(cx + bw * 0.42f, cy))
            }
            // Hub rivet
            drawCircle(edgeColor, radius = bh * 0.62f, center = Offset(cx, cy))
            drawCircle(Color.White, radius = bh * 0.24f, center = Offset(cx, cy))
        }

        ObstacleType.LASER_GATE -> {
            val active = obs.isLaserActive(engine.worldTimeSec)
            val warning = obs.isLaserWarning(engine.worldTimeSec)
            val lx1 = cx - bw * 0.5f
            val lx2 = cx + bw * 0.5f
            if (active) {
                drawLine(Color(0xFFFB7185).copy(alpha = 0.4f), Offset(lx1, cy), Offset(lx2, cy), strokeWidth = 18f, cap = StrokeCap.Round)
                drawLine(Color(0xFFFB7185), Offset(lx1, cy), Offset(lx2, cy), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(lx1, cy), Offset(lx2, cy), strokeWidth = 2.2f, cap = StrokeCap.Round)
            } else if (warning) {
                val pulseAlpha = 0.35f + 0.4f * sin(engine.worldTimeSec * 28f)
                drawLine(Color(0xFFFBBF24).copy(alpha = pulseAlpha.coerceIn(0.1f, 0.8f)), Offset(lx1, cy), Offset(lx2, cy), strokeWidth = 4f)
            } else {
                drawLine(Color.White.copy(alpha = 0.14f), Offset(lx1, cy), Offset(lx2, cy), strokeWidth = 2f)
            }
            // Emitter caps
            drawCircle(edgeColor, radius = 9f, center = Offset(lx1, cy))
            drawCircle(edgeColor, radius = 9f, center = Offset(lx2, cy))
            drawCircle(if (active) Color(0xFFFB7185) else Color(0xFF64748B), radius = 4.5f, center = Offset(lx1, cy))
            drawCircle(if (active) Color(0xFFFB7185) else Color(0xFF64748B), radius = 4.5f, center = Offset(lx2, cy))
        }
    }
}

private fun DrawScope.drawPowerUpItem(
    center: Offset,
    radius: Float,
    type: PowerUpType,
    timeSec: Float
) {
    val pulse = 1f + sin(timeSec * 6f) * 0.1f
    val r = radius * pulse
    drawCircle(type.color.copy(alpha = 0.25f), radius = r * 1.55f, center = center)
    drawCircle(type.color.copy(alpha = 0.9f), radius = r, center = center, style = Stroke(width = 4f))
    drawCircle(Color(0xFF0F172A).copy(alpha = 0.72f), radius = r * 0.82f, center = center)

    when (type) {
        PowerUpType.SHIELD -> {
            val path = Path().apply {
                moveTo(center.x, center.y - r * 0.50f)
                lineTo(center.x + r * 0.42f, center.y - r * 0.24f)
                lineTo(center.x + r * 0.30f, center.y + r * 0.30f)
                lineTo(center.x, center.y + r * 0.52f)
                lineTo(center.x - r * 0.30f, center.y + r * 0.30f)
                lineTo(center.x - r * 0.42f, center.y - r * 0.24f)
                close()
            }
            drawPath(path, color = type.color)
        }
        PowerUpType.SLOW_MO -> {
            drawCircle(type.color, radius = r * 0.44f, center = center, style = Stroke(width = 3f))
            drawLine(Color.White, center, Offset(center.x, center.y - r * 0.28f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawLine(Color.White, center, Offset(center.x + r * 0.22f, center.y + r * 0.12f), strokeWidth = 2.8f, cap = StrokeCap.Round)
        }
        PowerUpType.MAGNET -> {
            drawCircle(type.color, radius = r * 0.44f, center = center, style = Stroke(width = 4.2f))
            drawCircle(Color.White, radius = r * 0.18f, center = center)
        }
    }
}

private fun DrawScope.drawOrbTrails(
    engine: GameEngine,
    halfW: Float,
    h: Float,
    style: TrailStyle
) {
    val orbR = engine.orbRadiusNorm * halfW
    for (t in engine.trails) {
        val ratio = (t.life / t.maxLife).coerceIn(0f, 1f)
        val cx = if (t.side == 0) t.x * halfW else halfW + t.x * halfW
        val cy = t.y * h + (1f - ratio) * h * 0.085f
        when (style) {
            TrailStyle.SOFT_GLOW -> {
                drawCircle(
                    color = t.color.copy(alpha = ratio * 0.34f),
                    radius = orbR * (0.28f + ratio * 0.65f),
                    center = Offset(cx, cy)
                )
            }
            TrailStyle.SPARKS -> {
                val jitter = sin(t.life * 45f + t.x * 12f) * orbR * 0.45f
                drawCircle(
                    color = Color(0xFFFBBF24).copy(alpha = ratio * 0.65f),
                    radius = orbR * ratio * 0.36f,
                    center = Offset(cx + jitter, cy)
                )
            }
            TrailStyle.PRISM -> {
                val s = orbR * ratio * 0.72f
                rotate(45f + (1f - ratio) * 90f, pivot = Offset(cx, cy)) {
                    drawRect(
                        color = t.color.copy(alpha = ratio * 0.48f),
                        topLeft = Offset(cx - s * 0.5f, cy - s * 0.5f),
                        size = Size(s, s),
                        style = Stroke(width = 2.6f)
                    )
                }
            }
            TrailStyle.RIBBON -> {
                drawLine(
                    color = t.color.copy(alpha = ratio * 0.52f),
                    start = Offset(cx - orbR * 0.32f, cy),
                    end = Offset(cx - orbR * 0.32f, cy + 16f),
                    strokeWidth = 4f * ratio,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = t.color.copy(alpha = ratio * 0.52f),
                    start = Offset(cx + orbR * 0.32f, cy),
                    end = Offset(cx + orbR * 0.32f, cy + 16f),
                    strokeWidth = 4f * ratio,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

fun DrawScope.drawMirrorOrb(
    center: Offset,
    radius: Float,
    fill: Color,
    glow: Color,
    shape: OrbShape,
    hasShield: Boolean,
    hasMagnet: Boolean,
    timeSec: Float
) {
    // Outer soft halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = 0.55f), Color.Transparent),
            center = center,
            radius = radius * 2.1f
        ),
        radius = radius * 2.1f,
        center = center
    )

    if (hasMagnet) {
        val mRad = radius * (1.42f + 0.14f * sin(timeSec * 10f))
        drawCircle(
            color = Color(0xFFFBBF24).copy(alpha = 0.58f),
            radius = mRad,
            center = center,
            style = Stroke(width = 2.8f)
        )
    }

    if (hasShield) {
        drawCircle(
            color = Color(0xFF3B82F6).copy(alpha = 0.24f),
            radius = radius * 1.56f,
            center = center
        )
        drawCircle(
            color = Color(0xFF60A5FA),
            radius = radius * 1.56f,
            center = center,
            style = Stroke(width = 3.5f)
        )
    }

    when (shape) {
        OrbShape.CIRCLE -> {
            drawCircle(color = fill, radius = radius, center = center)
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = radius * 0.34f,
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f)
            )
        }
        OrbShape.DIAMOND -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radius * 1.15f)
                lineTo(center.x + radius * 1.05f, center.y)
                lineTo(center.x, center.y + radius * 1.15f)
                lineTo(center.x - radius * 1.05f, center.y)
                close()
            }
            drawPath(path, fill)
            drawPath(path, Color.White.copy(alpha = 0.65f), style = Stroke(width = 2.6f))
            drawCircle(Color.White.copy(alpha = 0.85f), radius * 0.24f, center)
        }
        OrbShape.STAR -> {
            val path = buildPolygonStar(center, radius * 1.18f, radius * 0.48f, 4)
            rotate(timeSec * 36f, pivot = center) {
                drawPath(path, fill)
                drawPath(path, Color.White.copy(alpha = 0.72f), style = Stroke(width = 2.2f))
            }
            drawCircle(Color.White, radius * 0.24f, center)
        }
        OrbShape.HEX -> {
            val path = buildRegularPolygon(center, radius * 1.08f, 6)
            drawPath(path, fill)
            drawPath(path, Color.White.copy(alpha = 0.72f), style = Stroke(width = 2.6f))
            drawCircle(Color.White.copy(alpha = 0.82f), radius * 0.26f, center)
        }
    }
}

private fun buildRegularPolygon(center: Offset, radius: Float, sides: Int): Path {
    return Path().apply {
        for (i in 0 until sides) {
            val angle = (2.0 * PI * i / sides) - PI / 2.0
            val px = center.x + (radius * cos(angle)).toFloat()
            val py = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}

private fun buildPolygonStar(center: Offset, outerR: Float, innerR: Float, points: Int): Path {
    return Path().apply {
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (PI * i / points) - PI / 2.0
            val px = center.x + (r * cos(angle)).toFloat()
            val py = center.y + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}
