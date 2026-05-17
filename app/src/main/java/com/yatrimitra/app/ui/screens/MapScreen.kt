package com.yatrimitra.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.data.model.SimulationState
import com.yatrimitra.app.ui.components.EtaCard
import com.yatrimitra.app.ui.components.RouteMapCanvas
import com.yatrimitra.app.ui.components.SimulationStatusBar
import com.yatrimitra.app.ui.components.StopSelector

/**
 * Map Screen — Full-screen canvas view with route visualization.
 *
 * Layers (bottom to top):
 * 1. Dark background
 * 2. RouteMapCanvas (routes, stops, vehicles)
 * 3. Overlay: Status bar (top), Stop selector + ETA card (bottom)
 * 4. FAB: play/pause
 *
 * Phase 5 Enhancement:
 * - Added StopSelector for choosing destination stop for ETA calculation
 * - ETA card now shows destination stop name
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    state: SimulationState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onVehicleTap: (Int) -> Unit,
    onStopSelected: (Int?) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Map") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onReset) {
                        Icon(
                            Icons.Default.RestartAlt,
                            contentDescription = "Reset",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onToggle,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Default.Pause
                                  else Icons.Default.PlayArrow,
                    contentDescription = if (state.isRunning) "Pause" else "Play"
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // ── Canvas layer ─────────────────────────────────
            RouteMapCanvas(
                routes = state.routes,
                vehicles = state.vehicles,
                selectedVehicleId = state.selectedVehicleId,
                selectedStopId = state.selectedStopId,
                onVehicleTap = onVehicleTap,
                modifier = Modifier.fillMaxSize()
            )

            // ── Top overlay: status bar ──────────────────────
            SimulationStatusBar(
                state = state,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )

            // ── Bottom overlay: stop selector + ETA card ─────
            if (state.selectedVehicleId != null) {
                val vehicle = state.vehicles.find { it.id == state.selectedVehicleId }
                val route = state.routes.find { it.id == vehicle?.routeId }

                // Resolve destination stop name for the ETA card
                val destinationStopName = if (state.selectedStopId != null && route != null) {
                    route.stops.find { it.id == state.selectedStopId }?.name
                } else {
                    // Default: next stop name
                    if (vehicle != null && route != null && route.stops.isNotEmpty()) {
                        val nextIdx = (vehicle.currentStopIndex + 1) % route.stops.size
                        route.stops[nextIdx].name + " (next)"
                    } else null
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 88.dp, bottom = 12.dp)
                ) {
                    // Stop selector chips (Phase 5)
                    if (route != null) {
                        StopSelector(
                            route = route,
                            selectedStopId = state.selectedStopId,
                            onStopSelected = onStopSelected,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    // ETA card
                    EtaCard(
                        eta = state.etaMinutes,
                        vehicle = vehicle,
                        routeName = route?.name ?: "",
                        destinationStopName = destinationStopName
                    )
                }
            }
        }
    }
}
