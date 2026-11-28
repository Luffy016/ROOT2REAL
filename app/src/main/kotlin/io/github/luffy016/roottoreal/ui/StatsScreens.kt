package io.github.luffy016.roottoreal.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.luffy016.roottoreal.TodayUi
import io.github.luffy016.roottoreal.data.Repo
import io.github.luffy016.rtr.Attempt
import io.github.luffy016.rtr.DayRecord
import io.github.luffy016.rtr.DayResult
import io.github.luffy016.rtr.DayStatus
import io.github.luffy016.rtr.Grade
import io.github.luffy016.rtr.Mastery
import io.github.luffy016.rtr.MasteryRules
import io.github.luffy016.rtr.Occurrences
import io.github.luffy016.rtr.SrScheduler
import io.github.luffy016.rtr.Streaks
import io.github.luffy016.rtr.Xp
import java.time.LocalDate

@Composable
private fun Stat(label: String, value: String, note: String? = null) {
    androidx.compose.material3.Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 2.dp))
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

private fun records(rows: List<io.github.luffy016.roottoreal.data.DayRecordEntity>) =
    rows.map { DayRecord(LocalDate.parse(it.logicalDate), it.day, DayResult.valueOf(it.result), it.requiredDone, it.requiredTotal) }

/** XP and streaks only: motivation, never progress or mastery (07 §1). */
@Composable
fun ChampionshipScreen(repo: Repo, ui: TodayUi?, modifier: Modifier) {
    if (ui == null) return EmptyState(modifier, "No rewards yet", "Points and streaks start when you add a roadmap.")
    val xp by repo.xpFlow().collectAsState(emptyList())
    val days by repo.daysFlow(ui.active.enrollment.id).collectAsState(emptyList())
    val total = xp.sumOf { it.amount }
    val level = Xp.level(total)
    val titles = ui.active.settings.scoring.levelTitles
    val today = ui.active.today().toString()
    val recs = records(days)
    val freezes = ui.active.settings.streak.freezes
    LazyColumn(modifier.padding(horizontal = 16.dp)) {
        item {
            Text("You earn points (XP) for finishing tasks, answering questions and focusing. Points raise your level. They show effort, not skill.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            Stat("Level", "$level", Xp.levelTitle(level, titles))
            val from = Xp.xpForLevel(level); val to = Xp.xpForLevel(level + 1)
            LinearProgressIndicator(progress = { (total - from).toFloat() / (to - from) }, modifier = Modifier.fillMaxWidth())
            Text("$total points · ${to - total} more to reach level ${level + 1}", style = MaterialTheme.typography.bodySmall)
            Row {
                Column(Modifier.weight(1f)) { Stat("Points today", "${xp.filter { it.logicalDate == today }.sumOf { it.amount }}") }
                Column(Modifier.weight(1f)) { Stat("Day streak", "${Streaks.current(recs, freezes)}", "days in a row with everything done · best ${Streaks.longest(recs, freezes)}") }
            }
            HorizontalDivider()
            Text("HISTORY", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
        }
        items(xp.reversed().take(100), key = { it.id }) { x ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text(x.reason, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text("${if (x.amount >= 0) "+" else ""}${x.amount}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Progress, performance and mastery, each from its own records (PRG-03). */
@Composable
fun ProgressScreen(repo: Repo, ui: TodayUi?, modifier: Modifier) {
    if (ui == null) return EmptyState(modifier, "No stats yet", "Your progress shows up here once you've started.")
    val e = ui.active.enrollment.id
    val progress by repo.progressFlow(e).collectAsState(emptyList())
    val days by repo.daysFlow(e).collectAsState(emptyList())
    val attempts by repo.attemptsFlow(e).collectAsState(emptyList())
    val r = ui.active.roadmap; val n = r.roadmap!!.durationDays
    val requiredKeys = remember(r) {
        r.days.flatMap { d -> d.tasks.filter { it.priority == "required" }.map { it.id } } +
            r.routines.filter { it.priority == "required" }.flatMap { rt -> Occurrences.daysFor(rt, n).map { "${rt.id}@$it" } }
    }
    val done = progress.filter { it.state == "COMPLETED" }.map { it.instanceKey }.toSet()
    val requiredDone = requiredKeys.count { it in done }
    val dayNow = (ui.mission.status as? DayStatus.Journey)?.day
    val first = attempts.groupBy { it.cardKey }.mapValues { it.value.first() }
    val today = ui.active.today()
    val mastery = remember(attempts) {
        val sr = SrScheduler(ui.active.settings.quiz.spacedRepetition.preset, ui.active.settings.quiz.spacedRepetition.maxIntervalDays)
        attempts.groupBy { it.cardKey }.map { (k, list) ->
            val at = list.map { Attempt(LocalDate.parse(it.logicalDate), Grade.valueOf(it.grade), it.scheduling) }
            MasteryRules.classify(at, sr.replay(k, at), today)
        }.groupingBy { it }.eachCount()
    }
    val totalCards = r.questions.sumOf { if (it.reverse != null) 2L else 1L }
    val recs = records(days)
    var details by remember { mutableStateOf(false) }
    val mastered = (mastery[Mastery.MASTERED] ?: 0) + (mastery[Mastery.PROFICIENT] ?: 0)
    LazyColumn(modifier.padding(horizontal = 16.dp)) {
        item {
            // Three headline numbers in plain words; everything else is one tap away.
            Stat("Plan finished", "${if (requiredKeys.isEmpty()) 0 else requiredDone * 100 / requiredKeys.size}%", "$requiredDone of ${requiredKeys.size} tasks done${dayNow?.let { " · day $it of $n" } ?: ""}")
            Stat("Days fully done", "${recs.count { it.result == DayResult.COMPLETE }}",
                "${recs.count { it.result == DayResult.PARTIAL }} partly done · ${recs.count { it.result == DayResult.MISSED }} missed")
            Stat("Practice", if (first.isEmpty()) "Not started" else "${first.values.count { it.correct } * 100 / first.size}% right",
                if (attempts.isEmpty()) "Try the Practice tab" else "$mastered of $totalCards questions remembered well")
            TextButton(onClick = { details = !details }) { Text(if (details) "Hide details" else "More details") }
            if (details) {
                Stat("Left-over tasks", "${progress.count { it.state == "BACKLOG" }}", "tasks you didn't finish; they wait for a catch-up day")
                Stat("How well you remember", "${mastery[Mastery.MASTERED] ?: 0} solid",
                    "Good: ${mastery[Mastery.PROFICIENT] ?: 0} · Getting there: ${mastery[Mastery.FAMILIAR] ?: 0} · Still learning: ${mastery[Mastery.LEARNING] ?: 0} · Not tried yet: ${totalCards - mastery.values.sum()}")
                Stat("Answers given", "${attempts.size}")
                HorizontalDivider()
                Text("DAY BY DAY", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
            }
        }
        if (details) items(days.reversed(), key = { it.logicalDate }) { d ->
            val word = mapOf("COMPLETE" to "done", "PARTIAL" to "partly done", "MISSED" to "missed", "REST" to "rest", "PAUSED" to "paused",
                "BEFORE_ENROLLMENT" to "before you joined", "MAINTENANCE" to "done")[d.result] ?: d.result.lowercase()
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("${friendlyDate(LocalDate.parse(d.logicalDate))}${d.day?.let { " · day $it" } ?: ""}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text("$word${if (d.requiredTotal > 0) " (${d.requiredDone}/${d.requiredTotal})" else ""}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
