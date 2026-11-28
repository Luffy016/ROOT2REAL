package io.github.luffy016.roottoreal.ui

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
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
fun StreakFlame(days: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = if (days > 0) Ember else Muted, modifier = Modifier.size(20.dp))
        Text("$days-day streak", style = MaterialTheme.typography.labelLarge, color = if (days > 0) Ink else Muted, modifier = Modifier.padding(start = 4.dp))
    }
}

/** Hero banner: who you are in the game, at a glance. */
@Composable
fun HeroBanner(total: Int, streak: Int, titles: List<String>) {
    val level = Xp.level(total)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LevelBadge(level)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rankFor(level, titles), style = MaterialTheme.typography.titleLarge, color = Gold, modifier = Modifier.weight(1f))
                StreakFlame(streak)
            }
            XpBar(total, Modifier.padding(top = 6.dp))
        }
    }
}

/** Shows a level-up dialog once per new level reached (remembered across launches). */
@Composable
fun LevelUpWatcher(total: Int, titles: List<String>) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("ui", Context.MODE_PRIVATE) }
    val level = Xp.level(total)
    var shown by remember { mutableIntStateOf(prefs.getInt("level", level)) }
    LaunchedEffect(Unit) { if (!prefs.contains("level")) prefs.edit().putInt("level", level).apply() }
    if (level > shown) AlertDialog(
        onDismissRequest = { shown = level; prefs.edit().putInt("level", level).apply() },
        icon = { LevelBadge(level, 72) },
        title = { Text("Level up!", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center) },
        text = { Text("You reached level $level: ${rankFor(level, titles)}. Keep clearing floors.", textAlign = TextAlign.Center) },
        confirmButton = { TextButton(onClick = { shown = level; prefs.edit().putInt("level", level).apply() }) { Text("Onward") } },
    )
}
