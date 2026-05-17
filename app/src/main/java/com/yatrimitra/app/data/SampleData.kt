package com.yatrimitra.app.data

import com.yatrimitra.app.data.model.Route
import com.yatrimitra.app.data.model.Stop
import com.yatrimitra.app.data.model.Vehicle
import com.yatrimitra.app.ui.theme.RouteAmber
import com.yatrimitra.app.ui.theme.RouteCyan
import com.yatrimitra.app.ui.theme.RouteGreen
import kotlin.math.sqrt

/**
 * Provides hardcoded sample data for the MVP simulation.
 *
 * All stop coordinates are normalized to [0..1] range.
 * In a production app, this would be replaced by an API or local database.
 */
object SampleData {

    // ── Routes ───────────────────────────────────────────────────────

    val greenLine = Route(
        id = 1,
        name = "Green Line",
        stops = listOf(
            Stop(1, "Central Station", 0.08f, 0.50f),
            Stop(2, "Market Square",   0.25f, 0.30f),
            Stop(3, "University",      0.42f, 0.18f),
            Stop(4, "Tech Park",       0.60f, 0.30f),
            Stop(5, "Airport",         0.78f, 0.22f),
            Stop(6, "Satellite Town",  0.92f, 0.40f)
        ),
        color = RouteGreen
    )

    val blueLine = Route(
        id = 2,
        name = "Blue Line",
        stops = listOf(
            Stop(7,  "Harbor",       0.08f, 0.82f),
            Stop(8,  "City Hall",    0.28f, 0.68f),
            Stop(9,  "Museum",       0.45f, 0.75f),
            Stop(10, "Stadium",      0.62f, 0.65f),
            Stop(11, "Shopping Mall", 0.80f, 0.78f),
            Stop(12, "Beach Road",   0.92f, 0.85f)
        ),
        color = RouteCyan
    )

    val amberLine = Route(
        id = 3,
        name = "Amber Line",
        stops = listOf(
            Stop(13, "Old Town",       0.10f, 0.55f),
            Stop(14, "Hospital",       0.30f, 0.48f),
            Stop(15, "Railway Station", 0.50f, 0.50f),
            Stop(16, "IT Corridor",    0.70f, 0.48f),
            Stop(17, "Ring Road",      0.90f, 0.55f)
        ),
        color = RouteAmber
    )

    /** All routes available in the simulation */
    val routes: List<Route> = listOf(greenLine, blueLine, amberLine)

    // ── Initial Vehicles ─────────────────────────────────────────────

    /**
     * Creates the initial set of vehicles, one per route,
     * positioned at the first stop of each route.
     */
    fun createInitialVehicles(): List<Vehicle> {
        return listOf(
            Vehicle(
                id = 1,
                routeId = greenLine.id,
                currentX = greenLine.stops.first().x,
                currentY = greenLine.stops.first().y,
                speed = generateSpeed(),
                currentStopIndex = 0
            ),
            Vehicle(
                id = 2,
                routeId = blueLine.id,
                currentX = blueLine.stops.first().x,
                currentY = blueLine.stops.first().y,
                speed = generateSpeed(),
                currentStopIndex = 0
            ),
            Vehicle(
                id = 3,
                routeId = amberLine.id,
                currentX = amberLine.stops.first().x,
                currentY = amberLine.stops.first().y,
                speed = generateSpeed(),
                currentStopIndex = 0
            )
        )
    }

    // ── Utility Functions ────────────────────────────────────────────

    /**
     * Generates a random realistic speed in km/h.
     * Base speed: 35 km/h with ±15 variance, clamped to [15, 60].
     */
    fun generateSpeed(): Float {
        val base = 35f
        val variance = (-15..15).random().toFloat()
        return (base + variance).coerceIn(15f, 60f)
    }

    /**
     * Calculates the Euclidean distance between two stops
     * in normalized coordinate space.
     *
     * To convert to "real-world" km, multiply by [ROUTE_SCALE_KM].
     */
    fun segmentDistance(from: Stop, to: Stop): Float {
        val dx = to.x - from.x
        val dy = to.y - from.y
        return sqrt(dx * dx + dy * dy)
    }

    /**
     * Linearly interpolates between two stops.
     *
     * @param from Starting stop
     * @param to Ending stop
     * @param t Progress fraction [0..1]
     * @return Pair of (x, y) coordinates at progress t
     */
    fun interpolate(from: Stop, to: Stop, t: Float): Pair<Float, Float> {
        val clampedT = t.coerceIn(0f, 1f)
        return Pair(
            from.x + clampedT * (to.x - from.x),
            from.y + clampedT * (to.y - from.y)
        )
    }

    /**
     * Scale factor to convert normalized distance to km.
     * A full diagonal (√2 ≈ 1.414) maps to approximately 15 km.
     */
    const val ROUTE_SCALE_KM = 10.6f

    /**
     * Calculates the total route length in km.
     */
    fun routeLengthKm(route: Route): Float {
        var total = 0f
        for (i in 0 until route.stops.size - 1) {
            total += segmentDistance(route.stops[i], route.stops[i + 1])
        }
        return total * ROUTE_SCALE_KM
    }
}
