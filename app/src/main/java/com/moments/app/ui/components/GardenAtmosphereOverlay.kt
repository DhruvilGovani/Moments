package com.moments.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(
    val xFrac: Float,
    val yFrac: Float,
    val speedX: Float,
    val speedY: Float,
    val phase: Float,
    val sizeDp: Float,
    val isAccent: Boolean
)

/**
 * Single draw-phase-only GPU particle overlay:
 * - Night Garden (dark mode): drifting warm golden fireflies with soft bioluminescent glow.
 * - Archival Paper (light mode): floating morning sunlight motes & tiny drifting petals.
 */
@Composable
fun GardenAtmosphereOverlay(
    isNightGarden: Boolean,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        List(18) { i ->
            val seed = (i + 1) * 1.6180339f
            AmbientParticle(
                xFrac = ((seed * 37.3f) % 1f),
                yFrac = ((seed * 71.9f) % 1f),
                speedX = (if (i % 2 == 0) 1f else -1f) * (0.04f + (i % 4) * 0.015f),
                speedY = 0.05f + (i % 5) * 0.018f,
                phase = seed * 6.28f,
                sizeDp = 2.5f + (i % 4) * 1.1f,
                isAccent = i % 3 == 0
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "gardenAtmosphere")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientTime"
    )

    val petalPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (isNightGarden) {
            val fireflyCore = Color(0xFFFFE59E)
            val fireflyGlow = Color(0xFFD8B878)

            particles.forEach { p ->
                val px = ((p.xFrac + sin(time * 2f + p.phase) * p.speedX + 1f) % 1f) * w
                val py = ((p.yFrac + cos(time * 2f + p.phase) * p.speedY + 1f) % 1f) * h
                val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin(time * 4f + p.phase))
                val r = p.sizeDp.dp.toPx()

                // Soft outer aura
                drawCircle(
                    color = fireflyGlow.copy(alpha = 0.14f * pulse),
                    radius = r * 4.2f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = fireflyGlow.copy(alpha = 0.32f * pulse),
                    radius = r * 2.1f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = fireflyCore.copy(alpha = 0.88f * pulse),
                    radius = r * 0.8f,
                    center = Offset(px, py)
                )
            }
        } else {
            val dustColor = Color(0xFFD8B878)
            val petalColor = Color(0xFF5C7A67)
            val warmPetal = Color(0xFFC86D51)
            val drift = time / (2f * PI.toFloat())

            particles.forEachIndexed { idx, p ->
                // Integer cycle multipliers ensure seamless wrap when drift resets 1f -> 0f
                val swayX = sin(time * 2f + p.phase) * 0.035f
                val px = ((p.xFrac + swayX + 1f) % 1f) * w
                val py = ((p.yFrac + drift) % 1f) * h
                val r = p.sizeDp.dp.toPx()

                if (p.isAccent) {
                    val spinDir = if (idx % 2 == 0) 1f else -1f
                    val angle = (drift * 360f * spinDir + idx * 45f) % 360f
                    petalPath.reset()
                    petalPath.moveTo(px, py)
                    petalPath.quadraticTo(px + r * 1.4f, py - r * 1.2f, px + r * 2.6f, py)
                    petalPath.quadraticTo(px + r * 1.4f, py + r * 1.2f, px, py)
                    petalPath.close()
                    rotate(degrees = angle, pivot = Offset(px, py)) {
                        drawPath(
                            path = petalPath,
                            color = (if (idx % 2 == 0) petalColor else warmPetal).copy(alpha = 0.18f)
                        )
                    }
                } else {
                    drawCircle(
                        color = dustColor.copy(alpha = 0.22f),
                        radius = r * 1.1f,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

/**
 * Springy jellyish press-scale modifier using graphicsLayer (zero relayout).
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.bounceClick(
    pressedScale: Float = 0.94f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onLongClick = onLongClick,
            onClick = onClick
        )
}
