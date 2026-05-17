package com.yatrimitra.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.data.model.Route
import com.yatrimitra.app.data.model.Stop

/**
 * Task 5.3 — Stop Selector Component
 *
 * Displays a horizontally scrollable row of filter chips,
 * one per stop on the selected vehicle's route.
 * Tapping a stop sets it as the ETA destination.
 *
 * Visual feedback:
 * - Selected chip: filled with route color
 * - Unselected chips: outlined with subtle route color border
 * - Smooth color animation on selection change
 */
@Composable
fun StopSelector(
    route: Route,
    selectedStopId: Int?,
    onStopSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = route.color.copy(alpha = 0.8f),
                modifier = Modifier.padding(end = 6.dp)
            )
            Text(
                text = "Destination",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        Spacer(Modifier.height(6.dp))

        // Scrollable chip row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            route.stops.forEach { stop ->
                StopChip(
                    stop = stop,
                    routeColor = route.color,
                    isSelected = stop.id == selectedStopId,
                    onClick = {
                        // Toggle: tap again to deselect
                        if (stop.id == selectedStopId) {
                            onStopSelected(null)
                        } else {
                            onStopSelected(stop.id)
                        }
                    }
                )
            }
        }
    }
}

/**
 * Individual stop chip with animated selection state.
 */
@Composable
private fun StopChip(
    stop: Stop,
    routeColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) routeColor.copy(alpha = 0.85f)
                      else Color.Transparent,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chipColor"
    )

    val labelColor by animateColorAsState(
        targetValue = if (isSelected) Color.White
                      else Color.White.copy(alpha = 0.7f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "labelColor"
    )

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = stop.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = labelColor
            )
        },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) routeColor else routeColor.copy(alpha = 0.3f)
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            selectedContainerColor = containerColor
        )
    )
}
