package io.github.luffy016.roottoreal.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
        is DayStatus.Journey -> "DAY %03d / %03d".format(s.day, total)
        is DayStatus.Maintenance -> "MAINTENANCE · DAY ${s.index}"
        DayStatus.Paused -> "PAUSED"
        DayStatus.NotStarted -> "STARTS ${ui.active.plan.startDate}"
    }
    val counted = m.items.filter { it.task.priority == "required" }
    val done = counted.count { it.done }
    var open by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item {
            Column(Modifier.padding(vertical = 16.dp)) {
                Text(ui.active.roadmap.roadmap!!.title, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(header, style = DataStyle)
                listOfNotNull(m.title, m.dayType.takeIf { it != "study" }?.uppercase()).joinToString(" · ").takeIf { it.isNotEmpty() }?.let {
                    Text(it, style = MaterialTheme.typography.titleMedium)
                }
                if (counted.isNotEmpty()) {
                    Spacer(Modifier.padding(4.dp))
                    LinearProgressIndicator(progress = { done.toFloat() / counted.size }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = "$done of ${counted.size} required tasks done" })
                    Text("$done / ${counted.size} required", style = MaterialTheme.typography.labelMedium)
                }
                m.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp)) }
                androidx.compose.material3.OutlinedButton(onClick = onFocus, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Start focus · BLOCK//IT") }
            }
            HorizontalDivider()
        }
        if (m.items.isEmpty()) item { Text("Nothing scheduled today.", Modifier.padding(vertical = 24.dp)) }
        items(m.items, key = { it.instanceKey }) { item ->
            TaskRow(ui, item, expanded = open == item.instanceKey, onToggleOpen = { open = if (open == item.instanceKey) null else item.instanceKey }, onState, onCheck)
            HorizontalDivider()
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
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggleOpen).padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = item.done,
                enabled = item.done || canComplete,
                onCheckedChange = { onState(item, if (item.done) TaskState.AVAILABLE else TaskState.COMPLETED) },
            )
            Column(Modifier.weight(1f)) {
                Text(
                    t.title,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.state == TaskState.SKIPPED) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                val tags = listOfNotNull(
                    track,
                    "${t.durationMinutes}m",
                    t.priority.takeIf { it != "required" },
                    "from day ${item.originDay}".takeIf { item.carryCount > 0 || item.state == TaskState.BACKLOG },
                    "locked".takeIf { item.state == TaskState.LOCKED },
                    "skipped".takeIf { item.state == TaskState.SKIPPED },
                )
                Text(tags.joinToString(" · "), style = MaterialTheme.typography.labelSmall,
                    color = if (item.carryCount > 0) Amber else MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun Details(item: MissionItem, checks: Set<String>, links: List<Pair<String, String?>>, onState: (MissionItem, TaskState) -> Unit, onCheck: (MissionItem, String) -> Unit) {
    val t = item.task
    val ctx = LocalContext.current
    Column(Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // shortcut: RTR Text is shown as plain text; the Markdown-subset renderer comes later.
        t.instructions?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        t.completion.criteria?.let { Text("Done when: $it", style = MaterialTheme.typography.bodySmall) }
        if (item.state == TaskState.LOCKED) Text("Unlocks after: ${t.dependsOn.joinToString()}", style = MaterialTheme.typography.bodySmall, color = Amber)
        when (t.completion.mode) {
            "recite" -> Text("Completes automatically when today's Daily Recite is done.", style = MaterialTheme.typography.bodySmall)
            "timer", "quiz", "journal" -> Text("Confirm manually for now. Automatic ${t.completion.mode} checks come in a later version.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
