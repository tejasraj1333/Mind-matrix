package com.yatrimitra.app.simulation

/**
 * Configuration parameters for the simulation engine.
 *
 * Allows tuning the simulation behavior without modifying engine code.
 * All values have sensible defaults for the MVP.
 *
 * @property tickMs Simulation tick interval in ms (~60 FPS = 16ms)
 * @property speedUpdateIntervalMs How often speed is randomized (simulates traffic)
 * @property etaUpdateIntervalMs How often ETA is recalculated
 * @property minSpeedKmh Minimum possible vehicle speed
 * @property maxSpeedKmh Maximum possible vehicle speed
 * @property baseSpeedKmh Average vehicle speed before variance
 * @property speedVariance Max deviation from base speed (±)
 * @property routeScaleKm Scale factor: normalized distance → real km
 * @property timeMultiplier Simulation speed multiplier (1x = real-time, 5x = fast)
 */
data class SimulationConfig(
    val tickMs: Long = 16L,
    val speedUpdateIntervalMs: Long = 2000L,
    val etaUpdateIntervalMs: Long = 500L,
    val minSpeedKmh: Float = 15f,
    val maxSpeedKmh: Float = 60f,
    val baseSpeedKmh: Float = 35f,
    val speedVariance: Int = 15,
    val routeScaleKm: Float = 10.6f,
    val timeMultiplier: Float = 5f  // 5x speed so movement is visible in demo
)
