package com.yatrimitra.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.yatrimitra.app.data.model.Route
import com.yatrimitra.app.data.model.Stop
import com.yatrimitra.app.data.model.Vehicle
import com.yatrimitra.app.ui.theme.CanvasDashedLine
import com.yatrimitra.app.ui.theme.CanvasGridDot
import com.yatrimitra.app.ui.theme.CanvasTargetGlow
import com.yatrimitra.app.ui.theme.CanvasTrailColor
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Enhanced Route Canvas — Premium Map Visualization
 *
 * Renders a full-screen Canvas with:
 * 1. Subtle dot-grid background (Phase D.4)
 * 2. Route paths as colored polylines with glow
 * 3. Stops as pulsing labeled circles (Phase D.1)
 * 4. Vehicle motion trails (Phase D.2)
 * 5. Highlighted destination stop with dashed line (Phase D.3)
 * 6. Animated directional vehicle markers
 * 7. Haptic tap detection for vehicle selection (Phase F.1)
 *
 * All positions are normalized [0..1], mapped to canvas pixels with padding.
 */
@Composable
fun RouteMapCanvas(
    routes: List<Route>,
    vehicles: List<Vehicle>,
    selectedVehicleId: Int?,
    selectedStopId: Int? = null,
    onVehicleTap: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Animated vehicles for smooth rendering (Task 4.7)
    val animatedVehicles = rememberAnimatedVehicles(vehicles)

    // Pulsing animation for next-stop indicator (Phase D.1)
    val infiniteTransition = rememberInfiniteTransition(label = "canvasPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stopPulse"
    )
    val targetGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "targetGlow"
    )

    // Haptic feedback (Phase F.1)
    val haptic = LocalHapticFeedback.current

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(vehicles, selectedVehicleId) {
                detectTapGestures { tapOffset ->
                    // Convert vehicles to pixel coords and find nearest within 50px
                    val padX = size.width * 0.05f
                    val padY = size.height * 0.08f
                    val drawW = size.width - padX * 2
                    val drawH = size.height - padY * 2

                    val tapped = vehicles.minByOrNull { v ->
                        val anim = animatedVehicles[v.id]
                        val vx = padX + (anim?.animX?.value ?: v.currentX) * drawW
                        val vy = padY + (anim?.animY?.value ?: v.currentY) * drawH
                        val dx = vx - tapOffset.x
                        val dy = vy - tapOffset.y
                        sqrt(dx * dx + dy * dy)
                    }

                    if (tapped != null) {
                        val anim = animatedVehicles[tapped.id]
                        val vx = padX + (anim?.animX?.value ?: tapped.currentX) * drawW
                        val vy = padY + (anim?.animY?.value ?: tapped.currentY) * drawH
                        val dist = sqrt(
                            (vx - tapOffset.x) * (vx - tapOffset.x) +
                            (vy - tapOffset.y) * (vy - tapOffset.y)
                        )
                        if (dist < 60f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onVehicleTap(tapped.id)
                        }
                    }
                }
            }
    ) {
        val padX = size.width * 0.05f
        val padY = size.height * 0.08f
        val drawW = size.width - padX * 2
        val drawH = size.height - padY * 2

        // Helper: normalized coords → pixel coords
        fun toPixel(nx: Float, ny: Float): Offset {
            return Offset(padX + nx * drawW, padY + ny * drawH)
        }

        // Resolve selected vehicle's next stop and route
        val selectedVehicle = vehicles.find { it.id == selectedVehicleId }
        val selectedRoute = if (selectedVehicle != null)
            routes.find { it.id == selectedVehicle.routeId } else null
        val nextStopIdx = if (selectedVehicle != null && selectedRoute != null)
            (selectedVehicle.currentStopIndex + 1) % selectedRoute.stops.size else -1

        // ── 0. Dot grid background (Phase D.4) ──────────────
        drawGridBackground(CanvasGridDot)

        // ── 1. Draw route lines ─────────────────────────────
        routes.forEach { route ->
            drawRoutePath(route, ::toPixel)
        }

        // ── 2. Draw stops with labels + pulsing ─────────────
        routes.forEach { route ->
            route.stops.forEachIndexed { index, stop ->
                val isPulsingStop = (selectedRoute?.id == route.id && index == nextStopIdx)
                val isTargetStop = (stop.id == selectedStopId)
                drawStopIndicator(
                    stop, route.color, index, ::toPixel,
                    pulseScale = if (isPulsingStop) pulseScale else 1f,
                    isTarget = isTargetStop,
                    targetGlowAlpha = targetGlowAlpha
                )
            }
        }

        // ── 3. Draw dashed line from vehicle to target (Phase D.3) ──
        if (selectedVehicle != null && selectedStopId != null && selectedRoute != null) {
            val targetStop = selectedRoute.stops.find { it.id == selectedStopId }
            if (targetStop != null) {
                val anim = animatedVehicles[selectedVehicle.id]
                val vx = anim?.animX?.value ?: selectedVehicle.currentX
                val vy = anim?.animY?.value ?: selectedVehicle.currentY
                drawDashedLine(toPixel(vx, vy), toPixel(targetStop.x, targetStop.y))
            }
        }

        // ── 4. Draw vehicle trails (Phase D.2) ──────────────
        vehicles.forEach { vehicle ->
            drawVehicleTrail(vehicle, ::toPixel)
        }

        // ── 5. Draw vehicles using ANIMATED positions ───────
        vehicles.forEach { vehicle ->
            val route = routes.firstOrNull { it.id == vehicle.routeId }
            val isSelected = vehicle.id == selectedVehicleId
            val anim = animatedVehicles[vehicle.id]

            val displayX = anim?.animX?.value ?: vehicle.currentX
            val displayY = anim?.animY?.value ?: vehicle.currentY
            val displayVehicle = vehicle.copy(currentX = displayX, currentY = displayY)

            drawVehicleMarker(displayVehicle, route, isSelected, ::toPixel)
        }
    }
}

// ══════════════════════════════════════════════════════════════════
// ── Private Drawing Functions ────────────────────────────────────
// ══════════════════════════════════════════════════════════════════

/**
 * Phase D.4 — Draws a subtle dot grid for a "technical map" feel.
 */
private fun DrawScope.drawGridBackground(dotColor: Color) {
    val spacing = 28f
    var x = 0f
    while (x < size.width) {
        var y = 0f
        while (y < size.height) {
            drawCircle(color = dotColor, radius = 1f, center = Offset(x, y))
            y += spacing
        }
        x += spacing
    }
}

/**
 * Draws a route as a colored polyline connecting all stops.
 */
private fun DrawScope.drawRoutePath(
    route: Route,
    toPixel: (Float, Float) -> Offset
) {
    if (route.stops.size < 2) return

    val path = Path().apply {
        val first = toPixel(route.stops[0].x, route.stops[0].y)
        moveTo(first.x, first.y)
        for (i in 1 until route.stops.size) {
            val p = toPixel(route.stops[i].x, route.stops[i].y)
            lineTo(p.x, p.y)
        }
    }

    // Glow/shadow line (wider, semi-transparent)
    drawPath(
        path = path,
        color = route.color.copy(alpha = 0.12f),
        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Main route line
    drawPath(
        path = path,
        color = route.color.copy(alpha = 0.7f),
        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Phase D.1 + D.3 — Draws a stop as a circle with label.
 * Supports pulsing (next stop) and target highlighting (destination stop).
 */
private fun DrawScope.drawStopIndicator(
    stop: Stop,
    routeColor: Color,
    index: Int,
    toPixel: (Float, Float) -> Offset,
    pulseScale: Float = 1f,
    isTarget: Boolean = false,
    targetGlowAlpha: Float = 0.5f
) {
    val center = toPixel(stop.x, stop.y)

    // Target destination glow (Phase D.3)
    if (isTarget) {
        drawCircle(
            color = CanvasTargetGlow.copy(alpha = targetGlowAlpha * 0.3f),
            radius = 28f,
            center = center
        )
        drawCircle(
            color = CanvasTargetGlow.copy(alpha = targetGlowAlpha * 0.5f),
            radius = 18f,
            center = center
        )
        // Target ring
        drawCircle(
            color = CanvasTargetGlow,
            radius = 14f,
            center = center,
            style = Stroke(width = 2f)
        )
    }

    // Pulsing outer ring (next stop for selected vehicle)
    drawCircle(
        color = routeColor.copy(alpha = 0.25f / pulseScale),
        radius = 12f * pulseScale,
        center = center
    )

    // Inner dot
    drawCircle(color = Color.White, radius = 6f, center = center)
    drawCircle(
        color = if (isTarget) CanvasTargetGlow else routeColor,
        radius = 4f,
        center = center
    )

    // Text label
    val labelPaint = Paint().apply {
        color = Color.White.copy(alpha = 0.8f).toArgb()
        textSize = 26f
        isAntiAlias = true
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }

    // Alternate label position (above/below) to reduce overlap
    val labelY = if (index % 2 == 0) center.y - 20f else center.y + 36f
    val labelX = center.x - (labelPaint.measureText(stop.name) / 2f)

    drawContext.canvas.nativeCanvas.drawText(
        stop.name, labelX, labelY, labelPaint
    )
}

/**
 * Phase D.2 — Draws a fading motion trail behind a vehicle.
 */
private fun DrawScope.drawVehicleTrail(
    vehicle: Vehicle,
    toPixel: (Float, Float) -> Offset
) {
    if (vehicle.trail.isEmpty()) return

    vehicle.trail.forEachIndexed { i, (tx, ty) ->
        val alpha = 0.25f * (1f - i.toFloat() / vehicle.trail.size)
        val radius = 4f * (1f - i.toFloat() / vehicle.trail.size)
        if (alpha > 0.01f && radius > 0.5f) {
            drawCircle(
                color = CanvasTrailColor.copy(alpha = alpha),
                radius = radius,
                center = toPixel(tx, ty)
            )
        }
    }
}

/**
 * Phase D.3 — Draws a dashed line from vehicle to target stop.
 */
private fun DrawScope.drawDashedLine(from: Offset, to: Offset) {
    drawLine(
        color = CanvasDashedLine,
        start = from,
        end = to,
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
    )
}

/**
 * Draws a vehicle as a directional triangle/arrow marker.
 * Selected vehicles get a larger, highlighted marker with glow.
 */
private fun DrawScope.drawVehicleMarker(
    vehicle: Vehicle,
    route: Route?,
    isSelected: Boolean,
    toPixel: (Float, Float) -> Offset
) {
    val pos = toPixel(vehicle.currentX, vehicle.currentY)
    val markerSize = if (isSelected) 20f else 14f

    // Calculate heading angle toward next stop
    val headingDeg = if (route != null && route.stops.size >= 2) {
        val nextIdx = (vehicle.currentStopIndex + 1) % route.stops.size
        val next = route.stops[nextIdx]
        val nextPos = toPixel(next.x, next.y)
        val angle = atan2(
            (nextPos.y - pos.y).toDouble(),
            (nextPos.x - pos.x).toDouble()
        )
        Math.toDegrees(angle).toFloat()
    } else {
        0f
    }

    // Selection glow ring (enhanced)
    if (isSelected) {
        drawCircle(
            color = Color.Yellow.copy(alpha = 0.15f),
            radius = markerSize + 16f,
            center = pos
        )
        drawCircle(
            color = Color.Yellow.copy(alpha = 0.25f),
            radius = markerSize + 10f,
            center = pos
        )
        drawCircle(
            color = Color.Yellow.copy(alpha = 0.4f),
            radius = markerSize + 5f,
            center = pos
        )
    }

    // Directional arrow
    rotate(degrees = headingDeg, pivot = pos) {
        val arrowPath = Path().apply {
            moveTo(pos.x + markerSize, pos.y)
            lineTo(pos.x - markerSize * 0.7f, pos.y - markerSize * 0.6f)
            lineTo(pos.x - markerSize * 0.3f, pos.y)
            lineTo(pos.x - markerSize * 0.7f, pos.y + markerSize * 0.6f)
            close()
        }

        // Arrow shadow
        drawPath(path = arrowPath, color = Color.Black.copy(alpha = 0.3f))

        // Arrow fill
        val fillColor = if (isSelected) Color.Yellow else Color(0xFFFFD54F)
        drawPath(path = arrowPath, color = fillColor)
    }
}
