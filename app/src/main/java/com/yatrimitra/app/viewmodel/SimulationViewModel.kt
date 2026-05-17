package com.yatrimitra.app.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yatrimitra.app.data.SampleData
import com.yatrimitra.app.data.model.SimulationState
import com.yatrimitra.app.simulation.SimulationConfig
import com.yatrimitra.app.simulation.SimulationEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Central ViewModel for the Yatri-Mitra simulation.
 *
 * ## Architecture
 *
 * ```
 * ┌────────────────┐      tick       ┌──────────────┐
 * │  SimulationVM  │ ──────────────► │   Engine      │
 * │  (coroutine)   │ ◄────────────── │ (pure math)   │
 * └───────┬────────┘  updated state  └──────────────┘
 *         │
 *    StateFlow
 *         │
 *         ▼
 *   Compose UI (recomposes on change)
 * ```
 *
 * The ViewModel owns the coroutine game loop and delegates all
 * computation to the [SimulationEngine]. This separation means
 * the engine can be unit-tested without any Android framework.
 *
 * ## State Persistence (Phase 6)
 *
 * - **Configuration changes (rotation):** Automatically survived via `viewModel()` scope.
 *   The ViewModel instance persists across rotation — no extra work needed.
 *
 * - **Process death:** Uses [SavedStateHandle] to save/restore:
 *   - `elapsedTimeMs` — so the timer picks up where it left off
 *   - `selectedVehicleId` — so the ETA tracking target is remembered
 *   - `selectedStopId` — so the destination stop selection persists
 *   - `wasRunning` — so the simulation auto-resumes if it was active
 *
 * State is saved periodically (every 5 seconds) and on pause/clear events
 * to minimize overhead while ensuring reasonable recovery.
 */
class SimulationViewModel(
    private val savedState: SavedStateHandle
) : ViewModel() {

    // ── Configuration & Engine ───────────────────────────────────────

    private val config = SimulationConfig()
    private val engine = SimulationEngine(config)

    // ── SavedStateHandle Keys ────────────────────────────────────────

    companion object {
        private const val KEY_ELAPSED_TIME = "elapsed_time_ms"
        private const val KEY_SELECTED_VEHICLE = "selected_vehicle_id"
        private const val KEY_SELECTED_STOP = "selected_stop_id"
        private const val KEY_WAS_RUNNING = "was_running"
        /** Save state every 5 seconds to reduce I/O overhead */
        private const val SAVE_INTERVAL_MS = 5000L
    }

    // ── State ────────────────────────────────────────────────────────

    private val _state = MutableStateFlow(
        SimulationState(
            routes = SampleData.routes,
            vehicles = SampleData.createInitialVehicles(),
            // Restore persisted values from SavedStateHandle
            elapsedTimeMs = savedState.get<Long>(KEY_ELAPSED_TIME) ?: 0L,
            selectedVehicleId = savedState.get<Int>(KEY_SELECTED_VEHICLE),
            selectedStopId = savedState.get<Int>(KEY_SELECTED_STOP)
        )
    )

    /** Observable simulation state for Compose UI */
    val state: StateFlow<SimulationState> = _state.asStateFlow()

    // ── Simulation Loop ──────────────────────────────────────────────

    private var simulationJob: Job? = null
    private var lastSaveTimeMs: Long = 0L

    init {
        // Auto-resume if simulation was running before process death
        val wasRunning = savedState.get<Boolean>(KEY_WAS_RUNNING) ?: false
        if (wasRunning) {
            startSimulation()
        }
    }

    /**
     * Starts or resumes the simulation loop.
     * If already running, this is a no-op.
     *
     * The loop runs at ~60 FPS (16ms ticks). Each tick:
     * 1. Advances all vehicles via the engine
     * 2. Updates ETA for selected vehicle
     * 3. Updates aggregate stats (avg speed)
     * 4. Periodically saves state to [SavedStateHandle] (Phase 6)
     * 5. Emits new state via StateFlow → triggers UI recomposition
     */
    fun startSimulation() {
        if (simulationJob?.isActive == true) return

        simulationJob = viewModelScope.launch {
            _state.update { it.copy(isRunning = true) }
            savedState[KEY_WAS_RUNNING] = true

            while (isActive) {
                val dt = config.tickMs
                val currentState = _state.value

                // 1. Advance vehicles
                val updatedVehicles = engine.advanceAll(
                    vehicles = currentState.vehicles,
                    routes = currentState.routes,
                    dtMs = dt,
                    elapsedMs = currentState.elapsedTimeMs
                )

                // 2. Calculate ETA
                val eta = calculateCurrentEta(currentState, updatedVehicles)

                val newElapsed = currentState.elapsedTimeMs + dt

                // 3. Emit updated state
                _state.update { state ->
                    state.copy(
                        vehicles = updatedVehicles,
                        elapsedTimeMs = newElapsed,
                        averageSpeed = engine.averageSpeed(updatedVehicles),
                        etaMinutes = eta
                    )
                }

                // 4. Periodically persist to SavedStateHandle (Phase 6)
                if (newElapsed - lastSaveTimeMs >= SAVE_INTERVAL_MS) {
                    persistState()
                    lastSaveTimeMs = newElapsed
                }

                delay(dt)
            }
        }
    }

    /**
     * Pauses the simulation, preserving all state.
     * Persists current state to [SavedStateHandle] so it survives process death.
     */
    fun pauseSimulation() {
        simulationJob?.cancel()
        simulationJob = null
        _state.update { it.copy(isRunning = false) }
        savedState[KEY_WAS_RUNNING] = false
        persistState()
    }

    /** Toggles between start and pause. */
    fun toggleSimulation() {
        if (_state.value.isRunning) pauseSimulation() else startSimulation()
    }

    /** Resets the simulation to initial state and clears saved state. */
    fun resetSimulation() {
        pauseSimulation()
        _state.value = SimulationState(
            routes = SampleData.routes,
            vehicles = SampleData.createInitialVehicles()
        )
        clearPersistedState()
    }

    // ── Vehicle Selection ────────────────────────────────────────────

    /** Selects a vehicle for ETA tracking. Passing null deselects. */
    fun selectVehicle(vehicleId: Int?) {
        _state.update { it.copy(selectedVehicleId = vehicleId) }
        savedState[KEY_SELECTED_VEHICLE] = vehicleId
    }

    /** Sets the destination stop for ETA calculation. */
    fun selectDestinationStop(stopId: Int?) {
        _state.update { it.copy(selectedStopId = stopId) }
        savedState[KEY_SELECTED_STOP] = stopId
    }

    // ── ETA ──────────────────────────────────────────────────────────

    /**
     * Calculates ETA for the currently selected vehicle.
     * Throttled to reduce computational overhead (~every 500ms).
     */
    private fun calculateCurrentEta(
        currentState: SimulationState,
        vehicles: List<com.yatrimitra.app.data.model.Vehicle>
    ): Float {
        // Throttle: only update every ~500ms
        if (currentState.elapsedTimeMs % config.etaUpdateIntervalMs >= config.tickMs) {
            return currentState.etaMinutes
        }

        val vehicleId = currentState.selectedVehicleId ?: return currentState.etaMinutes
        val vehicle = vehicles.find { it.id == vehicleId } ?: return 0f
        val route = currentState.routes.find { it.id == vehicle.routeId } ?: return 0f

        // Target: selected stop, or next stop by default
        val targetIdx = if (currentState.selectedStopId != null) {
            route.stops.indexOfFirst { it.id == currentState.selectedStopId }
                .takeIf { it >= 0 }
                ?: ((vehicle.currentStopIndex + 1) % route.stops.size)
        } else {
            (vehicle.currentStopIndex + 1) % route.stops.size
        }

        return engine.calculateEta(vehicle, targetIdx, route)
    }

    // ── State Persistence (Phase 6) ──────────────────────────────────

    /**
     * Saves critical simulation state to [SavedStateHandle].
     *
     * Only saves lightweight scalar values — vehicle positions are
     * NOT saved because they can be re-simulated. The elapsed time,
     * selection state, and running flag are the key values to restore.
     */
    private fun persistState() {
        val current = _state.value
        savedState[KEY_ELAPSED_TIME] = current.elapsedTimeMs
        savedState[KEY_SELECTED_VEHICLE] = current.selectedVehicleId
        savedState[KEY_SELECTED_STOP] = current.selectedStopId
    }

    /**
     * Clears all persisted state from [SavedStateHandle].
     * Called on simulation reset to start fresh.
     */
    private fun clearPersistedState() {
        savedState.remove<Long>(KEY_ELAPSED_TIME)
        savedState.remove<Int>(KEY_SELECTED_VEHICLE)
        savedState.remove<Int>(KEY_SELECTED_STOP)
        savedState.remove<Boolean>(KEY_WAS_RUNNING)
        lastSaveTimeMs = 0L
    }

    // ── Cleanup ──────────────────────────────────────────────────────

    override fun onCleared() {
        super.onCleared()
        simulationJob?.cancel()
        // Final save before ViewModel is destroyed
        persistState()
        savedState[KEY_WAS_RUNNING] = _state.value.isRunning
    }
}
