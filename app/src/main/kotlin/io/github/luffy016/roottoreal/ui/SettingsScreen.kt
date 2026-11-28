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
        Section("Home-screen widget", "Shows today's day number, progress and your next task.")
        OutlinedButton(onClick = {
            val mgr = ctx.getSystemService(android.appwidget.AppWidgetManager::class.java)
            if (mgr.isRequestPinAppWidgetSupported) mgr.requestPinAppWidget(android.content.ComponentName(ctx, io.github.luffy016.roottoreal.TodayWidget::class.java), null, null)
        }, Modifier.fillMaxWidth()) { Text("Add widget to home screen") }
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
