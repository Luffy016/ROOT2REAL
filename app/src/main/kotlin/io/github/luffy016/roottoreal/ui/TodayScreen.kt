package io.github.luffy016.roottoreal.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.luffy016.roottoreal.TodayUi
import io.github.luffy016.rtr.DayStatus
import io.github.luffy016.rtr.MissionItem
import io.github.luffy016.rtr.TaskState
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun TodayScreen(ui: TodayUi, modifier: Modifier, onState: (MissionItem, TaskState) -> Unit, onCheck: (MissionItem, String) -> Unit, onFocus: () -> Unit) {
    val m = ui.mission
    val total = ui.active.roadmap.roadmap!!.durationDays
    val header = when (val s = m.status) {
        is DayStatus.Journey -> "Day ${s.day} of $total"
        is DayStatus.Maintenance -> "Plan complete · keeping sharp"
        DayStatus.Paused -> "Paused"
        DayStatus.NotStarted -> "Starts ${friendlyDate(ui.active.plan.startDate)}"
    }
    val counted = m.items.filter { it.task.priority == "required" }
    val done = counted.count { it.done }
    val left = counted.filter { !it.done && it.state != TaskState.SKIPPED }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val phase = (m.status as? DayStatus.Journey)?.let { s -> ui.active.roadmap.phases.firstOrNull { s.day in it.fromDay..it.toDay }?.title }
    // One plain sentence instead of numbers to decode.
    val status = when {
        counted.isEmpty() -> "Nothing you must do today."
        left.isEmpty() -> "All done for today. Nice work."
        done == 0 -> "${counted.size} things to do today · about ${duration(left.sumOf { it.task.durationMinutes })}"
        else -> "$done of ${counted.size} done · ${left.size} to go"
    }
    val dayNote = when (m.dayType) {
        "review" -> "Review day: go over this week and write it up."
        "assessment" -> "Checkpoint day: test yourself on this stage."
        "buffer" -> "Catch-up day: finish anything left over."
        "rest" -> "Rest day."
        else -> null
    }

    LazyColumn(modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            androidx.compose.material3.Card(shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text(friendlyDate(m.date), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                Text(header, style = MaterialTheme.typography.headlineMedium)
                listOfNotNull(phase, m.title).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (counted.isNotEmpty()) {
                    Spacer(Modifier.padding(6.dp))
                    LinearProgressIndicator(progress = { done.toFloat() / counted.size },
                        modifier = Modifier.fillMaxWidth().height(8.dp).semantics { contentDescription = status },
                        trackColor = Border, strokeCap = androidx.compose.ui.graphics.StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {})
                }
                Text(status, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp),
                    color = if (left.isEmpty() && counted.isNotEmpty()) Signal else MaterialTheme.colorScheme.onSurface)
                dayNote?.let { Text(it, color = Amber, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
                m.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp)) }
                androidx.compose.material3.FilledTonalButton(onClick = onFocus, modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 52.dp)) { Text("Start focus mode", maxLines = 1) }
            }
            }
            if (done == 0 && m.items.isNotEmpty()) Text("Tip: tap a task to see what to do and which video to watch.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
        }
        if (m.items.isEmpty()) item { Text("Nothing scheduled today. Enjoy the break.", Modifier.padding(vertical = 24.dp)) }
        items(m.items, key = { it.instanceKey }) { item ->
            TaskRow(ui, item, expanded = open == item.instanceKey, onToggleOpen = { open = if (open == item.instanceKey) null else item.instanceKey }, onState, onCheck)
        }
    }
}

@Composable
private fun TaskRow(ui: TodayUi, item: MissionItem, expanded: Boolean, onToggleOpen: () -> Unit, onState: (MissionItem, TaskState) -> Unit, onCheck: (MissionItem, String) -> Unit) {
    val t = item.task
    val checks = ui.checked[item.instanceKey].orEmpty()
    val mode = t.completion.mode
    // Completion is enforced per mode (TSK-02); recite completes itself from Daily Recite answers.
    val canComplete = when (mode) {
        "checklist" -> t.completion.checklist.all { it.id in checks }
        "recite" -> false
        else -> item.state != TaskState.LOCKED
    }
    val track = ui.active.roadmap.tracks.firstOrNull { it.id == t.track }?.title
    val dot = ui.active.roadmap.tracks.firstOrNull { it.id == t.track }?.color
        ?.let { runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: Muted
    androidx.compose.material3.Card(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = if (item.done) Background else Card)) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggleOpen).padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = item.done,
                enabled = item.done || canComplete,
                onCheckedChange = { onState(item, if (item.done) TaskState.AVAILABLE else TaskState.COMPLETED) },
            )
            Column(Modifier.weight(1f).padding(top = 4.dp)) {
                Text(
                    t.title, style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.state == TaskState.SKIPPED) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                val tags = listOfNotNull(
                    track,
                    duration(t.durationMinutes),
                    "optional".takeIf { t.priority == "optional" },
                    "left over from ${friendlyDate(ui.active.plan.startDate.plusDays(item.originDay - 1L))}".takeIf { item.carryCount > 0 || item.state == TaskState.BACKLOG },
                    "do the earlier task first".takeIf { item.state == TaskState.LOCKED },
                    "skipped".takeIf { item.state == TaskState.SKIPPED },
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    androidx.compose.foundation.layout.Box(Modifier.size(8.dp).background(dot, androidx.compose.foundation.shape.CircleShape))
                    Text(tags.joinToString(" · "), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 6.dp),
                        color = if (item.carryCount > 0) Amber else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (expanded) {
            val links = t.resources.mapNotNull { r ->
                when (r) {
                    is JsonPrimitive -> ui.active.roadmap.resources.firstOrNull { it.id == r.content }?.let { it.title to it.url }
                    is JsonObject -> r["title"]?.jsonPrimitive?.content?.let { it to r["url"]?.jsonPrimitive?.content }
                    else -> null
                }
            }
            Details(item, checks, links, onState, onCheck)
        }
    }
    }
}

@Composable
private fun Details(item: MissionItem, checks: Set<String>, links: List<Pair<String, String?>>, onState: (MissionItem, TaskState) -> Unit, onCheck: (MissionItem, String) -> Unit) {
    val t = item.task
    val ctx = LocalContext.current
    Column(Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // shortcut: RTR Text is shown as plain text; the Markdown-subset renderer comes later.
        t.instructions?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        t.completion.criteria?.let { Text("Done when: $it", style = MaterialTheme.typography.bodySmall) }
        if (item.state == TaskState.LOCKED) Text("Finish the earlier task it builds on first.", style = MaterialTheme.typography.bodySmall, color = Amber)
        when (t.completion.mode) {
            "recite" -> Text("Ticks itself when you finish today's cards in the Practice tab.", style = MaterialTheme.typography.bodySmall)
            "timer", "quiz", "journal" -> Text("Tick it yourself when you're done.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        t.completion.checklist.forEach { c ->
            // The whole line toggles, so tapping the text ticks the item instead of collapsing the task.
            Row(
                Modifier.fillMaxWidth().toggleable(value = c.id in checks, enabled = !item.done, role = Role.Checkbox) { onCheck(item, c.id) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = c.id in checks, onCheckedChange = null, enabled = !item.done)
                Text(c.text)
            }
        }
        links.forEach { (title, url) ->
            val safe = url?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            Text(
                if (safe != null) "↗ $title (${Uri.parse(safe).host})" else "• $title",
                color = if (safe != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = if (safe != null) Modifier.clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe))) } else Modifier,
            )
        }
        Row {
            if (!item.done && item.state != TaskState.SKIPPED) TextButton(onClick = { onState(item, TaskState.SKIPPED) }) { Text("Skip") }
            if (item.state == TaskState.SKIPPED) TextButton(onClick = { onState(item, TaskState.AVAILABLE) }) { Text("Unskip") }
            Spacer(Modifier.width(8.dp))
        }
    }
}
