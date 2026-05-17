package com.yatrimitra.app.simulation

import com.yatrimitra.app.data.model.Route
import com.yatrimitra.app.data.model.Stop
import com.yatrimitra.app.data.model.Vehicle
import kotlin.math.sqrt

/**
 * Core simulation engine for vehicle movement along routes.
 *
 * This class is a **pure computation engine** — no coroutines, no UI,
 * no Android dependencies. It takes the current state and produces
 * the next state for a given time delta.
 *
 * ## How It Works
 *
 * Each tick (typically 16ms):
 * 1. For each vehicle, compute distance traveled: `speed × dt × timeMultiplier`
 * 2. Convert distance to progress fraction on current segment
 * 3. If progress >= 1.0: snap to next stop, pick new speed, reset segment
 * 4. Otherwise: interpolate position between current and next stop
 *
 * ## Coordinate System
 *
 * All positions are normalized [0..1]. The canvas maps these to pixel
 * coordinates. Distances are computed in normalized space then scaled
 * to km using [SimulationConfig.routeScaleKm].
 */
class SimulationEngine(
    private val config: SimulationConfig = SimulationConfig()
) {

    // ── Vehicle Movement ─────────────────────────────────────────────

    /**
     * Advances all vehicles by [dtMs] milliseconds.
     *
     * @param vehicles Current vehicle states
     * @param routes Available routes
     * @param dtMs Time delta in milliseconds
     * @param elapsedMs Total elapsed simulation time (for speed update scheduling)
     * @return Updated list of vehicles with new positions
     */
    fun advanceAll(
        vehicles: List<Vehicle>,
        routes: List<Route>,
        dtMs: Long,
        elapsedMs: Long
    ): List<Vehicle> {
        return vehicles.map { vehicle ->
            advanceOne(vehicle, routes, dtMs, elapsedMs)
        }
    }

    /**
     * Advances a single vehicle by [dtMs] milliseconds.
     *
     * ### Movement Math
     *
     * ```
     * distanceThisTick = speed(km/h) × dt(ms) × timeMultiplier / 3,600,000
     *
     * segmentDistKm = euclidean(stopA, stopB) × routeScaleKm
     *
     * progress = distanceCovered / segmentDistKm   ∈ [0, 1]
     *
     * position = lerp(stopA, stopB, progress)
     * ```
     */
    private fun advanceOne(
        vehicle: Vehicle,
        routes: List<Route>,
        dtMs: Long,
        elapsedMs: Long
    ): Vehicle {
        if (!vehicle.isMoving) return vehicle

        val route = routes.firstOrNull { it.id == vehicle.routeId } ?: return vehicle
        val stops = route.stops
        if (stops.size < 2) return vehicle

        val currentStop = stops[vehicle.currentStopIndex]
        val nextIndex = (vehicle.currentStopIndex + 1) % stops.size
        val nextStop = stops[nextIndex]

        // Distance in km traveled this tick (with time multiplier for demo speed)
        val distThisTickKm = vehicle.speed * (dtMs / 3_600_000f) * config.timeMultiplier

        // Cumulative distance on current segment
        val newDistCovered = vehicle.distanceCovered + distThisTickKm

        // Segment length in km
        val segDistKm = segmentDistanceKm(currentStop, nextStop)

        // Progress as fraction [0..1]
        val progress = if (segDistKm > 0f) (newDistCovered / segDistKm) else 1f

        // ── Trail: push current position, keep last N entries (Phase D.2) ──
        val maxTrailSize = 8
        val updatedTrail = (listOf(Pair(vehicle.currentX, vehicle.currentY)) + vehicle.trail)
            .take(maxTrailSize)

        return if (progress >= 1f) {
            // ── Arrived at next stop ─────────────────────────
            // Possibly randomize speed at stop transitions
            val newSpeed = if (shouldUpdateSpeed(elapsedMs)) {
                generateSpeed()
            } else {
                vehicle.speed
            }

            vehicle.copy(
                currentStopIndex = nextIndex,
                distanceCovered = 0f,
                currentX = nextStop.x,
                currentY = nextStop.y,
                speed = newSpeed,
                trail = updatedTrail
            )
        } else {
            // ── In transit: interpolate position ─────────────
            val (nx, ny) = interpolate(currentStop, nextStop, progress)

            // Optionally update speed mid-segment
            val newSpeed = if (shouldUpdateSpeed(elapsedMs)) {
                generateSpeed()
            } else {
                vehicle.speed
            }

            vehicle.copy(
                currentX = nx,
                currentY = ny,
                distanceCovered = newDistCovered,
                speed = newSpeed,
                trail = updatedTrail
            )
        }
    }

    // ── Speed Generation ─────────────────────────────────────────────

    /**
     * Generates a random realistic speed in km/h.
     *
     * ```
     * speed = clamp(baseSpeed + random(±variance), min, max)
     * ```
     */
    fun generateSpeed(): Float {
        val variance = (-config.speedVariance..config.speedVariance).random().toFloat()
        return (config.baseSpeedKmh + variance).coerceIn(config.minSpeedKmh, config.maxSpeedKmh)
    }

    /**
     * Determines if speed should be updated this tick.
     * Returns true approximately every [SimulationConfig.speedUpdateIntervalMs].
     */
    private fun shouldUpdateSpeed(elapsedMs: Long): Boolean {
        return elapsedMs % config.speedUpdateIntervalMs < config.tickMs
    }

    // ── ETA Calculation ──────────────────────────────────────────────

    /**
     * Calculates estimated time of arrival in minutes.
     *
     * ### Formula
     *
     * ```
     * remainingDist = (currentSegmentLength - distCovered) + Σ(future segments)
     * ETA = remainingDist / currentSpeed × 60   [minutes]
     * ```
     *
     * @param vehicle The vehicle to calculate ETA for
     * @param targetStopIndex Destination stop index on the route
     * @param route The route the vehicle is on
     * @return ETA in minutes, or 0 if speed is zero
     */
    fun calculateEta(vehicle: Vehicle, targetStopIndex: Int, route: Route): Float {
        val distKm = remainingDistanceKm(vehicle, targetStopIndex, route)
        return if (vehicle.speed > 0f) (distKm / vehicle.speed) * 60f else 0f
    }

    /**
     * Calculates remaining route distance in km from vehicle's current
     * position to [targetStopIndex], traveling forward along the route.
     *
     * Handles circular routes (wraps around from last stop to first).
     */
    fun remainingDistanceKm(
        vehicle: Vehicle,
        targetStopIndex: Int,
        route: Route
    ): Float {
        val stops = route.stops
        if (stops.isEmpty()) return 0f

        var distKm = 0f

        // Remaining distance on current segment
        val from = stops[vehicle.currentStopIndex]
        val toIdx = (vehicle.currentStopIndex + 1) % stops.size
        val to = stops[toIdx]
        val currentSegKm = segmentDistanceKm(from, to)
        distKm += (currentSegKm - vehicle.distanceCovered).coerceAtLeast(0f)

        // Sum subsequent full segments until we reach the target
        var idx = toIdx
        var safety = stops.size  // prevent infinite loop on bad input
        while (idx != targetStopIndex && safety-- > 0) {
            val nextIdx = (idx + 1) % stops.size
            distKm += segmentDistanceKm(stops[idx], stops[nextIdx])
            idx = nextIdx
        }

        return distKm
    }

    // ── Geometry Helpers ─────────────────────────────────────────────

    /**
     * Euclidean distance between two stops in normalized space,
     * scaled to kilometers.
     */
    fun segmentDistanceKm(from: Stop, to: Stop): Float {
        return segmentDistanceNorm(from, to) * config.routeScaleKm
    }

    /**
     * Euclidean distance in normalized [0..1] coordinate space.
     */
    fun segmentDistanceNorm(from: Stop, to: Stop): Float {
        val dx = to.x - from.x
        val dy = to.y - from.y
        return sqrt(dx * dx + dy * dy)
    }

    /**
     * Linear interpolation between two stops.
     *
     * @param from Starting stop
     * @param to Ending stop
     * @param t Progress fraction, clamped to [0..1]
     * @return (x, y) coordinates at progress t
     */
    fun interpolate(from: Stop, to: Stop, t: Float): Pair<Float, Float> {
        val ct = t.coerceIn(0f, 1f)
        return Pair(
            from.x + ct * (to.x - from.x),
            from.y + ct * (to.y - from.y)
        )
    }

    // ── Statistics ───────────────────────────────────────────────────

    /**
     * Calculates average speed across all vehicles.
     */
    fun averageSpeed(vehicles: List<Vehicle>): Float {
        if (vehicles.isEmpty()) return 0f
        return vehicles.map { it.speed }.average().toFloat()
    }

    /**
     * Calculates total distance covered by all vehicles combined.
     */
    fun totalDistanceCovered(vehicles: List<Vehicle>): Float {
        return vehicles.sumOf { it.distanceCovered.toDouble() }.toFloat()
    }
}
