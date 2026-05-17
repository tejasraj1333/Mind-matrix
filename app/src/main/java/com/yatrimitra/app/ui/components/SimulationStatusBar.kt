package com.yatrimitra.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.data.model.SimulationState
import com.yatrimitra.app.ui.theme.GlassBorderLight
import com.yatrimitra.app.ui.theme.SuccessGreen
import com.yatrimitra.app.ui.theme.WarningAmber

/**
 * Status bar component with glassmorphism styling.
 * Shows simulation metrics: status, elapsed time, vehicle count, avg speed.
 */
@Composable
fun SimulationStatusBar(
    state: SimulationState,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        borderColor = GlassBorderLight,
        shape = RoundedCornerShape(14.dp),
        elevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricItem(
                label = "Status",
                value = if (state.isRunning) "▶ Live" else "⏸ Paused",
                valueColor = if (state.isRunning) SuccessGreen else WarningAmber
            )
            MetricItem(
                label = "Time",
                value = formatElapsedTime(state.elapsedTimeMs)
            )
            MetricItem(
                label = "Vehicles",
                value = "${state.vehicles.size}"
            )
            MetricItem(
                label = "Avg Speed",
                value = "${"%.0f".format(state.averageSpeed)} km/h"
            )
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    valueColor: Color = Color.White.copy(alpha = 0.9f)
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

/**
 * Formats elapsed milliseconds to MM:SS display.
 */
private fun formatElapsedTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
