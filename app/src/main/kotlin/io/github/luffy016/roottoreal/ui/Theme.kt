package io.github.luffy016.roottoreal.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Signal = Color(0xFF3DDC84)   // done / active
val Amber = Color(0xFFFFB74D)    // carried / attention

private val colors = darkColorScheme(
    primary = Signal,
    onPrimary = Color(0xFF00210E),
    secondary = Signal,
    secondaryContainer = Color(0xFF1C3326),
    onSecondaryContainer = Signal,
    background = Color(0xFF0B0D10),
    surface = Color(0xFF0B0D10),
    surfaceVariant = Color(0xFF161A1F),
    onBackground = Color(0xFFE6E8EB),
    onSurface = Color(0xFFE6E8EB),
    onSurfaceVariant = Color(0xFF9AA3AD),
    outline = Color(0xFF2A3038),
)

/** Monospace is reserved for data: day counters, timers, XP. */
val DataStyle = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)

@Composable
fun RtrTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = Typography(), content = content)
}
