package com.moments.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Draws a compact organic S-curve creeper vine segment matching the row height,
 * growing live with [segmentProgress] (0f..1f) and placing the pulsing seed bud at the tip.
 */
@Composable
fun CreeperVineSegment(
    photoOnRight: Boolean,
    segmentProgress: Float,
    vineColor: Color,
    leafColor: Color,
    budColor: Color,
    bgColor: Color,
    isLast: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedProgress = segmentProgress.coerceIn(0f, 1f)
    val pulseTransition = rememberInfiniteTransition(label = "budPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "budScale"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val centerX = w / 2f
        val sway = w * 0.24f

        val dir = if (photoOnRight) 1f else -1f
        val nodeX = centerX + dir * sway
        val nodeY = h * 0.5f

        val vinePath = Path().apply {
            moveTo(centerX, 0f)
            cubicTo(centerX, h * 0.25f, nodeX, h * 0.25f, nodeX, nodeY)
            cubicTo(nodeX, h * 0.75f, centerX, h * 0.75f, centerX, h)
        }

        // 1. Faint dashed pencil guide track
        drawPath(
            path = vinePath,
            color = vineColor.copy(alpha = 0.22f),
            style = Stroke(
                width = 3.5f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
            )
        )

        // 2. Live scroll-grown active vine stem
        val measure = PathMeasure().apply { setPath(vinePath, false) }
        val totalLen = measure.length
        if (clampedProgress > 0.005f && totalLen > 0f) {
            val grownPath = Path()
            measure.getSegment(0f, totalLen * clampedProgress, grownPath, true)
            drawPath(
                path = grownPath,
                color = vineColor,
                style = Stroke(width = 5.5f, cap = StrokeCap.Round)
            )
        }

        // 3. Branch petiole, leaf & node bud bloom once the vine reaches the midpoint
        if (clampedProgress >= 0.45f) {
            val branchReach = w * 0.46f
            val branchEndX = nodeX + dir * branchReach
            val branchEndY = nodeY - 5f
            val branchPath = Path().apply {
                moveTo(nodeX, nodeY)
                quadraticTo(
                    nodeX + dir * (branchReach * 0.5f), nodeY + 10f,
                    branchEndX, branchEndY
                )
            }
            drawPath(
                path = branchPath,
                color = vineColor.copy(alpha = 0.88f),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )

            val leafBaseX = nodeX + dir * (branchReach * 0.42f)
            val leafBaseY = nodeY + 3f
            val leafTipX = leafBaseX + dir * 18f
            val leafTipY = leafBaseY - 20f
            val leafPath = Path().apply {
                moveTo(leafBaseX, leafBaseY)
                quadraticTo(leafBaseX + dir * 3f, leafBaseY - 18f, leafTipX, leafTipY)
                quadraticTo(leafBaseX + dir * 20f, leafBaseY - 6f, leafBaseX, leafBaseY)
                close()
            }
            drawPath(path = leafPath, color = leafColor.copy(alpha = 0.88f))

            drawCircle(color = bgColor, radius = 7.5f, center = Offset(nodeX, nodeY))
            drawCircle(color = budColor, radius = 5f, center = Offset(nodeX, nodeY))
        }

        // 4. Pulsing growing tip seed bud traveling along the vine
        val isActiveTip = (clampedProgress > 0.01f && clampedProgress < 0.99f) || (isLast && clampedProgress >= 0.99f)
        if (isActiveTip && totalLen > 0f) {
            val tip = measure.getPosition(totalLen * clampedProgress)
            drawCircle(
                color = budColor.copy(alpha = 0.28f),
                radius = 13f * pulseScale,
                center = tip
            )
            drawCircle(
                color = budColor,
                radius = 6.5f,
                center = tip
            )
        }
    }
}
