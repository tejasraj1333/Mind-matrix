package com.yatrimitra.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.data.SampleData
import com.yatrimitra.app.data.model.Route
import com.yatrimitra.app.ui.theme.GlassBorderLight

/**
 * Phase B.3 — Enhanced Route Card with Gradient Accent Bar
 *
 * A premium-feeling route card featuring:
 * - Vertical gradient accent bar (route color → dark) on the left
 * - Glassmorphism background
 * - Animated pulse glow on the accent bar when vehicles are active
 * - Route stats: name, stops, distance
 * - Active vehicle count badge
 */
@Composable
fun RouteCard(
    route: Route,
    vehicleCount: Int = 0,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    // Pulse animation for active routes
    val hasActiveVehicles = vehicleCount > 0
    val infiniteTransition = rememberInfiniteTransition(label = "routePulse${route.id}")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = if (hasActiveVehicles) 0.7f else 0.5f,
        targetValue = if (hasActiveVehicles) 1f else 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "accentPulse"
    )

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        borderColor = if (isSelected) route.color.copy(alpha = 0.3f) else GlassBorderLight,
        shape = RoundedCornerShape(16.dp),
        elevation = if (isSelected) 6.dp else 2.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            // ── Gradient accent bar ──────────────────────────
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                route.color.copy(alpha = pulseAlpha),
                                route.color.copy(alpha = pulseAlpha * 0.3f)
                            )
                        )
                    )
            )

            Spacer(Modifier.width(14.dp))

            // ── Route info ───────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 14.dp)
            ) {
                Text(
                    text = route.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.95f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${route.stops.size} stops  •  ${"%.1f".format(SampleData.routeLengthKm(route))} km",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
                if (vehicleCount > 0) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "$vehicleCount vehicle${if (vehicleCount > 1) "s" else ""} active",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = route.color
                    )
                }
            }

            // ── Arrow indicator ──────────────────────────────
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "View route",
                tint = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    }
}
