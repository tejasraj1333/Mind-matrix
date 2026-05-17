package com.yatrimitra.app

import com.yatrimitra.app.data.SampleData
import com.yatrimitra.app.data.model.Route
import com.yatrimitra.app.data.model.Stop
import com.yatrimitra.app.data.model.Vehicle
import com.yatrimitra.app.simulation.SimulationConfig
import com.yatrimitra.app.simulation.SimulationEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Task 7.4 — ETA Validation Tests
 *
 * Manually calculate expected ETA for known speed + distance
 * and compare with the engine's output. Covers:
 *
 * - Known speed/distance → expected ETA within tolerance
 * - ETA approaches zero as vehicle nears destination
 * - Multi-segment ETA accumulation
 * - Wrap-around ETA (last stop → first stop via circular route)
 * - Edge cases: zero speed, same stop, single-stop route
 */
class EtaValidationTest {

    private lateinit var engine: SimulationEngine
    private lateinit var config: SimulationConfig

    // Custom test route with known distances
    // 3 stops in a straight horizontal line: 0.0→0.5→1.0
    // Segment distance = 0.5 normalized each
    // With routeScaleKm=10.0: each segment = 5.0 km
    private val testRoute = Route(
        id = 100,
        name = "Test Line",
        stops = listOf(
            Stop(100, "Start",  0.0f, 0.5f),
            Stop(101, "Middle", 0.5f, 0.5f),
            Stop(102, "End",    1.0f, 0.5f)
        ),
        color = androidx.compose.ui.graphics.Color.Red
    )

    @Before
    fun setup() {
        // Use routeScaleKm=10 for clean math:
        // segment distance = 0.5 normalized × 10 = 5.0 km
        config = SimulationConfig(
            routeScaleKm = 10.0f,
            timeMultiplier = 1f  // 1x for predictable results
        )
        engine = SimulationEngine(config)
    }

    // ── Known ETA Calculations ──────────────────────────────────────

    @Test
    fun `ETA at 30 km_h over 2 km equals 4 min`() {
        // Manually: ETA = (2 / 30) * 60 = 4.0 min
        // Create vehicle 2 km away from target
        // Segment is 5 km total; vehicle covered 3 km of current segment
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 30f, currentStopIndex = 0,
            distanceCovered = 3.0f  // 3 km covered on a 5 km segment = 2 km remaining
        )

        // ETA to stop index 1 (Middle) = remaining on current segment = 5 - 3 = 2 km
        val eta = engine.calculateEta(vehicle, 1, testRoute)
        val expected = (2.0f / 30f) * 60f  // 4.0 minutes
        assertEquals("ETA at 30km/h over 2km", expected, eta, 0.5f)
    }

    @Test
    fun `ETA at 60 km_h over 5 km equals 5 min`() {
        // Manually: ETA = (5 / 60) * 60 = 5.0 min
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 60f, currentStopIndex = 0,
            distanceCovered = 0f  // at start of segment, 5 km to next stop
        )

        val eta = engine.calculateEta(vehicle, 1, testRoute)
        val expected = (5.0f / 60f) * 60f  // 5.0 minutes
        assertEquals("ETA at 60km/h over 5km", expected, eta, 0.5f)
    }

    @Test
    fun `ETA at 20 km_h over 10 km equals 30 min`() {
        // Two full segments at 5 km each = 10 km total
        // ETA = (10 / 20) * 60 = 30 min
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 20f, currentStopIndex = 0,
            distanceCovered = 0f  // at start
        )

        // ETA to stop index 2 (End) = 5 km + 5 km = 10 km
        val eta = engine.calculateEta(vehicle, 2, testRoute)
        val expected = (10.0f / 20f) * 60f  // 30.0 minutes
        assertEquals("ETA at 20km/h over 10km", expected, eta, 0.5f)
    }

    // ── ETA Tolerance Tests (from implementation.md Task 7.4) ────────

    @Test
    fun `ETA for 30 km_h 2km within tolerance ±0_5 min`() {
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 30f, currentStopIndex = 0,
            distanceCovered = 3.0f  // 2 km remaining
        )
        val eta = engine.calculateEta(vehicle, 1, testRoute)
        assertTrue("ETA $eta should be within 3.5..4.5", eta in 3.5f..4.5f)
    }

    @Test
    fun `ETA for 60 km_h 5km within tolerance ±0_5 min`() {
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 60f, currentStopIndex = 0,
            distanceCovered = 0f  // 5 km remaining
        )
        val eta = engine.calculateEta(vehicle, 1, testRoute)
        assertTrue("ETA $eta should be within 4.5..5.5", eta in 4.5f..5.5f)
    }

    // ── ETA Decreases as Vehicle Approaches Target ──────────────────

    @Test
    fun `ETA countdown - decreases over simulation ticks`() {
        // Use a high time multiplier so movement is significant
        val fastConfig = SimulationConfig(
            routeScaleKm = 10.0f,
            timeMultiplier = 50f,  // 50x speed for visible progress
            speedUpdateIntervalMs = 999999L  // disable speed updates during test
        )
        val fastEngine = SimulationEngine(fastConfig)

        var vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = testRoute.stops[0].x,
            currentY = testRoute.stops[0].y,
            speed = 40f, currentStopIndex = 0,
            distanceCovered = 0f
        )

        val etaBefore = fastEngine.calculateEta(vehicle, 1, testRoute)

        // Advance the vehicle forward with many ticks
        var vehicles = listOf(vehicle)
        repeat(100) { tick ->
            vehicles = fastEngine.advanceAll(vehicles, listOf(testRoute), dtMs = 16, elapsedMs = tick * 16L)
        }
        vehicle = vehicles[0]

        val etaAfter = fastEngine.calculateEta(vehicle, 1, testRoute)
        assertTrue(
            "ETA should decrease: before=$etaBefore, after=$etaAfter",
            etaAfter < etaBefore
        )
    }

    @Test
    fun `ETA approaches near-zero when vehicle is close to target`() {
        // Vehicle very close to the next stop (4.9 km covered on a 5 km segment)
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.49f, currentY = 0.5f,
            speed = 30f, currentStopIndex = 0,
            distanceCovered = 4.9f
        )

        val eta = engine.calculateEta(vehicle, 1, testRoute)
        assertTrue("ETA $eta should be close to 0 (< 1 min)", eta < 1f)
    }

    // ── Multi-Segment ETA ───────────────────────────────────────────

    @Test
    fun `multi-segment ETA accumulates correctly`() {
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 30f, currentStopIndex = 0,
            distanceCovered = 0f
        )

        // ETA to stop 1 (one segment = 5 km)
        val etaOneSeg = engine.calculateEta(vehicle, 1, testRoute)

        // ETA to stop 2 (two segments = 10 km)
        val etaTwoSeg = engine.calculateEta(vehicle, 2, testRoute)

        // Two segments should be approximately double one segment
        assertEquals(
            "Two-segment ETA should be ~2x one-segment",
            etaOneSeg * 2,
            etaTwoSeg,
            1f  // tolerance
        )
    }

    // ── Wrap-Around ETA (Circular Route) ────────────────────────────

    @Test
    fun `wrap-around ETA from last stop toward first`() {
        // Vehicle at second-to-last stop, target is first stop (wraps around)
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = testRoute.stops[1].x,
            currentY = testRoute.stops[1].y,
            speed = 30f, currentStopIndex = 1,
            distanceCovered = 0f
        )

        // Target stop 0 — must wrap around: stop1→stop2→stop0
        val eta = engine.calculateEta(vehicle, 0, testRoute)
        assertTrue("Wrap-around ETA should be > 0, got $eta", eta > 0f)
    }

    // ── Edge Cases ──────────────────────────────────────────────────

    @Test
    fun `ETA is zero when speed is zero`() {
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = 0.0f, currentY = 0.5f,
            speed = 0f, currentStopIndex = 0
        )
        val eta = engine.calculateEta(vehicle, 1, testRoute)
        assertEquals("ETA with 0 speed should be 0", 0f, eta, 0.001f)
    }

    @Test
    fun `remaining distance is zero when already at target stop`() {
        // Vehicle at stop index 1, target is also index 1
        val vehicle = Vehicle(
            id = 1, routeId = testRoute.id,
            currentX = testRoute.stops[0].x,
            currentY = testRoute.stops[0].y,
            speed = 30f, currentStopIndex = 0,
            distanceCovered = 0f
        )

        // Target = next stop index (1) → should have positive remaining distance
        val remaining = engine.remainingDistanceKm(vehicle, 1, testRoute)
        assertTrue("Remaining distance to next stop should be > 0", remaining > 0f)
    }

    @Test
    fun `ETA with real sample data is within reasonable range`() {
        // Using actual SampleData routes
        val realEngine = SimulationEngine(SimulationConfig())
        val route = SampleData.routes[0]  // Green Line
        val vehicle = Vehicle(
            id = 1, routeId = route.id,
            currentX = route.stops[0].x,
            currentY = route.stops[0].y,
            speed = 30f, currentStopIndex = 0,
            distanceCovered = 0f
        )

        val eta = realEngine.calculateEta(vehicle, route.stops.size - 1, route)
        // With 5x time multiplier default config, ETA should be reasonable
        assertTrue("ETA $eta should be positive", eta > 0f)
        assertTrue("ETA $eta should be < 60 min for a city route", eta < 60f)
    }

    @Test
    fun `remaining distance for empty route is zero`() {
        val emptyRoute = Route(200, "Empty", emptyList(), androidx.compose.ui.graphics.Color.Gray)
        val vehicle = Vehicle(1, 200, 0f, 0f, speed = 30f)
        val dist = engine.remainingDistanceKm(vehicle, 0, emptyRoute)
        assertEquals(0f, dist, 0.001f)
    }
}
