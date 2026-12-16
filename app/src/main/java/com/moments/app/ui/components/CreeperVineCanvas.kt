package com.moments.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Draw-phase-only creeper vine segment:
 * - Reads [progressProvider] and [pulseScaleProvider] inside Canvas { ... } so scrolling never
 *   triggers Compose recomposition or layout passes.
 * - Reuses remembered Path/PathMeasure instances to avoid per-frame allocations.
 */
@Composable
fun CreeperVineSegment(
    photoOnRight: Boolean,
    progressProvider: () -> Float,
    pulseScaleProvider: () -> Float,
    vineColor: Color,
    leafColor: Color,
    budColor: Color,
    bgColor: Color,
    isLast: Boolean,
    modifier: Modifier = Modifier
) {
    val vinePath = remember { Path() }
    val grownPath = remember { Path() }
    val branchPath = remember { Path() }
    val leafPath = remember { Path() }
    val measure = remember { PathMeasure() }
    val guideStyle = remember {
        Stroke(
            width = 3.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
        )
    }
    val activeStyle = remember { Stroke(width = 5.5f, cap = StrokeCap.Round) }
    val branchStyle = remember { Stroke(width = 4f, cap = StrokeCap.Round) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val clampedProgress = progressProvider().coerceIn(0f, 1f)
        val centerX = w / 2f
        val sway = w * 0.24f

        val dir = if (photoOnRight) 1f else -1f
        val nodeX = centerX + dir * sway
        val nodeY = h * 0.5f

        vinePath.reset()
        vinePath.moveTo(centerX, 0f)
        vinePath.cubicTo(centerX, h * 0.25f, nodeX, h * 0.25f, nodeX, nodeY)
        vinePath.cubicTo(nodeX, h * 0.75f, centerX, h * 0.75f, centerX, h)

        // 1. Faint dashed pencil guide track
        drawPath(
            path = vinePath,
            color = vineColor.copy(alpha = 0.22f),
            style = guideStyle
        )

        // 2. Live scroll-grown active vine stem
        measure.setPath(vinePath, false)
        val totalLen = measure.length
        if (clampedProgress > 0.005f && totalLen > 0f) {
            grownPath.reset()
            measure.getSegment(0f, totalLen * clampedProgress, grownPath, true)
            drawPath(
                path = grownPath,
                color = vineColor,
                style = activeStyle
            )
        }

        // 3. Branch petiole, leaf & node bud bloom once the vine reaches the midpoint
        if (clampedProgress >= 0.45f) {
            val branchReach = w * 0.46f
            val branchEndX = nodeX + dir * branchReach
            val branchEndY = nodeY - 5f

            branchPath.reset()
            branchPath.moveTo(nodeX, nodeY)
            branchPath.quadraticTo(
                nodeX + dir * (branchReach * 0.5f), nodeY + 10f,
                branchEndX, branchEndY
            )
            drawPath(
                path = branchPath,
                color = vineColor.copy(alpha = 0.88f),
                style = branchStyle
            )

            val leafBaseX = nodeX + dir * (branchReach * 0.42f)
            val leafBaseY = nodeY + 3f
            val leafTipX = leafBaseX + dir * 18f
            val leafTipY = leafBaseY - 20f

            leafPath.reset()
            leafPath.moveTo(leafBaseX, leafBaseY)
            leafPath.quadraticTo(leafBaseX + dir * 3f, leafBaseY - 18f, leafTipX, leafTipY)
            leafPath.quadraticTo(leafBaseX + dir * 20f, leafBaseY - 6f, leafBaseX, leafBaseY)
            leafPath.close()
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
                radius = 13f * pulseScaleProvider(),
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
