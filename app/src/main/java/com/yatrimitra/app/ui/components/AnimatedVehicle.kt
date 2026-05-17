package com.yatrimitra.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.yatrimitra.app.data.model.Vehicle
import kotlinx.coroutines.launch

/**
 * Task 4.7 — Smooth Animation State for Vehicle Markers
 *
 * Instead of jumping directly to new positions each tick (which can
 * cause visual stuttering), this wrapper uses Compose [Animatable]
 * to smoothly interpolate between positions.
 *
 * ## How It Works
 *
 * ```
 * Raw tick:     P1 ──jump──► P2 ──jump──► P3    (choppy at low FPS)
 * With anim:   P1 ~~smooth~► P2 ~~smooth~► P3   (buttery 60 FPS)
 * ```
 *
 * The spring animation spec provides natural-feeling movement without
 * overshoot, making vehicles appear to glide along routes.
 *
 * @property animX Animated X coordinate
 * @property animY Animated Y coordinate
 */
data class AnimatedVehicleState(
    val animX: Animatable<Float, AnimationVector1D>,
    val animY: Animatable<Float, AnimationVector1D>,
    val vehicleId: Int
)

/**
 * Creates and manages animated state for a single vehicle.
 *
 * Call this inside a Composable to get smooth position values.
 * The returned [AnimatedVehicleState] contains Animatable values
 * that smoothly transition whenever the vehicle's position changes.
 *
 * @param vehicle The raw vehicle state from the simulation
 * @return Animated state with smoothly interpolated positions
 */
@Composable
fun rememberAnimatedVehicle(vehicle: Vehicle): AnimatedVehicleState {
    val animX = remember(vehicle.id) { Animatable(vehicle.currentX) }
    val animY = remember(vehicle.id) { Animatable(vehicle.currentY) }

    // Animate to new position whenever it changes
    LaunchedEffect(vehicle.currentX, vehicle.currentY) {
        // Use spring animation for natural-feeling movement
        // Low stiffness = smooth glide, no bouncing
        val spec = spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh  // Responsive but smooth
        )

        launch { animX.animateTo(vehicle.currentX, spec) }
        launch { animY.animateTo(vehicle.currentY, spec) }
    }

    return AnimatedVehicleState(animX, animY, vehicle.id)
}

/**
 * Creates and manages animated states for all vehicles.
 *
 * @param vehicles List of raw vehicle states from the simulation
 * @return Map of vehicleId → AnimatedVehicleState
 */
@Composable
fun rememberAnimatedVehicles(
    vehicles: List<Vehicle>
): Map<Int, AnimatedVehicleState> {
    // Create animated state for each vehicle
    val animatedStates = vehicles.associate { vehicle ->
        vehicle.id to rememberAnimatedVehicle(vehicle)
    }
    return animatedStates
}
