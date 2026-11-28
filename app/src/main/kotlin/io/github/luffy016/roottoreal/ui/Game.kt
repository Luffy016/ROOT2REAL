package io.github.luffy016.roottoreal.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Button
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.luffy016.roottoreal.R
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.luffy016.rtr.Xp

/** Generic rank ladder (subject-agnostic); a roadmap's own levelTitles win when present. */
private val RANKS = listOf("Initiate", "Apprentice", "Adept", "Seeker", "Specialist", "Veteran", "Expert", "Master", "Grandmaster", "Legend")

fun rankFor(level: Int, titles: List<String>): String =
    Xp.levelTitle(level, titles) ?: RANKS[minOf(RANKS.lastIndex, (level - 1) / 4)]

@Composable
fun LevelBadge(level: Int, size: Int = 56) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Gold.copy(alpha = 0.35f), Card)))
            .border(2.dp, Gold, CircleShape)
            .semantics { contentDescription = "Level $level" },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("LV", style = MaterialTheme.typography.labelSmall, color = Gold)
            Text("$level", style = MaterialTheme.typography.titleLarge, color = Ink)
        }
    }
}

/** Gold XP bar that animates when points are earned. */
@Composable
fun XpBar(total: Int, modifier: Modifier = Modifier) {
    val level = Xp.level(total)
    val from = Xp.xpForLevel(level); val to = Xp.xpForLevel(level + 1)
    val target = (total - from).toFloat() / (to - from)
    val p by animateFloatAsState(target, tween(700, easing = FastOutSlowInEasing), label = "xp")
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Border)) {
            Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).height(10.dp).clip(RoundedCornerShape(5.dp))
                .background(Brush.horizontalGradient(listOf(Ember, Gold))))
        }
        Text("$total XP · ${to - total} to level ${level + 1}", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun StreakFlame(days: Int, lit: Boolean = true) {
    // Grey until today's first quest is done, like Duolingo: the streak is safe only once the flame is lit.
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {
        contentDescription = "$days-day streak" + if (lit) "" else ", not yet kept today"
    }) {
        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = if (days > 0 && lit) Ember else Muted, modifier = Modifier.size(20.dp))
        Text("$days-day streak", style = MaterialTheme.typography.labelLarge, color = if (days > 0 && lit) Ink else Muted, modifier = Modifier.padding(start = 4.dp))
    }
}

/** Hero banner: who you are in the game, at a glance. */
@Composable
fun HeroBanner(total: Int, streak: Int, titles: List<String>, lit: Boolean = true) {
    val level = Xp.level(total)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LevelBadge(level)
        Column(Modifier.weight(1f)) {
            // Stacked, not side by side: long rank names wrapped mid-word next to the streak.
            Text(rankFor(level, titles), style = MaterialTheme.typography.titleLarge, color = Gold, maxLines = 1)
            StreakFlame(streak, lit)
            XpBar(total, Modifier.padding(top = 6.dp))
        }
    }
}

/** Full-screen celebration: rotating torch rays, falling embers, the mascot, and the new level popping in. */
@Composable
fun LevelUpScreen(level: Int, rank: String, newRank: Boolean, onDone: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
    }
    val time = rememberInfiniteTransition(label = "lv")
    val spin by time.animateFloat(0f, 360f, infiniteRepeatable(tween(24_000, easing = LinearEasing)), label = "spin")
    val fall by time.animateFloat(0f, 1f, infiniteRepeatable(tween(4_000, easing = LinearEasing)), label = "fall")
    val bob by time.animateFloat(-10f, 10f, infiniteRepeatable(tween(1_300), RepeatMode.Reverse), label = "bob")
    val embers = remember { List(70) { Spark(Random.nextFloat(), Random.nextFloat(), 0.5f + Random.nextFloat(), 2f + Random.nextFloat() * 4f, listOf(Gold, Ember, Amber, Emerald)[it % 4]) } }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF2A2036), Background))), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                rotate(spin, center) {
                    for (i in 0 until 12) drawArc(Gold.copy(alpha = 0.07f), i * 30f, 12f, true,
                        topLeft = Offset(center.x - size.maxDimension, center.y - size.maxDimension), size = Size(size.maxDimension * 2, size.maxDimension * 2))
                }
                embers.forEach { e ->
                    val y = ((fall * e.speed + e.phase) % 1f) * size.height
                    val x = e.x * size.width + sin((fall * 6.283f * 2) + e.phase * 10) * 18f
                    drawCircle(e.color.copy(alpha = 0.8f), radius = e.r, center = Offset(x, y))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Image(painterResource(R.drawable.mascot), contentDescription = null, modifier = Modifier.size(140.dp).offset(y = bob.dp))
                Text("LEVEL UP!", style = MaterialTheme.typography.displaySmall, color = Gold, modifier = Modifier.padding(top = 8.dp))
                Box(Modifier.padding(vertical = 20.dp).scale(pop.value)) { LevelBadge(level, 120) }
                Text(if (newRank) "New rank unlocked" else "Rank", style = MaterialTheme.typography.labelSmall, color = if (newRank) Emerald else Muted)
                Text(rank, style = MaterialTheme.typography.headlineMedium, color = Ink, textAlign = TextAlign.Center)
                Text("Every quest you clear makes you stronger. Keep climbing.", style = MaterialTheme.typography.bodyMedium, color = Muted,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
                Button(onClick = onDone, modifier = Modifier.padding(top = 28.dp).fillMaxWidth().heightIn(min = 52.dp)) { Text("Onward") }
            }
        }
    }
}

private class Spark(val x: Float, val phase: Float, val speed: Float, val r: Float, val color: Color)
