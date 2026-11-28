package io.github.luffy016.roottoreal.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.luffy016.roottoreal.R

// "Dungeon" design system: obsidian surfaces, torch-gold accent, emerald = cleared, crimson = boss gate.
// Contrast on Background: Ink 17:1, Muted 7.6:1, Gold 11:1, Emerald 10:1, Amber 9:1 (all >= 4.5:1).
val Background = Color(0xFF0C0A12)
val Card = Color(0xFF17131F)
val CardRaised = Color(0xFF221C2E)
val Border = Color(0xFF3A3148)
val Ink = Color(0xFFF4EEE3)      // parchment white
val Muted = Color(0xFFA9A0B8)
val Gold = Color(0xFFF5B942)     // primary: XP, level, current floor
val Ember = Color(0xFFF97316)    // streak flame
val Emerald = Color(0xFF34D399)  // cleared / done
val Amber = Color(0xFFFBBF24)    // left over / attention
val Crimson = Color(0xFFF43F5E)  // boss gate / danger
val Signal = Emerald             // kept name: "done" colour used across screens

/** Corner radii, one per level of hierarchy: controls and chips, cards and rows, the one hero panel per screen. */
object Radius { val Small = 10.dp; val Medium = 16.dp; val Large = 24.dp }

/** Subtle torchlight glow behind hero cards. */
val TorchGlow = Brush.verticalGradient(listOf(Color(0xFF2A2036), Card))

private val colors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF1A1206),
    primaryContainer = Color(0xFF3A2A0E),
    onPrimaryContainer = Gold,
    secondary = Gold, // nav bar selected label
    secondaryContainer = Color(0xFF3A2A0E),
    onSecondaryContainer = Gold,
    tertiary = Ember,
    background = Background,
    onBackground = Ink,
    surface = Background,
    onSurface = Ink,
    surfaceVariant = CardRaised,
    onSurfaceVariant = Muted,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Card,
    surfaceContainer = Card,
    surfaceContainerHigh = Color(0xFF1D1827),
    // Must differ from surfaceVariant: contentColorFor() matches by value and would pick the muted text colour.
    surfaceContainerHighest = Color(0xFF1F1A2A),
    outline = Border,
    outlineVariant = Border,
    error = Crimson,
    onError = Color.White,
)

private fun inter(weight: Int) = Font(R.font.inter, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private fun cinzel(weight: Int) = Font(R.font.cinzel, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700))
/** Carved-stone display face for headings only; body text stays in Inter for readability. */
val Carved = FontFamily(cinzel(600), cinzel(700), cinzel(800))

private fun t(family: FontFamily, size: Int, weight: Int, line: Int, track: Double = 0.0) =
    TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = FontWeight(weight), lineHeight = line.sp, letterSpacing = track.sp)

/** One type scale for the whole app; screens use MaterialTheme.typography, never raw sp. */
private val type = Typography(
    displaySmall = t(Carved, 34, 800, 42),
    headlineMedium = t(Carved, 26, 700, 34),
    headlineSmall = t(Carved, 22, 700, 30),
    titleLarge = t(Carved, 19, 700, 26),
    titleMedium = t(Inter, 17, 600, 24),
    titleSmall = t(Inter, 15, 600, 20),
    bodyLarge = t(Inter, 16, 400, 24),
    bodyMedium = t(Inter, 15, 400, 22),
    bodySmall = t(Inter, 13, 400, 18),
    labelLarge = t(Inter, 14, 600, 20, 0.1),
    labelMedium = t(Inter, 13, 500, 18, 0.2),
    labelSmall = t(Inter, 12, 700, 16, 1.0),
)

/** Numbers (day counters, timers, points) use tabular monospace digits so they don't jitter. */
val DataStyle = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)

@Composable
fun RtrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
