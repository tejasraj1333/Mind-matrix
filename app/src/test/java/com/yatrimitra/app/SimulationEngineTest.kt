package com.yatrimitra.app

import com.yatrimitra.app.data.SampleData
import com.yatrimitra.app.data.model.Stop
import com.yatrimitra.app.data.model.Vehicle
import com.yatrimitra.app.simulation.SimulationConfig
import com.yatrimitra.app.simulation.SimulationEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for the SimulationEngine.
 *
 * Tests the pure computation engine in isolation — no Android
 * framework, no coroutines, no UI. Validates:
 * - Vehicle advancement
 * - Segment transitions
 * - Speed generation
 * - ETA calculation
 * - Interpolation
 * - Distance computation
 * - Edge cases
 */
class SimulationEngineTest {

    private lateinit var engine: SimulationEngine
    private val routes = SampleData.routes

    @Before
    fun setup() {
        engine = SimulationEngine(SimulationConfig())
    }

    // ── Speed Generation ─────────────────────────────────────────

    @Test
    fun `generated speed within configured bounds`() {
        val config = SimulationConfig(minSpeedKmh = 20f, maxSpeedKmh = 50f, baseSpeedKmh = 35f)
        val eng = SimulationEngine(config)
        repeat(500) {
            val speed = eng.generateSpeed()
            assertTrue("Speed $speed out of [20,50]", speed in 20f..50f)
        }
    }

    // ── Interpolation ────────────────────────────────────────────

    @Test
    fun `interpolate at t=0 returns start`() {
        val a = Stop(1, "A", 0.1f, 0.2f)
        val b = Stop(2, "B", 0.9f, 0.8f)
        val (x, y) = engine.interpolate(a, b, 0f)
        assertEquals(0.1f, x, 0.001f)
        assertEquals(0.2f, y, 0.001f)
    }

    @Test
    fun `interpolate at t=1 returns end`() {
        val a = Stop(1, "A", 0.1f, 0.2f)
        val b = Stop(2, "B", 0.9f, 0.8f)
        val (x, y) = engine.interpolate(a, b, 1f)
        assertEquals(0.9f, x, 0.001f)
        assertEquals(0.8f, y, 0.001f)
    }

    @Test
    fun `interpolate clamps negative t to 0`() {
        val a = Stop(1, "A", 0.5f, 0.5f)
        val b = Stop(2, "B", 1.0f, 1.0f)
        val (x, y) = engine.interpolate(a, b, -1f)
        assertEquals(0.5f, x, 0.001f)
        assertEquals(0.5f, y, 0.001f)
    }

    // ── Distance ─────────────────────────────────────────────────

    @Test
    fun `segment distance km is positive`() {
        val a = Stop(1, "A", 0.1f, 0.1f)
        val b = Stop(2, "B", 0.5f, 0.5f)
        assertTrue(engine.segmentDistanceKm(a, b) > 0f)
    }

    @Test
    fun `segment distance same point is zero`() {
        val a = Stop(1, "A", 0.3f, 0.7f)
        assertEquals(0f, engine.segmentDistanceKm(a, a), 0.0001f)
    }

    @Test
    fun `segment distance is symmetric`() {
        val a = Stop(1, "A", 0.2f, 0.3f)
        val b = Stop(2, "B", 0.8f, 0.9f)
        assertEquals(
            engine.segmentDistanceKm(a, b),
            engine.segmentDistanceKm(b, a),
            0.001f
        )
    }

    // ── Vehicle Advancement ──────────────────────────────────────

    @Test
    fun `vehicles move forward after advancement`() {
        val vehicles = SampleData.createInitialVehicles()
        val updated = engine.advanceAll(vehicles, routes, dtMs = 16, elapsedMs = 0)

        // At least one vehicle should have moved (distanceCovered > 0 or new stop)
        val anyMoved = updated.any { v ->
            val orig = vehicles.first { it.id == v.id }
            v.distanceCovered > orig.distanceCovered ||
                v.currentStopIndex != orig.currentStopIndex ||
                v.currentX != orig.currentX ||
                v.currentY != orig.currentY
        }
        assertTrue("No vehicles moved after advancement", anyMoved)
    }

    @Test
    fun `advancing with zero dt produces no movement`() {
        val vehicles = SampleData.createInitialVehicles()
        val updated = engine.advanceAll(vehicles, routes, dtMs = 0, elapsedMs = 0)

        updated.forEachIndexed { i, v ->
            assertEquals(vehicles[i].distanceCovered, v.distanceCovered, 0.0001f)
        }
    }

    @Test
    fun `vehicle eventually reaches next stop with large dt`() {
        var vehicles = SampleData.createInitialVehicles()
        val startStopIdx = vehicles[0].currentStopIndex

        // Run many ticks to simulate time passing
        repeat(5000) { tick ->
            vehicles = engine.advanceAll(vehicles, routes, dtMs = 16, elapsedMs = tick * 16L)
        }

        // After many ticks, vehicle should have advanced past first stop
        val v = vehicles[0]
        assertTrue(
            "Vehicle should have advanced past stop $startStopIdx, is at ${v.currentStopIndex}",
            v.currentStopIndex != startStopIdx || v.distanceCovered > 0f
        )
    }

    @Test
    fun `vehicle wraps around route (circular)`() {
        var vehicles = listOf(
            Vehicle(
                id = 99, routeId = routes[0].id,
                currentX = routes[0].stops.first().x,
                currentY = routes[0].stops.first().y,
                speed = 60f, currentStopIndex = routes[0].stops.size - 2
            )
        )

        // Advance enough to wrap around
        repeat(10000) { tick ->
            vehicles = engine.advanceAll(vehicles, routes, dtMs = 16, elapsedMs = tick * 16L)
        }

        // Should not crash and stop index should be valid
        val v = vehicles[0]
        assertTrue(v.currentStopIndex in routes[0].stops.indices)
    }

    @Test
    fun `stopped vehicle does not move`() {
        val vehicle = Vehicle(
            id = 1, routeId = routes[0].id,
            currentX = 0.5f, currentY = 0.5f,
            speed = 30f, isMoving = false
        )
        val result = engine.advanceAll(listOf(vehicle), routes, 16, 0)
        assertEquals(0.5f, result[0].currentX, 0.001f)
        assertEquals(0.5f, result[0].currentY, 0.001f)
    }

    // ── ETA Calculation ──────────────────────────────────────────

    @Test
    fun `ETA is positive when vehicle has distance to cover`() {
        val vehicle = Vehicle(
            id = 1, routeId = routes[0].id,
            currentX = routes[0].stops[0].x,
            currentY = routes[0].stops[0].y,
            speed = 30f, currentStopIndex = 0
        )
        val targetIdx = 2
        val eta = engine.calculateEta(vehicle, targetIdx, routes[0])
        assertTrue("ETA should be > 0, got $eta", eta > 0f)
    }

    @Test
    fun `ETA decreases with higher speed`() {
        val route = routes[0]
        val slow = Vehicle(1, route.id, route.stops[0].x, route.stops[0].y, speed = 20f, currentStopIndex = 0)
        val fast = Vehicle(2, route.id, route.stops[0].x, route.stops[0].y, speed = 50f, currentStopIndex = 0)

        val etaSlow = engine.calculateEta(slow, 3, route)
        val etaFast = engine.calculateEta(fast, 3, route)

        assertTrue("Slow ETA ($etaSlow) should > fast ETA ($etaFast)", etaSlow > etaFast)
    }

    @Test
    fun `ETA is zero when speed is zero`() {
        val vehicle = Vehicle(
            id = 1, routeId = routes[0].id,
            currentX = 0.5f, currentY = 0.5f,
            speed = 0f, currentStopIndex = 0
        )
        val eta = engine.calculateEta(vehicle, 2, routes[0])
        assertEquals(0f, eta, 0.001f)
    }

    @Test
    fun `remaining distance decreases as vehicle advances`() {
        val route = routes[0]
        var vehicles = listOf(
            Vehicle(1, route.id, route.stops[0].x, route.stops[0].y,
                speed = 40f, currentStopIndex = 0)
        )
        val targetIdx = 3

        val distBefore = engine.remainingDistanceKm(vehicles[0], targetIdx, route)

        repeat(200) { tick ->
            vehicles = engine.advanceAll(vehicles, listOf(route), 16, tick * 16L)
        }

        val distAfter = engine.remainingDistanceKm(vehicles[0], targetIdx, route)
        assertTrue("Distance should decrease: $distBefore → $distAfter", distAfter < distBefore)
    }

    // ── Statistics ───────────────────────────────────────────────

    @Test
    fun `average speed of empty list is zero`() {
        assertEquals(0f, engine.averageSpeed(emptyList()), 0.001f)
    }

    @Test
    fun `average speed is correct for known values`() {
        val vehicles = listOf(
            Vehicle(1, 1, 0f, 0f, speed = 20f),
            Vehicle(2, 1, 0f, 0f, speed = 40f),
            Vehicle(3, 1, 0f, 0f, speed = 60f)
        )
        assertEquals(40f, engine.averageSpeed(vehicles), 0.001f)
    }

    // ── Config ───────────────────────────────────────────────────

    @Test
    fun `custom config is respected by engine`() {
        val customConfig = SimulationConfig(
            minSpeedKmh = 10f,
            maxSpeedKmh = 20f,
            baseSpeedKmh = 15f,
            speedVariance = 5
        )
        val customEngine = SimulationEngine(customConfig)
        repeat(100) {
            val speed = customEngine.generateSpeed()
            assertTrue("Speed $speed not in [10,20]", speed in 10f..20f)
        }
    }
}
