package com.yatrimitra.app

import com.yatrimitra.app.data.SampleData
import com.yatrimitra.app.data.model.SimulationState
import com.yatrimitra.app.data.model.Stop
import com.yatrimitra.app.data.model.Vehicle
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for the Yatri-Mitra data layer.
 *
 * Validates:
 * - Model creation and defaults
 * - Sample data integrity (routes, stops, vehicles)
 * - Speed generation bounds
 * - Distance calculations
 * - Interpolation accuracy
 * - SimulationState defaults and copy behavior
 *
 * Run with: ./gradlew test
 */
class DataValidationTest {

    // ─────────────────────────────────────────────────────────────────
    // 1. Route Data Integrity
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `routes list contains exactly 3 routes`() {
        assertEquals(3, SampleData.routes.size)
    }

    @Test
    fun `all routes have unique IDs`() {
        val ids = SampleData.routes.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `all routes have at least 2 stops`() {
        SampleData.routes.forEach { route ->
            assertTrue(
                "Route '${route.name}' has ${route.stops.size} stops, need >= 2",
                route.stops.size >= 2
            )
        }
    }

    @Test
    fun `all routes have non-empty names`() {
        SampleData.routes.forEach { route ->
            assertTrue(
                "Route ID ${route.id} has empty name",
                route.name.isNotBlank()
            )
        }
    }

    @Test
    fun `green line has 6 stops`() {
        assertEquals(6, SampleData.greenLine.stops.size)
    }

    @Test
    fun `blue line has 6 stops`() {
        assertEquals(6, SampleData.blueLine.stops.size)
    }

    @Test
    fun `amber line has 5 stops`() {
        assertEquals(5, SampleData.amberLine.stops.size)
    }

    // ─────────────────────────────────────────────────────────────────
    // 2. Stop Data Integrity
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `all stops have unique IDs across all routes`() {
        val allStops = SampleData.routes.flatMap { it.stops }
        val ids = allStops.map { it.id }
        assertEquals(
            "Duplicate stop IDs found: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}",
            ids.size,
            ids.distinct().size
        )
    }

    @Test
    fun `all stop coordinates are in normalized range 0 to 1`() {
        val allStops = SampleData.routes.flatMap { it.stops }
        allStops.forEach { stop ->
            assertTrue("Stop '${stop.name}' x=${stop.x} out of range", stop.x in 0f..1f)
            assertTrue("Stop '${stop.name}' y=${stop.y} out of range", stop.y in 0f..1f)
        }
    }

    @Test
    fun `all stops have non-empty names`() {
        val allStops = SampleData.routes.flatMap { it.stops }
        allStops.forEach { stop ->
            assertTrue("Stop ID ${stop.id} has empty name", stop.name.isNotBlank())
        }
    }

    @Test
    fun `total number of stops across all routes is 17`() {
        val total = SampleData.routes.sumOf { it.stops.size }
        assertEquals(17, total)
    }

    // ─────────────────────────────────────────────────────────────────
    // 3. Vehicle Data Integrity
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `initial vehicles count matches route count`() {
        val vehicles = SampleData.createInitialVehicles()
        assertEquals(SampleData.routes.size, vehicles.size)
    }

    @Test
    fun `all vehicles have unique IDs`() {
        val vehicles = SampleData.createInitialVehicles()
        val ids = vehicles.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `each vehicle references a valid route`() {
        val vehicles = SampleData.createInitialVehicles()
        val routeIds = SampleData.routes.map { it.id }.toSet()
        vehicles.forEach { vehicle ->
            assertTrue(
                "Vehicle #${vehicle.id} references invalid routeId=${vehicle.routeId}",
                vehicle.routeId in routeIds
            )
        }
    }

    @Test
    fun `vehicles start at the first stop of their route`() {
        val vehicles = SampleData.createInitialVehicles()
        vehicles.forEach { vehicle ->
            val route = SampleData.routes.first { it.id == vehicle.routeId }
            val firstStop = route.stops.first()
            assertEquals(
                "Vehicle #${vehicle.id} X mismatch",
                firstStop.x, vehicle.currentX, 0.001f
            )
            assertEquals(
                "Vehicle #${vehicle.id} Y mismatch",
                firstStop.y, vehicle.currentY, 0.001f
            )
        }
    }

    @Test
    fun `vehicles start at stop index 0`() {
        val vehicles = SampleData.createInitialVehicles()
        vehicles.forEach { vehicle ->
            assertEquals(0, vehicle.currentStopIndex)
        }
    }

    @Test
    fun `vehicles start with zero distance covered`() {
        val vehicles = SampleData.createInitialVehicles()
        vehicles.forEach { vehicle ->
            assertEquals(0f, vehicle.distanceCovered, 0.001f)
        }
    }

    @Test
    fun `vehicles start with valid speed`() {
        val vehicles = SampleData.createInitialVehicles()
        vehicles.forEach { vehicle ->
            assertTrue(
                "Vehicle #${vehicle.id} speed=${vehicle.speed} out of range",
                vehicle.speed in 15f..60f
            )
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // 4. Speed Generation
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `generated speed is always between 15 and 60 km_h`() {
        // Run 1000 iterations to cover random variance
        repeat(1000) {
            val speed = SampleData.generateSpeed()
            assertTrue("Speed $speed out of bounds", speed in 15f..60f)
        }
    }

    @Test
    fun `speed generation produces varied values`() {
        val speeds = (1..100).map { SampleData.generateSpeed() }.toSet()
        // With range [-15,15] we expect at least 5 distinct values out of 100
        assertTrue("Speed generation not varied enough: ${speeds.size} distinct", speeds.size >= 5)
    }

    // ─────────────────────────────────────────────────────────────────
    // 5. Distance Calculations
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `segment distance between same point is zero`() {
        val stop = Stop(1, "Test", 0.5f, 0.5f)
        assertEquals(0f, SampleData.segmentDistance(stop, stop), 0.0001f)
    }

    @Test
    fun `segment distance is positive for different stops`() {
        val a = Stop(1, "A", 0.0f, 0.0f)
        val b = Stop(2, "B", 1.0f, 1.0f)
        val dist = SampleData.segmentDistance(a, b)
        assertTrue("Distance should be positive, got $dist", dist > 0f)
    }

    @Test
    fun `segment distance for unit diagonal is sqrt(2)`() {
        val a = Stop(1, "A", 0.0f, 0.0f)
        val b = Stop(2, "B", 1.0f, 1.0f)
        val dist = SampleData.segmentDistance(a, b)
        assertEquals(Math.sqrt(2.0).toFloat(), dist, 0.001f)
    }

    @Test
    fun `segment distance is symmetric`() {
        val a = Stop(1, "A", 0.1f, 0.2f)
        val b = Stop(2, "B", 0.7f, 0.9f)
        assertEquals(
            SampleData.segmentDistance(a, b),
            SampleData.segmentDistance(b, a),
            0.0001f
        )
    }

    @Test
    fun `route length in km is positive for all routes`() {
        SampleData.routes.forEach { route ->
            val length = SampleData.routeLengthKm(route)
            assertTrue("Route '${route.name}' length=$length should be > 0", length > 0f)
        }
    }

    @Test
    fun `route lengths are reasonable - between 1 and 30 km`() {
        SampleData.routes.forEach { route ->
            val length = SampleData.routeLengthKm(route)
            assertTrue(
                "Route '${route.name}' length=$length km seems unreasonable",
                length in 1f..30f
            )
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // 6. Interpolation
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `interpolation at t=0 returns start position`() {
        val from = Stop(1, "From", 0.2f, 0.3f)
        val to = Stop(2, "To", 0.8f, 0.9f)
        val (x, y) = SampleData.interpolate(from, to, 0f)
        assertEquals(from.x, x, 0.0001f)
        assertEquals(from.y, y, 0.0001f)
    }

    @Test
    fun `interpolation at t=1 returns end position`() {
        val from = Stop(1, "From", 0.2f, 0.3f)
        val to = Stop(2, "To", 0.8f, 0.9f)
        val (x, y) = SampleData.interpolate(from, to, 1f)
        assertEquals(to.x, x, 0.0001f)
        assertEquals(to.y, y, 0.0001f)
    }

    @Test
    fun `interpolation at t=0_5 returns midpoint`() {
        val from = Stop(1, "From", 0.0f, 0.0f)
        val to = Stop(2, "To", 1.0f, 1.0f)
        val (x, y) = SampleData.interpolate(from, to, 0.5f)
        assertEquals(0.5f, x, 0.0001f)
        assertEquals(0.5f, y, 0.0001f)
    }

    @Test
    fun `interpolation clamps t below 0`() {
        val from = Stop(1, "From", 0.2f, 0.3f)
        val to = Stop(2, "To", 0.8f, 0.9f)
        val (x, y) = SampleData.interpolate(from, to, -0.5f)
        assertEquals(from.x, x, 0.0001f)
        assertEquals(from.y, y, 0.0001f)
    }

    @Test
    fun `interpolation clamps t above 1`() {
        val from = Stop(1, "From", 0.2f, 0.3f)
        val to = Stop(2, "To", 0.8f, 0.9f)
        val (x, y) = SampleData.interpolate(from, to, 1.5f)
        assertEquals(to.x, x, 0.0001f)
        assertEquals(to.y, y, 0.0001f)
    }

    @Test
    fun `interpolation at t=0_25 is quarter way`() {
        val from = Stop(1, "From", 0.0f, 0.0f)
        val to = Stop(2, "To", 1.0f, 0.0f)
        val (x, _) = SampleData.interpolate(from, to, 0.25f)
        assertEquals(0.25f, x, 0.0001f)
    }

    // ─────────────────────────────────────────────────────────────────
    // 7. SimulationState Defaults & Copy
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `default simulation state has empty vehicles`() {
        val state = SimulationState()
        assertTrue(state.vehicles.isEmpty())
    }

    @Test
    fun `default simulation state is not running`() {
        val state = SimulationState()
        assertFalse(state.isRunning)
    }

    @Test
    fun `default simulation state has zero elapsed time`() {
        val state = SimulationState()
        assertEquals(0L, state.elapsedTimeMs)
    }

    @Test
    fun `default simulation state has no selected vehicle`() {
        val state = SimulationState()
        assertNull(state.selectedVehicleId)
    }

    @Test
    fun `state copy preserves unchanged fields`() {
        val state = SimulationState(
            routes = SampleData.routes,
            vehicles = SampleData.createInitialVehicles(),
            elapsedTimeMs = 5000L
        )
        val updated = state.copy(isRunning = true)

        assertEquals(state.routes, updated.routes)
        assertEquals(state.vehicles, updated.vehicles)
        assertEquals(state.elapsedTimeMs, updated.elapsedTimeMs)
        assertTrue(updated.isRunning)
    }

    @Test
    fun `state with sample data has correct counts`() {
        val state = SimulationState(
            routes = SampleData.routes,
            vehicles = SampleData.createInitialVehicles()
        )
        assertEquals(3, state.routes.size)
        assertEquals(3, state.vehicles.size)
    }

    // ─────────────────────────────────────────────────────────────────
    // 8. Vehicle Model Behavior
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `vehicle copy updates only specified fields`() {
        val v = Vehicle(1, 1, 0.5f, 0.5f, 30f, 0, 0f)
        val moved = v.copy(currentX = 0.6f, currentY = 0.4f)
        assertEquals(v.id, moved.id)
        assertEquals(v.routeId, moved.routeId)
        assertEquals(v.speed, moved.speed, 0.001f)
        assertEquals(0.6f, moved.currentX, 0.001f)
        assertEquals(0.4f, moved.currentY, 0.001f)
    }

    @Test
    fun `vehicle default isMoving is true`() {
        val v = Vehicle(1, 1, 0.5f, 0.5f)
        assertTrue(v.isMoving)
    }

    // ─────────────────────────────────────────────────────────────────
    // 9. Scale Factor Sanity
    // ─────────────────────────────────────────────────────────────────

    @Test
    fun `ROUTE_SCALE_KM is positive`() {
        assertTrue(SampleData.ROUTE_SCALE_KM > 0f)
    }

    @Test
    fun `scaled segment distance produces km values`() {
        val a = Stop(1, "A", 0.1f, 0.5f)
        val b = Stop(2, "B", 0.3f, 0.3f)
        val distNorm = SampleData.segmentDistance(a, b)
        val distKm = distNorm * SampleData.ROUTE_SCALE_KM
        assertTrue("Scaled distance $distKm km should be > 0", distKm > 0f)
        assertTrue("Scaled distance $distKm km should be < 10", distKm < 10f)
    }
}
