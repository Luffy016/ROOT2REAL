package io.github.luffy016.roottoreal.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.luffy016.roottoreal.R

// Design system: dark minimal / Swiss (ui-ux-pro-max "dark technical" palette).
// Slate surfaces, one green accent for done/primary actions, amber for attention.
// Contrast on Background: Ink 17:1, Muted 6.9:1, Signal 8.6:1, Amber 8.3:1 (all >= 4.5:1).
val Background = Color(0xFF0F172A)
val Card = Color(0xFF1B2336)
val CardRaised = Color(0xFF272F42)
val Border = Color(0xFF334155)
val Ink = Color(0xFFF8FAFC)
val Muted = Color(0xFF94A3B8)
val Signal = Color(0xFF22C55E)   // done / primary action
val Amber = Color(0xFFF59E0B)    // left over / attention
val Danger = Color(0xFFEF4444)

private val colors = darkColorScheme(
    primary = Signal,
    onPrimary = Background,
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFBBF7D0),
    secondary = Signal,
    secondaryContainer = Color(0xFF173A2A),
    onSecondaryContainer = Signal,
    tertiary = Amber,
    background = Background,
    onBackground = Ink,
    surface = Background,
    onSurface = Ink,
    surfaceVariant = CardRaised,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Card,
    surfaceContainer = Card,
    surfaceContainerHigh = CardRaised,
    // Must differ from surfaceVariant: contentColorFor() matches by value and would pick the muted text colour.
    surfaceContainerHighest = Color(0xFF232B3E),
    outline = Border,
    outlineVariant = Border,
    error = Danger,
    onError = Color.White,
)

private fun inter(weight: Int) = Font(R.font.inter, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700))

private fun t(size: Int, weight: Int, line: Int, track: Double = 0.0) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, fontWeight = FontWeight(weight), lineHeight = line.sp, letterSpacing = track.sp)

/** One type scale for the whole app; screens use MaterialTheme.typography, never raw sp. */
private val type = Typography(
    displaySmall = t(36, 700, 44, -0.5),
    headlineMedium = t(28, 700, 36, -0.3),
    headlineSmall = t(24, 600, 32),
    titleLarge = t(20, 600, 28),
    titleMedium = t(17, 600, 24),
    titleSmall = t(15, 600, 20),
    bodyLarge = t(16, 400, 24),
    bodyMedium = t(15, 400, 22),
    bodySmall = t(13, 400, 18),
    labelLarge = t(14, 600, 20, 0.1),
    labelMedium = t(13, 500, 18, 0.2),
    labelSmall = t(12, 600, 16, 0.6),
)

/** Numbers (day counters, timers, points) use tabular monospace digits so they don't jitter. */
val DataStyle = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)

@Composable
fun RtrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
