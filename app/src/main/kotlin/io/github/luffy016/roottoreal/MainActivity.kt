package io.github.luffy016.roottoreal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.luffy016.roottoreal.ui.RtrTheme
import io.github.luffy016.roottoreal.ui.ChampionshipScreen
import io.github.luffy016.roottoreal.ui.EmptyState
import io.github.luffy016.roottoreal.ui.FocusScreen
import io.github.luffy016.roottoreal.ui.ProgressScreen
import io.github.luffy016.roottoreal.ui.ReciteScreen
import io.github.luffy016.roottoreal.ui.RoadmapScreen
import io.github.luffy016.roottoreal.ui.TodayScreen
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.LifecycleResumeEffect

enum class Tab(val label: String, val icon: ImageVector) {
    Today("Today", Icons.Filled.Home),
    Recite("Recite", Icons.Filled.Refresh),
    Championship("Champ", Icons.Filled.Star),
    Roadmap("Roadmap", Icons.Filled.DateRange),
    Progress("Progress", Icons.Filled.List),
}

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dark-first: light system-bar icons on our dark background.
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            RtrTheme {
                var tab by rememberSaveable { mutableStateOf(Tab.Today) }
                var focus by rememberSaveable { mutableStateOf(false) }
                val snack = remember { SnackbarHostState() }
                val message by vm.message.collectAsState()
                LaunchedEffect(message) { message?.let { snack.showSnackbar(it); vm.clearMessage() } }
                val pendingRestore by vm.restore.collectAsState()
                pendingRestore?.let { a ->
                    // Irreversible for the current data (a safety copy is still taken first), so ask in full.
                    AlertDialog(
                        onDismissRequest = vm::cancelRestore,
                        title = { Text("Replace all data?") },
                        text = { Text("This replaces everything on this phone with the backup from ${java.time.Instant.ofEpochMilli(a.exportedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()}: ${a.days.size} closed days, ${a.attempts.size} answers, ${a.xp.sumOf { it.amount }} XP. Your current data is copied to a safety backup first.") },
                        confirmButton = { TextButton(onClick = vm::confirmRestore) { Text("Replace") } },
                        dismissButton = { TextButton(onClick = vm::cancelRestore) { Text("Cancel") } },
                    )
                }
                Scaffold(snackbarHost = { SnackbarHost(snack) }, bottomBar = {
                    NavigationBar {
                        Tab.entries.forEach {
                            NavigationBarItem(
                                selected = tab == it, onClick = { tab = it },
                                icon = { Icon(it.icon, contentDescription = null) },
                                label = { Text(it.label) },
                            )
                        }
                    }
                }) { pad ->
                    val today by vm.today.collectAsState()
                    val loaded by vm.loaded.collectAsState()
                    val importUi by vm.import.collectAsState()
                    val recite by vm.recite.collectAsState()
                    // Day closing catches up whenever the app comes back (RTR §16.5); no background job needed.
                    LifecycleResumeEffect(Unit) { vm.refresh(); onPauseOrDispose { } }
                    val m = Modifier.padding(pad)
                    if (!loaded) return@Scaffold
                    if (focus) return@Scaffold FocusScreen(m) { focus = false; vm.refresh() }
                    when (tab) {
                        Tab.Today -> today?.let { TodayScreen(it, m, vm::setState, vm::toggleCheck, onFocus = { focus = true }) }
                            ?: EmptyState(m, "No roadmap active", "Import one from the Roadmap tab.")
                        Tab.Recite -> ReciteScreen(vm, recite, today != null, m)
                        Tab.Championship -> ChampionshipScreen(vm.repo, today, m)
                        Tab.Roadmap -> RoadmapScreen(vm, importUi, today, m)
                        Tab.Progress -> ProgressScreen(vm.repo, today, m)
                    }
                }
            }
        }
    }
}
