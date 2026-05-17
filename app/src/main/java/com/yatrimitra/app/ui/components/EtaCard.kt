package com.yatrimitra.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.data.model.Vehicle
import com.yatrimitra.app.ui.theme.GlassBorderLight
import com.yatrimitra.app.ui.theme.GlassSurface
import com.yatrimitra.app.ui.theme.SuccessGreen
import com.yatrimitra.app.ui.theme.WarningAmber

/**
 * ETA Card with Glassmorphism Styling
 *
 * Shows real-time ETA, destination stop name, and speed.
 * Changes color based on ETA urgency:
 * - Green: > 5 min (plenty of time)
 * - Amber: 2–5 min (arriving soon)
 * - Bright green: < 2 min (almost here)
 */
@Composable
fun EtaCard(
    eta: Float,
    vehicle: Vehicle?,
    routeName: String,
    destinationStopName: String? = null,
    modifier: Modifier = Modifier
) {
    if (vehicle == null) return

    val urgencyColor = when {
        eta < 2f  -> SuccessGreen
        eta < 5f  -> WarningAmber
        else      -> MaterialTheme.colorScheme.primary
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ),
        color = GlassSurface,
        borderColor = urgencyColor.copy(alpha = 0.15f),
        shape = RoundedCornerShape(18.dp),
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vehicle #${vehicle.id}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = routeName,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // ETA display
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = urgencyColor,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = if (eta < 0.5f) "Arriving" else "${"%.1f".format(eta)}",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = urgencyColor
                )
                if (eta >= 0.5f) {
                    Text(
                        text = " min",
                        style = MaterialTheme.typography.titleMedium,
                        color = urgencyColor.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Destination stop
            if (destinationStopName != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = urgencyColor.copy(alpha = 0.6f),
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "To: $destinationStopName",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            // Speed info
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = "${"%.0f".format(vehicle.speed)} km/h",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }
        }
    }
}
