package com.yatrimitra.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.data.model.SimulationState
import com.yatrimitra.app.ui.components.RouteCard
import com.yatrimitra.app.ui.components.RouteMapCanvas
import com.yatrimitra.app.ui.components.SimulationStatusBar
import kotlinx.coroutines.delay

/**
 * Phase B — Redesigned Home Screen
 *
 * Features:
 * - Hero mini-map preview at the top (B.1) — tappable to open full map
 * - Glassmorphism status bar with animated metrics
 * - Enhanced route cards with gradient accent bars (B.3)
 * - Staggered entry animation for list items (B.4)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: SimulationState,
    onToggle: () -> Unit,
    onRouteClick: (Int) -> Unit,
    onOpenMap: () -> Unit
) {
    // ── Staggered animation state (Phase B.4) ────────────────
    val visibleItems = remember { mutableStateListOf<Int>() }
    val totalItems = state.routes.size + 3 // hero + status + header + routes
    LaunchedEffect(Unit) {
        for (i in 0 until totalItems) {
            delay(80L)
            visibleItems.add(i)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Yatri-Mitra",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary
                ),
                actions = {
                    IconButton(onClick = onOpenMap) {
                        Icon(
                            Icons.Default.Map,
                            contentDescription = "Open Map",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onToggle,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Default.Pause
                                  else Icons.Default.PlayArrow,
                    contentDescription = null
                )
                Text(
                    text = if (state.isRunning) "Pause" else "Start",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            // ── Hero Map Preview (Phase B.1) ─────────────────
            item {
                StaggeredItem(index = 0, visibleItems = visibleItems) {
                    HeroMapPreview(
                        state = state,
                        onClick = onOpenMap
                    )
                }
            }

            // ── Status bar ───────────────────────────────────
            item {
                StaggeredItem(index = 1, visibleItems = visibleItems) {
                    SimulationStatusBar(state = state)
                }
            }

            // ── Section header ───────────────────────────────
            item {
                StaggeredItem(index = 2, visibleItems = visibleItems) {
                    Text(
                        text = "Transit Routes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // ── Route cards ──────────────────────────────────
            itemsIndexed(state.routes, key = { _, route -> route.id }) { index, route ->
                StaggeredItem(index = index + 3, visibleItems = visibleItems) {
                    val vehiclesOnRoute = state.vehicles.count { it.routeId == route.id }
                    RouteCard(
                        route = route,
                        vehicleCount = vehiclesOnRoute,
                        onClick = { onRouteClick(route.id) }
                    )
                }
            }

            // Bottom spacer for FAB clearance
            item { Spacer(Modifier.height(88.dp)) }
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// ── Sub-Components ────────────────────────────────────────────
// ═══════════════════════════════════════════════════════════════

/**
 * Phase B.1 — Hero Mini-Map Preview
 *
 * A compact, tappable canvas preview showing all routes with
 * animated vehicles. Has a gradient overlay with a "Tap to explore" CTA.
 */
@Composable
private fun HeroMapPreview(
    state: SimulationState,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        // Mini canvas
        RouteMapCanvas(
            routes = state.routes,
            vehicles = state.vehicles,
            selectedVehicleId = state.selectedVehicleId,
            modifier = Modifier.fillMaxSize()
        )

        // Gradient overlay at bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        // CTA text
        Text(
            text = "Tap to explore the live map →",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        )
    }
}

/**
 * Phase B.4 — Staggered entry animation wrapper.
 * Each item slides up and fades in with a sequential delay.
 */
@Composable
private fun StaggeredItem(
    index: Int,
    visibleItems: List<Int>,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = index in visibleItems,
        enter = slideInVertically(
            initialOffsetY = { it / 3 },
            animationSpec = tween(durationMillis = 400)
        ) + fadeIn(animationSpec = tween(durationMillis = 300))
    ) {
        content()
    }
}
