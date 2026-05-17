package com.yatrimitra.app.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Yatri-Mitra Brand Color Palette
 *
 * Primary:   Deep green — represents eco-friendly transit
 * Secondary: Teal — accent for interactive elements
 * Surface:   Dark charcoal — premium dark-mode backdrop
 */

// ── Primary Palette ──────────────────────────────────────────────
val YatriGreen      = Color(0xFF2E7D32)
val YatriGreenLight = Color(0xFF60AD5E)
val YatriGreenDark  = Color(0xFF005005)

// ── Secondary Palette ────────────────────────────────────────────
val YatriTeal      = Color(0xFF00897B)
val YatriTealLight = Color(0xFF4DB6AC)
val YatriTealDark  = Color(0xFF005B4F)

// ── Surfaces & Backgrounds ──────────────────────────────────────
val SurfaceDark       = Color(0xFF0D0D12)
val SurfaceContainer  = Color(0xFF161620)
val SurfaceElevated   = Color(0xFF1E1E2E)

// ── On-Colors (text / icons on colored surfaces) ────────────────
val OnPrimary   = Color(0xFFFFFFFF)
val OnSecondary = Color(0xFFFFFFFF)
val OnSurface   = Color(0xFFE0E0E0)
val OnError     = Color(0xFFFFFFFF)

// ── Semantic Colors ─────────────────────────────────────────────
val ErrorRed   = Color(0xFFCF6679)
val WarningAmber = Color(0xFFFFB74D)
val SuccessGreen = Color(0xFF81C784)

// ── Route Colors (used for drawing routes on the canvas) ────────
val RouteGreen = Color(0xFF66BB6A)
val RouteCyan  = Color(0xFF4DD0E1)
val RouteAmber = Color(0xFFFFCA28)

// ══════════════════════════════════════════════════════════════════
// ── Phase A.2 — Premium Design Tokens ────────────────────────────
// ══════════════════════════════════════════════════════════════════

// ── Gradient Brushes ────────────────────────────────────────────
val GradientGreenBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF1B5E20), Color(0xFF00897B)),
    start = Offset.Zero,
    end = Offset.Infinite
)

val GradientDarkBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF0D0D14), Color(0xFF111122))
)

val GradientCardBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF161620), Color(0xFF1C1C2E)),
    start = Offset.Zero,
    end = Offset(1000f, 600f)
)

val GradientEtaBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF002200), Color(0xFF003B2E)),
    start = Offset.Zero,
    end = Offset(800f, 400f)
)

// ── Glassmorphism Tokens ────────────────────────────────────────
val GlassSurface     = Color(0xFF16161E).copy(alpha = 0.85f)
val GlassBorder      = Color.White.copy(alpha = 0.06f)
val GlassBorderLight = Color.White.copy(alpha = 0.12f)

// ── Accent Glow Colors ─────────────────────────────────────────
val GlowGreen  = Color(0xFF4CAF50).copy(alpha = 0.25f)
val GlowCyan   = Color(0xFF00BCD4).copy(alpha = 0.25f)
val GlowAmber  = Color(0xFFFFCA28).copy(alpha = 0.25f)

// ── Canvas Colors ───────────────────────────────────────────────
val CanvasGridDot       = Color.White.copy(alpha = 0.035f)
val CanvasTrailColor    = Color(0xFFFFD54F)
val CanvasTargetGlow    = Color(0xFF69F0AE)
val CanvasDashedLine    = Color.White.copy(alpha = 0.2f)
