package com.yatrimitra.app.data.model

/**
 * Single source of truth for the entire simulation UI state.
 *
 * This data class is emitted via StateFlow from the ViewModel.
 * Compose observes it and recomposes only when values change.
 *
 * Design decisions:
 * - Immutable: every field is `val` so StateFlow equality checks work correctly
 * - Flat: no nested mutable state — vehicles and routes are copied on update
 * - Comprehensive: contains everything the UI needs in one object
 *
 * @property vehicles Current state of all vehicles in the simulation
 * @property routes All available transit routes
 * @property isRunning Whether the simulation loop is active
 * @property elapsedTimeMs Total milliseconds since simulation started
 * @property selectedVehicleId ID of the vehicle the user tapped (for ETA display)
 * @property selectedStopId ID of the destination stop for ETA calculation
 * @property etaMinutes Estimated minutes to arrival for the selected vehicle
 * @property averageSpeed Rolling average speed across all vehicles (km/h)
 */
data class SimulationState(
    val vehicles: List<Vehicle> = emptyList(),
    val routes: List<Route> = emptyList(),
    val isRunning: Boolean = false,
    val elapsedTimeMs: Long = 0L,
    val selectedVehicleId: Int? = null,
    val selectedStopId: Int? = null,
    val etaMinutes: Float = 0f,
    val averageSpeed: Float = 0f
)
