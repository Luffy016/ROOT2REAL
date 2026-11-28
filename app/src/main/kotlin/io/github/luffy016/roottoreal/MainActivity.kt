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
import io.github.luffy016.roottoreal.ui.SettingsScreen
import io.github.luffy016.roottoreal.ui.Welcome
import io.github.luffy016.roottoreal.ui.rememberFileActions
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import io.github.luffy016.roottoreal.ui.ProgressScreen
import io.github.luffy016.roottoreal.ui.ReciteScreen
import io.github.luffy016.roottoreal.ui.RoadmapScreen
import io.github.luffy016.roottoreal.ui.TodayScreen
import androidx.activity.viewModels
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith

enum class Tab(val label: String, val icon: ImageVector) {
    Today("Quests", Icons.Filled.Flag),
    Recite("Training", Icons.Filled.FitnessCenter),
    Championship("Hero", Icons.Filled.EmojiEvents),
    Roadmap("Map", Icons.Filled.Map),
    Progress("Log", Icons.Filled.AutoStories),
}

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    /** Set by the widget's "Start session" (intent extra "focus"). */
    private val openFocus = androidx.compose.runtime.mutableStateOf(false)
    /** Set by tapping a quest's title on the widget (intent extra "quest" = its instance key). */
    private val openQuest = androidx.compose.runtime.mutableStateOf<String?>(null)
    /** Set by the weekly report notification (intent extra "report") or the Log tab. */
    private val openReport = androidx.compose.runtime.mutableStateOf(false)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("focus", false)) openFocus.value = true
        intent.getStringExtra("quest")?.let { openQuest.value = it }
        if (intent.getBooleanExtra("report", false)) openReport.value = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Only on a fresh start: a recreated activity (rotation, dark mode) keeps the old intent and would reopen focus mode.
        if (savedInstanceState == null) {
            openFocus.value = intent.getBooleanExtra("focus", false)
            openQuest.value = intent.getStringExtra("quest")
            openReport.value = intent.getBooleanExtra("report", false)
        }
        io.github.luffy016.roottoreal.ui.Looks.load(this)
        setContent {
            // System-bar icons follow the look: light icons on dark looks, dark icons on Daylight.
            val dark = io.github.luffy016.roottoreal.ui.Looks.look.dark
            LaunchedEffect(dark) {
                val t = android.graphics.Color.TRANSPARENT
                if (dark) enableEdgeToEdge(SystemBarStyle.dark(t), SystemBarStyle.dark(t)) else enableEdgeToEdge(SystemBarStyle.light(t, t), SystemBarStyle.light(t, t))
            }
            RtrTheme {
                var tab by rememberSaveable { mutableStateOf(Tab.Today) }
                var focus by rememberSaveable { mutableStateOf(false) }
                var settings by rememberSaveable { mutableStateOf(false) }
                var journal by rememberSaveable { mutableStateOf(false) }
                // SWIGO's tour: -1 = not showing; runs once after the first roadmap, replayable from Settings.
                val uiPrefs = remember { getSharedPreferences("ui", MODE_PRIVATE) }
                var tour by rememberSaveable { mutableStateOf(-1) }
                fun endTour() { tour = -1; uiPrefs.edit().putBoolean("tourDone", true).apply() }
                LaunchedEffect(openFocus.value) { if (openFocus.value) { focus = true; settings = false; openFocus.value = false } }
                LaunchedEffect(openQuest.value) { if (openQuest.value != null) { tab = Tab.Today; focus = false; settings = false } }
                val importState by vm.import.collectAsState()
                val reciteState by vm.recite.collectAsState()
                // Back steps out of whatever is open, then returns to Today; only Back on Today leaves the app.
                BackHandler(enabled = importState != ImportUi.Idle || focus || settings || reciteState != null || tab != Tab.Today) {
                    when {
                        importState != ImportUi.Idle -> vm.cancelImport()
                        focus -> { focus = false; vm.refresh() }
                        settings -> settings = false
                        reciteState != null -> vm.endRecite()
                        else -> tab = Tab.Today
                    }
                }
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
                Scaffold(snackbarHost = { SnackbarHost(snack) }, topBar = {
                    if (!focus && !settings && !journal) Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("ROOT//TO//REAL", style = MaterialTheme.typography.titleLarge, color = io.github.luffy016.roottoreal.ui.Gold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { journal = true; settings = false }) { Icon(Icons.Filled.EditNote, contentDescription = "Journal") }
                        IconButton(onClick = { settings = true; journal = false }) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                    }
                }, bottomBar = {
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
                    val ready by vm.ready.collectAsState()
                    // Day closing catches up whenever the app comes back (RTR §16.5); no background job needed.
                    LifecycleResumeEffect(Unit) { vm.refresh(); onPauseOrDispose { } }
                    val m = Modifier.padding(pad)
                    if (!loaded) return@Scaffold
                    if (focus) return@Scaffold FocusScreen(m) { focus = false; vm.refresh() }
                    // An import started from Settings shows its check and preview on top of everything.
                    if (importUi != ImportUi.Idle) return@Scaffold RoadmapScreen(vm, importUi, today, m)
                    LaunchedEffect(today != null) { if (today != null && tour < 0 && !uiPrefs.getBoolean("tourDone", false)) tour = 0 }
                    LaunchedEffect(tour >= 0) { if (tour >= 0) { focus = false; settings = false } }
                    if (journal) return@Scaffold io.github.luffy016.roottoreal.ui.JournalScreen(vm.repo, today, m, onSave = vm::saveJournal) { journal = false }
                    if (settings) return@Scaffold SettingsScreen(vm, today, m, onTour = { settings = false; tour = 0 }) { settings = false }
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(tween(180)) + slideInHorizontally(tween(240)) { direction * it / 16 }) togetherWith
                                (fadeOut(tween(120)) + slideOutHorizontally(tween(180)) { -direction * it / 16 })
                        },
                        label = "tab transition",
                    ) { visibleTab ->
                    when (visibleTab) {
                        Tab.Today -> today?.let { TodayScreen(it, vm.repo, m, vm::setState, vm::toggleCheck, onFocus = { focus = true },
                            openQuest = openQuest.value, onQuestOpened = { openQuest.value = null },
                            onJournal = vm::saveJournal, onCamp = vm::makeCamp, onBreakCamp = vm::breakCamp) }
                            ?: Welcome(m, rememberFileActions(vm))
                        Tab.Recite -> ReciteScreen(vm, recite, today != null, ready, m)
                        Tab.Championship -> ChampionshipScreen(vm.repo, today, m)
                        Tab.Roadmap -> RoadmapScreen(vm, importUi, today, m)
                        Tab.Progress -> ProgressScreen(vm.repo, today, m, onReport = { openReport.value = true })
                    }
                    }
                    today?.let { io.github.luffy016.roottoreal.ui.GameOverlays(vm.repo, it) }
                    if (openReport.value) today?.let { io.github.luffy016.roottoreal.ui.WeekReportSheet(vm.repo, it) { openReport.value = false } }
                    if (tour >= 0) io.github.luffy016.roottoreal.ui.SwigoTour(tour, m, onTab = { tab = it }, onStep = { tour = it }, onDone = ::endTour)
                }
            }
        }
    }
}
