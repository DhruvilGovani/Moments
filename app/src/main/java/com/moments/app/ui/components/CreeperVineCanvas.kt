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
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.atan2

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
    val tipBudPath = remember { Path() }
    val tipLeftLeaf = remember { Path() }
    val tipRightLeaf = remember { Path() }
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

        // 4. Sprouting twin-leaf bud traveling along the vine tangent
        val isActiveTip = (clampedProgress > 0.01f && clampedProgress < 0.99f) || (isLast && clampedProgress >= 0.99f)
        if (isActiveTip && totalLen > 0f) {
            val dist = totalLen * clampedProgress
            val tip = measure.getPosition(dist)
            if (tip != Offset.Unspecified) {
                val tangent = measure.getTangent(dist)
                // Rotate so local +Y points forward along the vine growth direction
                val angleDeg = if (tangent != Offset.Unspecified && (tangent.x != 0f || tangent.y != 0f)) {
                    (atan2(tangent.y, tangent.x) * (180f / PI.toFloat())) - 90f
                } else {
                    0f
                }
                val pulse = pulseScaleProvider()

                // Soft pulsing botanical aura around the sprouting tip
                drawCircle(
                    color = budColor.copy(alpha = 0.22f),
                    radius = 15.5f * pulse,
                    center = tip
                )
                drawCircle(
                    color = bgColor.copy(alpha = 0.92f),
                    radius = 8.5f,
                    center = tip
                )

                rotate(degrees = angleDeg, pivot = tip) {
                    val tx = tip.x
                    val ty = tip.y
                    val spread = 0.92f + (pulse - 0.85f) * 0.35f

                    // Left unfurling mini-leaf
                    tipLeftLeaf.reset()
                    tipLeftLeaf.moveTo(tx, ty - 2f)
                    tipLeftLeaf.quadraticTo(tx - 14f * spread, ty - 5f, tx - 13f * spread, ty + 8f)
                    tipLeftLeaf.quadraticTo(tx - 5f * spread, ty + 5f, tx, ty - 2f)
                    tipLeftLeaf.close()
                    drawPath(path = tipLeftLeaf, color = leafColor)

                    // Right unfurling mini-leaf
                    tipRightLeaf.reset()
                    tipRightLeaf.moveTo(tx, ty - 2f)
                    tipRightLeaf.quadraticTo(tx + 14f * spread, ty - 5f, tx + 13f * spread, ty + 8f)
                    tipRightLeaf.quadraticTo(tx + 5f * spread, ty + 5f, tx, ty - 2f)
                    tipRightLeaf.close()
                    drawPath(path = tipRightLeaf, color = leafColor)

                    // Tapered seed bud core pointing down the stem
                    tipBudPath.reset()
                    tipBudPath.moveTo(tx, ty + 9.5f)
                    tipBudPath.quadraticTo(tx - 6.5f, ty + 1.5f, tx, ty - 5.5f)
                    tipBudPath.quadraticTo(tx + 6.5f, ty + 1.5f, tx, ty + 9.5f)
                    tipBudPath.close()
                    drawPath(path = tipBudPath, color = budColor)

                    // Warm inner sheen
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = 1.9f,
                        center = Offset(tx - 1.2f, ty + 0.5f)
                    )
                }
            }
        }
    }
}

/**
 * Resting botanical seed anchor matching the traveling twin-leaf bud at the start of the vine.
 */
@Composable
fun VineSeedAnchor(
    budColor: Color,
    leafColor: Color,
    modifier: Modifier = Modifier
) {
    val seedPath = remember { Path() }
    val leftLeaf = remember { Path() }
    val rightLeaf = remember { Path() }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val s = size.minDimension / 24f

        // Tiny resting side leaves curving upward like a sprout emerging from soil
        leftLeaf.reset()
        leftLeaf.moveTo(cx, cy + 1f * s)
        leftLeaf.quadraticTo(cx - 10f * s, cy - 2f * s, cx - 9f * s, cy - 9f * s)
        leftLeaf.quadraticTo(cx - 3f * s, cy - 6f * s, cx, cy + 1f * s)
        leftLeaf.close()
        drawPath(path = leftLeaf, color = leafColor.copy(alpha = 0.9f))

        rightLeaf.reset()
        rightLeaf.moveTo(cx, cy + 1f * s)
        rightLeaf.quadraticTo(cx + 10f * s, cy - 2f * s, cx + 9f * s, cy - 9f * s)
        rightLeaf.quadraticTo(cx + 3f * s, cy - 6f * s, cx, cy + 1f * s)
        rightLeaf.close()
        drawPath(path = rightLeaf, color = leafColor.copy(alpha = 0.9f))

        // Tapered seed pointing down toward the vine stem
        seedPath.reset()
        seedPath.moveTo(cx, cy + 9f * s)
        seedPath.quadraticTo(cx - 5.5f * s, cy + 2f * s, cx, cy - 4f * s)
        seedPath.quadraticTo(cx + 5.5f * s, cy + 2f * s, cx, cy + 9f * s)
        seedPath.close()
        drawPath(path = seedPath, color = budColor)

        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = 1.5f * s,
            center = Offset(cx - 1f * s, cy + 1.5f * s)
        )
    }
}
