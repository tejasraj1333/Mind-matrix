package com.yatrimitra.app.data.model

import androidx.compose.ui.graphics.Color

/**
 * Represents a single transit stop on a route.
 *
 * Coordinates are normalized to [0..1] range for canvas rendering.
 * Multiply by canvas width/height to get pixel positions.
 *
 * @property id Unique identifier for this stop
 * @property name Human-readable name (e.g., "Central Station")
 * @property x Normalized horizontal position (0 = left, 1 = right)
 * @property y Normalized vertical position (0 = top, 1 = bottom)
 */
data class Stop(
    val id: Int,
    val name: String,
    val x: Float,
    val y: Float
)

/**
 * Represents a transit route containing an ordered list of stops.
 *
 * @property id Unique identifier for this route
 * @property name Display name (e.g., "Green Line")
 * @property stops Ordered list of stops along this route
 * @property color Color used to render this route on the canvas
 */
data class Route(
    val id: Int,
    val name: String,
    val stops: List<Stop>,
    val color: Color
)

/**
 * Represents a vehicle moving along a route.
 *
 * Position is tracked via normalized coordinates matching the route's stop system.
 * The simulation engine updates these fields each tick.
 *
 * @property id Unique identifier for this vehicle
 * @property routeId ID of the route this vehicle is traveling on
 * @property currentX Current normalized X position on the canvas
 * @property currentY Current normalized Y position on the canvas
 * @property speed Current speed in km/h (varies to simulate traffic)
 * @property currentStopIndex Index of the last stop the vehicle departed from
 * @property distanceCovered Distance covered on the current segment in km
 * @property isMoving Whether the vehicle is currently in motion
 * @property trail Recent positions for rendering a motion trail (Phase D.2)
 */
data class Vehicle(
    val id: Int,
    val routeId: Int,
    val currentX: Float,
    val currentY: Float,
    val speed: Float = 0f,
    val currentStopIndex: Int = 0,
    val distanceCovered: Float = 0f,
    val isMoving: Boolean = true,
    val trail: List<Pair<Float, Float>> = emptyList()
)
