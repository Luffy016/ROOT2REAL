package io.github.luffy016.roottoreal.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import android.content.Context
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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

/**
 * A look: palette plus heading style. Three are offered in Settings (Quiet Dungeon, Starlight, Daylight).
 * Semantic roles stay the same in every look: highlight = XP / you / next, done = cleared, boss = gates, flame = streak.
 * Contrast on the background is >= 4.5:1 for ink, muted, highlight, done, warn and boss in all three.
 */
data class Look(
    val key: String, val name: String, val blurb: String, val dark: Boolean,
    val bg: Color, val card: Color, val raised: Color, val border: Color, val ink: Color, val muted: Color,
    val highlight: Color, val onHighlight: Color, val flame: Color, val done: Color, val warn: Color, val boss: Color,
    val glow: Color, val doneSurface: Color,
    /** Carved display face on the floor title and big moments; plain headings otherwise. */
    val carved: Boolean,
)

object Looks {
    val Quiet = Look("quiet", "Quiet Dungeon", "The dungeon, toned down: softer gold, calmer colours, carved type only on floor titles.", true,
        bg = Color(0xFF0F0E14), card = Color(0xFF17151D), raised = Color(0xFF1F1C27), border = Color(0xFF2E2A38),
        ink = Color(0xFFEEE9DF), muted = Color(0xFFA39DB0), highlight = Color(0xFFD9B062), onHighlight = Color(0xFF1A1206),
        flame = Color(0xFFE58A4E), done = Color(0xFF52C496), warn = Color(0xFFD9B860), boss = Color(0xFFE3667A),
        glow = Color(0xFF221D2B), doneSurface = Color(0xFF12241C), carved = true)
    val Starlight = Look("starlight", "Starlight", "SWIGO's colours: calm midnight blue with a soft teal accent and plain headings.", true,
        bg = Color(0xFF10131F), card = Color(0xFF171B2C), raised = Color(0xFF1F2438), border = Color(0xFF2C3350),
        ink = Color(0xFFE7E8F2), muted = Color(0xFF9FA6C6), highlight = Color(0xFF7FD6D8), onHighlight = Color(0xFF0C1A1F),
        flame = Color(0xFFF2A35E), done = Color(0xFF6FD1A8), warn = Color(0xFFE9C46A), boss = Color(0xFFEF7389),
        glow = Color(0xFF1D2340), doneSurface = Color(0xFF12262A), carved = false)
    val Daylight = Look("daylight", "Daylight", "Light and airy: ink on soft white with an indigo accent. Easiest on the eyes by day.", false,
        bg = Color(0xFFF3F4F8), card = Color(0xFFFFFFFF), raised = Color(0xFFEEF0F6), border = Color(0xFFD9DCE6),
        ink = Color(0xFF1C2033), muted = Color(0xFF586078), highlight = Color(0xFF4652A8), onHighlight = Color(0xFFFFFFFF),
        flame = Color(0xFFC85A22), done = Color(0xFF1B7F57), warn = Color(0xFF946200), boss = Color(0xFFBE2F4A),
        glow = Color(0xFFE9ECF7), doneSurface = Color(0xFFE3F3EC), carved = false)
    val all = listOf(Quiet, Starlight, Daylight)

    /** Text size choices, applied on top of the phone's own font size. */
    val textScales = listOf(0.9f to "Smaller", 1f to "Default", 1.12f to "Larger")

    var look by mutableStateOf(Quiet)
    var textScale by mutableFloatStateOf(1f)

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences("ui", Context.MODE_PRIVATE)
        look = all.firstOrNull { it.key == p.getString("look", null) } ?: Quiet
        textScale = p.getFloat("textScale", 1f)
    }

    fun choose(ctx: Context, l: Look? = null, scale: Float? = null) {
        l?.let { look = it }; scale?.let { textScale = it }
        ctx.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putString("look", look.key).putFloat("textScale", textScale).apply()
    }
}

// Colour roles read the current look (snapshot state), so every screen follows a change at once.
val Background: Color get() = Looks.look.bg
val Card: Color get() = Looks.look.card
val CardRaised: Color get() = Looks.look.raised
val Border: Color get() = Looks.look.border
val Ink: Color get() = Looks.look.ink
val Muted: Color get() = Looks.look.muted
val Gold: Color get() = Looks.look.highlight      // highlight: XP, level, you, next
val Ember: Color get() = Looks.look.flame         // streak flame
val Emerald: Color get() = Looks.look.done        // cleared / done
val Amber: Color get() = Looks.look.warn          // left over / attention
val Crimson: Color get() = Looks.look.boss        // boss gate / danger
val Signal: Color get() = Emerald
val Glow: Color get() = Looks.look.glow
val DoneSurface: Color get() = Looks.look.doneSurface

/** Corner radii, one per level of hierarchy: controls and chips, cards and rows, the one hero panel per screen. */
object Radius { val Small = 10.dp; val Medium = 16.dp; val Large = 24.dp }

/** Subtle glow behind the hero panel. */
val TorchGlow: Brush get() = Brush.verticalGradient(listOf(Looks.look.glow, Looks.look.card))

private fun scheme(l: Look) = if (l.dark) darkColorScheme(
    primary = l.highlight, onPrimary = l.onHighlight, primaryContainer = l.raised, onPrimaryContainer = l.highlight,
    secondary = l.highlight, secondaryContainer = l.raised, onSecondaryContainer = l.highlight, tertiary = l.flame,
    background = l.bg, onBackground = l.ink, surface = l.bg, onSurface = l.ink, surfaceVariant = l.raised, onSurfaceVariant = l.muted,
    surfaceContainerLowest = l.bg, surfaceContainerLow = l.card, surfaceContainer = l.card, surfaceContainerHigh = l.raised,
    // Must differ from surfaceVariant: contentColorFor() matches by value and would pick the muted text colour.
    surfaceContainerHighest = l.raised.copy(red = (l.raised.red + 0.01f).coerceAtMost(1f)),
    outline = l.border, outlineVariant = l.border, error = l.boss, onError = Color.White,
) else lightColorScheme(
    primary = l.highlight, onPrimary = l.onHighlight, primaryContainer = l.raised, onPrimaryContainer = l.highlight,
    secondary = l.highlight, secondaryContainer = l.raised, onSecondaryContainer = l.highlight, tertiary = l.flame,
    background = l.bg, onBackground = l.ink, surface = l.bg, onSurface = l.ink, surfaceVariant = l.raised, onSurfaceVariant = l.muted,
    surfaceContainerLowest = l.card, surfaceContainerLow = l.card, surfaceContainer = l.card, surfaceContainerHigh = l.raised,
    surfaceContainerHighest = l.raised.copy(red = (l.raised.red - 0.01f).coerceAtLeast(0f)),
    outline = l.border, outlineVariant = l.border, error = l.boss, onError = Color.White,
)

private fun inter(weight: Int) = Font(R.font.inter, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private fun cinzel(weight: Int) = Font(R.font.cinzel, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700))
/** Carved-stone display face for headings only; body text stays in Inter for readability. */
val Carved = FontFamily(cinzel(600), cinzel(700), cinzel(800))

private fun t(family: FontFamily, size: Int, weight: Int, line: Int, track: Double = 0.0) =
    TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = FontWeight(weight), lineHeight = line.sp, letterSpacing = track.sp)

/** One type scale for the whole app; screens use MaterialTheme.typography, never raw sp. Calmer looks use plain headings. */
private fun type(carved: Boolean): Typography {
    val head = if (carved) Carved else Inter
    return Typography(
        displaySmall = t(head, if (carved) 32 else 30, if (carved) 800 else 700, 40),
        headlineMedium = t(head, if (carved) 24 else 24, 700, 32),
        headlineSmall = t(Inter, 20, 600, 28),
        titleLarge = t(Inter, 18, 600, 24),
        titleMedium = t(Inter, 16, 600, 22),
        titleSmall = t(Inter, 14, 600, 20),
        bodyLarge = t(Inter, 16, 400, 24),
        bodyMedium = t(Inter, 15, 400, 22),
        bodySmall = t(Inter, 13, 400, 18),
        labelLarge = t(Inter, 14, 600, 20, 0.1),
        labelMedium = t(Inter, 13, 500, 18, 0.2),
        labelSmall = t(Inter, 12, 600, 16, 0.4),
    )
}

/** Numbers (day counters, timers, points) use tabular monospace digits so they don't jitter. */
val DataStyle = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)

@Composable
fun RtrTheme(content: @Composable () -> Unit) {
    val l = Looks.look
    val d = LocalDensity.current
    MaterialTheme(colorScheme = scheme(l), typography = type(l.carved)) {
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * Looks.textScale), content = content)
    }
}
