package io.github.luffy016.roottoreal.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import io.github.luffy016.roottoreal.Reminders
import io.github.luffy016.roottoreal.AppViewModel
import io.github.luffy016.roottoreal.ImportUi
import io.github.luffy016.roottoreal.TodayUi
import io.github.luffy016.rtr.Finding
import io.github.luffy016.rtr.Occurrences
import io.github.luffy016.rtr.Severity
import io.github.luffy016.rtr.Schedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun RoadmapScreen(vm: AppViewModel, importUi: ImportUi, today: TodayUi?, modifier: Modifier) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.pick(it) }
    val pick = { picker.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::export) }
    val restorer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::pickRestore) }
    val backup = { saver.launch("rtr-backup-${LocalDate.now()}.json") }
    val restore = { restorer.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }
    when (importUi) {
        ImportUi.Working -> Column(modifier.padding(32.dp)) { CircularProgressIndicator(); Text("Checking roadmap…") }
        is ImportUi.Failed -> Findings(importUi.findings, modifier, onBack = vm::cancelImport)
        is ImportUi.Preview -> Preview(importUi, modifier, onCancel = vm::cancelImport, onActivate = { start, join -> vm.confirmImport(importUi, start, join) },
            onUpdate = { reopen -> vm.confirmUpdate(importUi, reopen) })
        ImportUi.Idle -> if (today == null) {
            EmptyState(modifier, "No roadmap yet", "Import an RTR file (and its part files, all at once).") {
                Button(onClick = pick, Modifier.padding(top = 16.dp)) { Text("Import roadmap") }
                OutlinedButton(onClick = restore) { Text("Restore a backup") }
            }
        } else DayList(today, modifier, onImport = pick, onBackup = backup, onRestore = restore)
    }
}

@Composable
private fun Findings(findings: List<Finding>, modifier: Modifier, onBack: () -> Unit) {
    val ctx = LocalContext.current
    LazyColumn(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("This roadmap can't be imported", style = MaterialTheme.typography.titleLarge)
            Text("${findings.count { it.severity == Severity.ERROR }} problem(s). Copy the report into the tool that made the file and ask it to fix only these.")
            Button(onClick = { copy(ctx, report(findings)) }) { Text("Copy report") }
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        items(findings) { f ->
            Column {
                Text("${f.code} · ${f.file}${if (f.path.isNotEmpty()) " · ${f.path}" else ""}", style = MaterialTheme.typography.labelSmall, color = if (f.severity == Severity.ERROR) MaterialTheme.colorScheme.error else Amber)
                Text(f.message)
            }
        }
    }
}

/** VALIDATION.md §8 repair report: facts about the file only, no personal data. */
private fun report(findings: List<Finding>) = buildString {
    appendLine("RTR validation report")
    appendLine("Result: ${findings.count { it.severity == Severity.ERROR }} errors, ${findings.count { it.severity == Severity.WARNING }} warnings")
    findings.forEachIndexed { i, f -> appendLine("${i + 1}. RTR-${f.code}  ${f.file}  ${f.path}\n   ${f.message}") }
    appendLine("\nFix only the listed items. Keep every id unchanged. Return the corrected objects as RTR 1.0 JSON.")
}

private fun copy(ctx: Context, text: String) =
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("RTR report", text))

@Composable
private fun Preview(p: ImportUi.Preview, modifier: Modifier, onCancel: () -> Unit, onActivate: (LocalDate, Int) -> Unit, onUpdate: (Boolean) -> Unit) {
    val r = p.roadmap; val meta = r.roadmap!!
    // Same logical date the engine uses (RTR §16.1), so "day N" here matches Today.
    val today = Schedule.logicalDate(Instant.now(), ZoneId.systemDefault(), LocalTime.parse(r.settings?.profile?.dayStartsAt ?: "04:00"))
    val suggested = r.settings?.profile?.startDate?.let(LocalDate::parse)
    val tasks = r.days.sumOf { it.tasks.size }
    LazyColumn(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text(meta.title, style = MaterialTheme.typography.headlineSmall)
            meta.subtitle?.let { Text(it) }
            Text("by ${meta.authors.joinToString { it.name }} · v${meta.version} · ${meta.durationDays} days · ${meta.subject}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${r.tracks.size} tracks · ${r.phases.size} phases · $tasks tasks · ${r.routines.size} routines · ${r.questions.size} questions")
            meta.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        if (p.warnings.isNotEmpty()) item { Text("${p.warnings.size} warning(s)", color = Amber) }
        items(p.warnings) { Text("${it.code}: ${it.message}", style = MaterialTheme.typography.bodySmall) }
        p.update?.let { u ->
            item {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("Update your active roadmap", style = MaterialTheme.typography.titleMedium)
                Text("${u.diff.added.size} added · ${u.diff.removed.size} removed · ${u.diff.significant.size} changed · ${u.diff.minor.size} small edits · ${u.diff.renamed.size} renamed")
                Text("Your progress, XP and history are kept. Removed tasks stay in your history.", style = MaterialTheme.typography.bodySmall)
            }
            if (u.changedCompleted.isEmpty()) item {
                Button(onClick = { onUpdate(false) }, Modifier.fillMaxWidth()) { Text("Update and keep progress") }
            } else {
                item { Text("${u.changedCompleted.size} task(s) you completed changed meaning. Keep them completed, or redo them?", color = Amber) }
                items(u.changedCompleted) { id -> Text("• " + (p.roadmap.days.flatMap { it.tasks }.firstOrNull { it.id == id }?.title ?: id), style = MaterialTheme.typography.bodySmall) }
                item {
                    Button(onClick = { onUpdate(false) }, Modifier.fillMaxWidth()) { Text("Update, keep them completed") }
                    OutlinedButton(onClick = { onUpdate(true) }, Modifier.fillMaxWidth()) { Text("Update, reopen them") }
                }
            }
            item { Text("Or start fresh as a new run (old progress stays in history):", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp)) }
        }
        item {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            if (suggested != null && suggested < today) {
                val day = ChronoUnit.DAYS.between(suggested, today).toInt() + 1
                Button(onClick = { onActivate(suggested, day.coerceIn(1, meta.durationDays + 1)) }, Modifier.fillMaxWidth()) {
                    Text("Follow the roadmap's dates (today is day $day)")
                }
                Text("Days before today are recorded as before you joined, never as missed.", style = MaterialTheme.typography.bodySmall)
            } else if (suggested != null) {
                Button(onClick = { onActivate(suggested, 1) }, Modifier.fillMaxWidth()) { Text("Start on $suggested") }
            }
            OutlinedButton(onClick = { onActivate(today, 1) }, Modifier.fillMaxWidth()) { Text("Start at day 1 today") }
            OutlinedButton(onClick = onCancel, Modifier.fillMaxWidth()) { Text("Cancel") }
        }
    }
}

@Composable
private fun DayList(ui: TodayUi, modifier: Modifier, onImport: () -> Unit, onBackup: () -> Unit, onRestore: () -> Unit) {
    val r = ui.active.roadmap; val n = r.roadmap!!.durationDays
    val byDay = r.days.associateBy { it.day }
    var open by rememberSaveable { mutableStateOf(-1) }
    LazyColumn(modifier.padding(horizontal = 16.dp)) {
        item {
            Column(Modifier.padding(vertical = 12.dp)) {
                Text(r.roadmap!!.title, style = MaterialTheme.typography.titleLarge)
                Text("Started ${ui.active.plan.startDate} · joined on day ${ui.active.plan.joinDay}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                ReminderRow()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onImport) { Text("Import / update") }
                    OutlinedButton(onClick = onBackup) { Text("Back up") }
                    OutlinedButton(onClick = onRestore) { Text("Restore") }
                }
            }
        }
        items((1..n).toList(), key = { it }) { d ->
            val day = byDay[d]
            val phase = r.phases.firstOrNull { d in it.fromDay..it.toDay }
            if (phase != null && phase.fromDay == d) Text(phase.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
            val date = ui.active.plan.startDate.plusDays((d - 1).toLong())
            Column(Modifier.fillMaxWidth().clickable { open = if (open == d) -1 else d }.padding(vertical = 8.dp)) {
                Text("%03d  ·  %s  ·  %s".format(d, date, day?.title ?: day?.tasks?.firstOrNull()?.title ?: ""), style = MaterialTheme.typography.bodyMedium)
                if (open == d) {
                    day?.tasks?.forEach { Text("• ${it.title} (${it.durationMinutes}m)", style = MaterialTheme.typography.bodySmall) }
                    r.routines.filter { d in Occurrences.daysFor(it, n) }.forEach { Text("↻ ${it.title}", style = MaterialTheme.typography.bodySmall) }
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun ReminderRow() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Reminders.enabled(ctx)) }
    var at by remember { mutableStateOf(Reminders.time(ctx)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        on = granted; Reminders.set(ctx, granted, at)
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("Daily reminder", Modifier.weight(1f))
        TextButton(onClick = {
            TimePickerDialog(ctx, { _, h, m -> at = LocalTime.of(h, m); Reminders.set(ctx, on, at) }, at.hour, at.minute, true).show()
        }) { Text(at.toString()) }
        TextButton(onClick = {
            val mgr = ctx.getSystemService(android.appwidget.AppWidgetManager::class.java)
            if (mgr.isRequestPinAppWidgetSupported) mgr.requestPinAppWidget(android.content.ComponentName(ctx, io.github.luffy016.roottoreal.TodayWidget::class.java), null, null)
        }) { Text("+ Widget") }
        Switch(checked = on, onCheckedChange = { want ->
            if (want && Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else { on = want; Reminders.set(ctx, want, at) }
        })
    }
}
