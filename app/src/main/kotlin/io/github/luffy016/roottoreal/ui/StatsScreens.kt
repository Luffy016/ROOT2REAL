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
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = DataStyle)
        note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

private fun records(rows: List<io.github.luffy016.roottoreal.data.DayRecordEntity>) =
    rows.map { DayRecord(LocalDate.parse(it.logicalDate), it.day, DayResult.valueOf(it.result), it.requiredDone, it.requiredTotal) }

/** XP and streaks only: motivation, never progress or mastery (07 §1). */
@Composable
fun ChampionshipScreen(repo: Repo, ui: TodayUi?, modifier: Modifier) {
    if (ui == null) return EmptyState(modifier, "No roadmap active", "XP and streaks start with your first roadmap.")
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
            Stat("Level", "$level", Xp.levelTitle(level, titles))
            val from = Xp.xpForLevel(level); val to = Xp.xpForLevel(level + 1)
            LinearProgressIndicator(progress = { (total - from).toFloat() / (to - from) }, modifier = Modifier.fillMaxWidth())
            Text("$total XP · ${to - total} to level ${level + 1}", style = MaterialTheme.typography.bodySmall)
            Row {
                Column(Modifier.weight(1f)) { Stat("XP today", "${xp.filter { it.logicalDate == today }.sumOf { it.amount }}") }
                Column(Modifier.weight(1f)) { Stat("Streak", "${Streaks.current(recs, freezes)}", "best ${Streaks.longest(recs, freezes)}") }
            }
            Stat("Best daily score", days.maxOfOrNull { it.score }?.takeIf { it >= 0 }?.toString() ?: "—")
            HorizontalDivider()
            Text("XP LEDGER", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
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
    if (ui == null) return EmptyState(modifier, "No roadmap active", "Statistics appear once you've started.")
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
    LazyColumn(modifier.padding(horizontal = 16.dp)) {
        item {
            Stat("Roadmap completion", "${if (requiredKeys.isEmpty()) 0 else requiredDone * 100 / requiredKeys.size}%", "$requiredDone of ${requiredKeys.size} required tasks")
            Stat("Current day", dayNow?.let { "$it / $n" } ?: "—")
            Stat("Backlog", "${progress.count { it.state == "BACKLOG" }}", "tasks waiting for a buffer day")
            Stat("Recall accuracy", if (first.isEmpty()) "—" else "${first.values.count { it.correct } * 100 / first.size}%", "first answer per card · ${attempts.size} answers in total")
            Stat("Mastery", "${mastery[Mastery.MASTERED] ?: 0} mastered",
                "Proficient ${mastery[Mastery.PROFICIENT] ?: 0} · Familiar ${mastery[Mastery.FAMILIAR] ?: 0} · Learning ${mastery[Mastery.LEARNING] ?: 0} · Not assessed ${totalCards - mastery.values.sum()}")
            Stat("Days", "${recs.count { it.result == DayResult.COMPLETE }} complete",
                "${recs.count { it.result == DayResult.PARTIAL }} partial · ${recs.count { it.result == DayResult.MISSED }} missed · ${recs.count { it.result == DayResult.REST }} rest")
            HorizontalDivider()
            Text("DAY HISTORY", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 12.dp))
        }
        items(days.reversed(), key = { it.logicalDate }) { d ->
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("${d.logicalDate}  ${d.day?.let { "day $it" } ?: ""}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text("${d.result.lowercase()} ${if (d.requiredTotal > 0) "${d.requiredDone}/${d.requiredTotal}" else ""}${if (d.score >= 0) " · ${d.score}" else ""}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
