package com.yatrimitra.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yatrimitra.app.ui.theme.GlassBorder
import com.yatrimitra.app.ui.theme.GlassSurface

/**
 * Phase A.3 — Glassmorphism Surface Component
 *
 * A reusable composable that renders a semi-transparent card with a
 * subtle frosted-glass look: low-alpha surface + thin white border.
 *
 * Used across the app for: status bar, ETA card, route cards,
 * and bottom sheet content to create visual depth and premium feel.
 *
 * @param modifier Layout modifiers
 * @param color Background color (default: GlassSurface with 85% alpha)
 * @param borderColor Border tint (default: 6% white)
 * @param shape Corner shape (default: 20dp rounded)
 * @param elevation Shadow elevation
 * @param content Content slot
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    color: Color = GlassSurface,
    borderColor: Color = GlassBorder,
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevation
    ) {
        Box(content = content)
    }
}
