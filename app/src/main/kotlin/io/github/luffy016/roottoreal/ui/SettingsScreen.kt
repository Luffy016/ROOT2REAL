package io.github.luffy016.roottoreal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.luffy016.roottoreal.AppViewModel
import io.github.luffy016.roottoreal.TodayUi

/** Everything that isn't daily use lives here, so the main tabs stay simple. */
@Composable
fun SettingsScreen(vm: AppViewModel, today: TodayUi?, modifier: Modifier, onClose: () -> Unit) {
    val files = rememberFileActions(vm)
    val ctx = LocalContext.current
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Done") }
        }
        Section("Reminders", "A daily notification telling you today's tasks are ready.")
        ReminderRow()
        HorizontalDivider()
        Section("Home-screen widget", "SWIGO keeps you company: today's day, missions, streak and XP. Resize it for the small, medium or large layout. Tap SWIGO for a head pat.")
        OutlinedButton(onClick = {
            val mgr = ctx.getSystemService(android.appwidget.AppWidgetManager::class.java)
            if (mgr.isRequestPinAppWidgetSupported) mgr.requestPinAppWidget(android.content.ComponentName(ctx, io.github.luffy016.roottoreal.TodayWidget::class.java), null, null)
        }, Modifier.fillMaxWidth()) { Text("Add widget to home screen") }
        SwigoSettings()
        HorizontalDivider()
        Section("Your data", "Everything stays on this phone. Save a backup file now and then, especially before changing phones.")
        OutlinedButton(onClick = files.backup, Modifier.fillMaxWidth()) { Text("Save a backup") }
        OutlinedButton(onClick = files.restore, Modifier.fillMaxWidth()) { Text("Restore from a backup") }
        HorizontalDivider()
        Section("Roadmap", today?.let { "Current: ${it.active.roadmap.roadmap!!.title}. Adding a newer version of the same roadmap keeps your progress." }
            ?: "No roadmap yet.")
        OutlinedButton(onClick = files.import, Modifier.fillMaxWidth()) { Text(if (today == null) "Add a roadmap" else "Add or update a roadmap") }
        HorizontalDivider()
        Text("ROOT//TO//REAL works offline and has no internet access. No accounts, no tracking.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Section(title: String, body: String) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** SWIGO's voice: mood (automatic by default), language, intensity, profanity. Changes show on the widget at once. */
@Composable
private fun SwigoSettings() {
    val ctx = LocalContext.current
    var tick by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    fun set(key: String, v: Any) { io.github.luffy016.roottoreal.widget.Swigo.set(ctx, key, v); tick++; io.github.luffy016.roottoreal.TodayWidget.refresh(ctx) }
    val s = io.github.luffy016.roottoreal.widget.Swigo
    key(tick) {
        Text("SWIGO's mood", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Choices(listOf("auto" to "Automatic") + s.MOODS.values.map { it.key to it.label.substringBefore(" ·") }, s.moodOverride(ctx)) { set("mood", it) }
        Text(if (s.moodOverride(ctx) == "auto") "Automatic: curious in the morning, happy once you start, angry at 6 pm and furious at 9 pm if nothing is done, proud when the day is clear, sleepy after 11 pm."
            else "Fixed mood. Choose Automatic to let SWIGO react to your day.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Language", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Choices(listOf("mx" to "Mixed EN + JP", "en" to "English", "jp" to "Japanese (romaji)"), s.lang(ctx)) { set("lang", it) }
        Text("Intensity", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        Choices(listOf("calm" to "Calm", "normal" to "Normal", "chaotic" to "CHAOTIC"), s.intensity(ctx)) { set("inten", it) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Profanity", style = MaterialTheme.typography.labelLarge)
                Text("Off uses the clean version of rude lines.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.Switch(checked = s.profanity(ctx), onCheckedChange = { set("prof", it) })
        }
        Text("Head pats so far: ${s.pats(ctx)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Choices(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (k, label) ->
            androidx.compose.material3.FilterChip(selected = k == selected, onClick = { onPick(k) }, label = { Text(label) })
        }
    }
}
