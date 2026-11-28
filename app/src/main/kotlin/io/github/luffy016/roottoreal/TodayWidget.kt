package io.github.luffy016.roottoreal

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import kotlinx.coroutines.flow.first
import io.github.luffy016.roottoreal.data.streakRecords
import io.github.luffy016.rtr.Streaks
import io.github.luffy016.roottoreal.widget.Clips
import androidx.glance.semantics.semantics
import androidx.glance.semantics.contentDescription
import androidx.glance.LocalContext
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNight
import androidx.glance.unit.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import io.github.luffy016.roottoreal.widget.Swigo
import io.github.luffy016.roottoreal.widget.WMission
import io.github.luffy016.roottoreal.widget.WidgetData
import io.github.luffy016.roottoreal.widget.WidgetLoader
import io.github.luffy016.roottoreal.widget.tickable
import io.github.luffy016.rtr.TaskState
import io.github.luffy016.rtr.Xp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * SWIGO home-screen widget (widget/ANDROID_HANDOFF.md): 2x2, 4x2, 4x3 and 4x4 layouts from one receiver.
 * Kept under the old class name so a widget already on the home screen becomes SWIGO without re-adding it.
 * Glance instead of plain RemoteViews (ADR-0007 revisited): three responsive layouts and tap callbacks.
 * SWIGO is an 8-frame ViewFlipper loop the launcher plays itself (Clips.kt); frames are drawable resources, not bitmaps,
 * so they stay inside the RemoteViews memory budget. Transparent touch zones on top give head, tail and pendant reactions.
 */
class TodayWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SwigoWidget()

    companion object {
        fun refresh(ctx: Context) { CoroutineScope(Dispatchers.Default).launch { update(ctx) } }
        suspend fun update(ctx: Context) = SwigoWidget().updateAll(ctx)

        /** The automatic mood changes with the clock (6 pm, 9 pm, 11 pm, 5 am); one inexact alarm per change, no polling. */
        fun scheduleMoodChange(ctx: Context, at: Long?) {
            val ids = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, TodayWidget::class.java))
            val pi = PendingIntent.getBroadcast(ctx, 7, Intent(ctx, TodayWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val am = ctx.getSystemService(AlarmManager::class.java)
            if (at == null || ids.isEmpty()) am.cancel(pi) else am.set(AlarmManager.RTC, at, pi)
        }
    }
}

private val SMALL = DpSize(110.dp, 110.dp)
private val MEDIUM = DpSize(250.dp, 110.dp)
private val TALL = DpSize(250.dp, 250.dp)    // 4x3: SWIGO + bubble + 3 missions
private val LARGE = DpSize(250.dp, 380.dp)   // 4x4: everything

// Day = light wallpaper, night = dark (handoff §5).
private val INK = DayNight(Color(0xFF171B32), Color(0xFFECE6D8))
private val MUTED = DayNight(Color(0xFF5A6190), Color(0xFFA7ADDB))
private val BUBBLE_TEXT = DayNight(Color(0xFFF4F0E6), Color(0xFF171B32))
private val GOLD = DayNight(Color(0xFF9A6514), Color(0xFFF4B85B))
private val CYAN = DayNight(Color(0xFF1F9C9A), Color(0xFF73D9DC))
private val TRACK = DayNight(Color(0x1F171B32), Color(0x24FFFFFF))
private val ON_ACTION = ColorProvider(Color(0xFF171B32))

private fun style(size: TextUnit, color: ColorProvider = INK, bold: Boolean = true, strike: Boolean = false) =
    TextStyle(color = color, fontSize = size, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textDecoration = if (strike) TextDecoration.LineThrough else null)

class SwigoWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, TALL, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val d = WidgetLoader.load(context)
        TodayWidget.scheduleMoodChange(context, d.nextMoodChange)
        provideContent { Content(d) }
    }
}

private val KEY = ActionParameters.Key<String>("mission")
private val ZONE = ActionParameters.Key<String>("zone")
/** Become intent extras: MainActivity opens focus mode, or the Quests tab with this quest open. */
private val FOCUS_KEY = ActionParameters.Key<Boolean>("focus")
private val QUEST_KEY = ActionParameters.Key<String>("quest")

@Composable
private fun Content(d: WidgetData) {
    val size = LocalSize.current
    val root = GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.swigo_surface)).padding(12.dp)
        .clickable(actionStartActivity<MainActivity>())
    when {
        size.width >= LARGE.width && size.height >= LARGE.height -> Large(d, root)
        size.width >= TALL.width && size.height >= TALL.height -> Tall(d, root)
        size.width >= MEDIUM.width -> Medium(d, root)
        else -> Small(d, root)
    }
}

/**
 * SWIGO: the launcher-played animation, with three invisible touch zones on top.
 * Left two thirds: head (top) and pendant (bottom third); right third: the tail.
 */
@Composable
private fun Swigo(d: WidgetData, modifier: GlanceModifier) {
    val ctx = LocalContext.current
    fun zone(z: String, label: String) = GlanceModifier.clickable(actionRunCallback<TouchAction>(actionParametersOf(ZONE to z)))
        .semantics { contentDescription = label }
    Box(modifier) {
        AndroidRemoteViews(Clips.views(ctx, d.clip, "SWIGO, ${d.mood.label}"), GlanceModifier.fillMaxSize())
        Row(GlanceModifier.fillMaxSize()) {
            repeat(2) {
                Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
                    Box(GlanceModifier.fillMaxWidth().defaultWeight().then(zone("head", "Pat SWIGO's head"))) {}
                    Box(GlanceModifier.fillMaxWidth().defaultWeight().then(zone("head", "Pat SWIGO's head"))) {}
                    Box(GlanceModifier.fillMaxWidth().defaultWeight().then(zone("pendant", "SWIGO's pendant: your level"))) {}
                }
            }
            Box(GlanceModifier.defaultWeight().fillMaxHeight().then(zone("tail", "SWIGO's tail"))) {}
        }
    }
}

@Composable
private fun Bubble(text: String, size: TextUnit, lines: Int, modifier: GlanceModifier = GlanceModifier) {
    Text(text, maxLines = lines, style = style(size, BUBBLE_TEXT),
        modifier = modifier.background(ImageProvider(R.drawable.swigo_bubble)).padding(horizontal = 9.dp, vertical = 6.dp))
}

@Composable
private fun LeftBubble(text: String, size: TextUnit, lines: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(R.drawable.swigo_tail_left), null, GlanceModifier.size(6.dp, 12.dp))
        Bubble(text, size, lines, GlanceModifier.fillMaxWidth())
    }
}

@Composable
private fun Chip(text: String, star: Boolean = false, lit: Boolean = true) {
    Row(GlanceModifier.background(ImageProvider(if (lit) R.drawable.swigo_chip else R.drawable.swigo_track)).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (star && lit) Image(ImageProvider(R.drawable.swigo_star), null, GlanceModifier.size(11.dp).padding(end = 3.dp))
        Text(text, style = style(11.sp, if (lit) GOLD else MUTED))
    }
}

/** Grey until today's first quest is done, as in the app. */
@Composable
private fun StreakChip(d: WidgetData, long: Boolean) =
    Chip(if (long) "${d.streak} day streak" else "${d.streak}", star = true, lit = d.streakLit)

@Composable
private fun Bar(fraction: Float) {
    LinearProgressIndicator(progress = fraction.coerceIn(0f, 1f), modifier = GlanceModifier.fillMaxWidth().height(7.dp), color = CYAN, backgroundColor = TRACK)
}

@Composable
private fun Label(text: String) = Text(text.uppercase(), style = style(10.5.sp, MUTED), maxLines = 1)

@Composable
private fun Header(d: WidgetData) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Label("Day "); Text(d.dayLabel, style = style(12.sp), modifier = GlanceModifier.defaultWeight())
        Chip("LV ${d.level}"); Spacer(GlanceModifier.width(6.dp)); StreakChip(d, long = true)
    }
}

/** Box ticks or unticks the quest; the title opens it in the app. */
@Composable
private fun MissionRow(m: WMission) {
    val open = actionStartActivity<MainActivity>(actionParametersOf(QUEST_KEY to m.key))
    val toggle = if (m.toggleable) actionRunCallback<CompleteMissionAction>(actionParametersOf(KEY to m.key)) else open
    Row(GlanceModifier.fillMaxWidth().padding(bottom = 4.dp).background(ImageProvider(R.drawable.swigo_track)), verticalAlignment = Alignment.CenterVertically) {
        Box(GlanceModifier.size(32.dp).clickable(toggle).semantics { contentDescription = (if (m.done) "Untick " else "Tick ") + m.title },
            contentAlignment = Alignment.Center) {
            Image(ImageProvider(if (m.done) R.drawable.swigo_box_on else R.drawable.swigo_box_off), null, GlanceModifier.size(14.dp))
        }
        Text(m.title, maxLines = 1, style = style(11.5.sp, if (m.done) MUTED else INK, bold = false, strike = m.done),
            modifier = GlanceModifier.defaultWeight().padding(end = 8.dp, top = 6.dp, bottom = 6.dp).clickable(open))
    }
}

@Composable
private fun Small(d: WidgetData, root: GlanceModifier) {
    Box(root) {
        Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Bubble(d.bubble, 11.sp, 3)
            Image(ImageProvider(R.drawable.swigo_tail_down), null, GlanceModifier.size(12.dp, 6.dp))
            Swigo(d, GlanceModifier.fillMaxWidth().defaultWeight())
        }
        Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) { StreakChip(d, long = false) }
    }
}

@Composable
private fun Medium(d: WidgetData, root: GlanceModifier) {
    Row(root, verticalAlignment = Alignment.CenterVertically) {
        Swigo(d, GlanceModifier.width(112.dp).fillMaxHeight())
        Spacer(GlanceModifier.width(8.dp))
        Column(GlanceModifier.defaultWeight()) {
            LeftBubble(d.bubble, 12.5.sp, 2)
            Spacer(GlanceModifier.height(5.dp))
            Row(GlanceModifier.fillMaxWidth()) {
                Label("Day "); Text(d.dayLabel, style = style(12.sp), modifier = GlanceModifier.defaultWeight())
                Label("${d.dayPct}%")
            }
            Bar(d.dayPct / 100f)
            Spacer(GlanceModifier.height(5.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${d.done} / ${d.count}", style = style(12.sp)); Label(" missions")
                Spacer(GlanceModifier.defaultWeight()); StreakChip(d, long = false)
                Spacer(GlanceModifier.width(6.dp)); Label("XP "); Text("${d.xp}", style = style(12.sp))
            }
            Spacer(GlanceModifier.height(4.dp))
            Text("NEXT: ${d.next}", maxLines = 1, style = style(10.5.sp, MUTED))
        }
    }
}

@Composable
private fun Tall(d: WidgetData, root: GlanceModifier) {
    Column(root) {
        Header(d)
        Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Swigo(d, GlanceModifier.size(120.dp, 100.dp))
            Spacer(GlanceModifier.width(6.dp))
            Box(GlanceModifier.defaultWeight()) { LeftBubble(d.bubble, 12.5.sp, 3) }
        }
        Row(GlanceModifier.fillMaxWidth()) {
            Label("Missions "); Text("${d.done} / ${d.count}", style = style(12.sp), modifier = GlanceModifier.defaultWeight())
            Label("${d.dayPct}%")
        }
        Bar(d.dayPct / 100f)
        Spacer(GlanceModifier.height(6.dp))
        d.missions.take(3).forEach { MissionRow(it) }
    }
}

@Composable
private fun Large(d: WidgetData, root: GlanceModifier) {
    Column(root) {
        Header(d)
        Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Swigo(d, GlanceModifier.size(150.dp, 125.dp))
            Spacer(GlanceModifier.width(6.dp))
            Box(GlanceModifier.defaultWeight()) { LeftBubble(d.bubble, 13.5.sp, 4) }
        }
        // Glance allows at most 10 children per Column, so rows are grouped.
        Column(GlanceModifier.fillMaxWidth()) {
            Bar(d.dayPct / 100f)
            Spacer(GlanceModifier.height(6.dp))
            Row(GlanceModifier.fillMaxWidth()) {
                Label("Missions "); Text("${d.done} / ${d.count}", style = style(12.sp), modifier = GlanceModifier.defaultWeight())
                Label("XP "); Text("${d.levelXp} / ${d.levelSpan}", style = style(12.sp))
            }
            Bar(d.levelXp.toFloat() / maxOf(1, d.levelSpan))
            Spacer(GlanceModifier.height(6.dp))
        }
        Column(GlanceModifier.fillMaxWidth()) { d.missions.forEach { MissionRow(it) } }
        d.milestone?.let {
            Column(GlanceModifier.fillMaxWidth()) {
                Text("NEXT MILESTONE: $it", maxLines = 1, style = style(10.5.sp, MUTED), modifier = GlanceModifier.padding(top = 2.dp))
                Row(GlanceModifier.fillMaxWidth()) { Label("Countdown"); Spacer(GlanceModifier.defaultWeight()); Text(d.milestoneIn.orEmpty(), style = style(12.sp)) }
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(GlanceModifier.fillMaxWidth()) {
            Action("Start session", R.drawable.swigo_action, ON_ACTION, actionStartActivity<MainActivity>(actionParametersOf(FOCUS_KEY to true)), GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(6.dp))
            Action("Complete mission", R.drawable.swigo_action, ON_ACTION, actionRunCallback<CompleteMissionAction>(), GlanceModifier.defaultWeight())
        }
    }
}

@Composable
private fun Action(label: String, bg: Int, color: ColorProvider, onClick: androidx.glance.action.Action, modifier: GlanceModifier) {
    Box(modifier.height(34.dp).background(ImageProvider(bg)).clickable(onClick), contentAlignment = Alignment.Center) {
        Text(label, maxLines = 1, style = style(11.5.sp, color))
    }
}

/** A touch on SWIGO's head, tail or pendant: the reaction depends on the zone, the combo, the mood and the pat count. */
class TouchAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        react(context, Swigo.touch(context, parameters[ZONE] ?: "head"))
    }
}

/**
 * Ticks a quest with its normal XP (celebration; the first tick of the day announces the saved streak),
 * or unticks a done one (XP taken back). Without a key: ticks the next quest that can be ticked by hand.
 */
class CompleteMissionAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val repo = (context.applicationContext as RtrApp).repo
        // shortcut: not under the app's write mutex; Room transactions keep each write whole and the app re-reads on resume.
        repo.catchUp(repo.active() ?: return)
        val a = repo.active()!!
        val items = repo.mission(a).items
        val checked = repo.checked(a.enrollment.id)
        val key = parameters[KEY]
        val item = if (key != null) items.firstOrNull { it.instanceKey == key } else items.firstOrNull { tickable(it, checked[it.instanceKey].orEmpty()) }
        val firstToday = items.none { it.done }
        val ms = when {
            item == null && items.none { !it.done && it.state != TaskState.SKIPPED } -> {
                Swigo.setTemp(context, "celebrate", Swigo.ALL_DONE, Swigo.CELEBRATE_MS); Swigo.CELEBRATE_MS
            }
            item != null && item.done -> {
                repo.setState(a, item, TaskState.AVAILABLE)
                Swigo.setTemp(context, "undo", Swigo.UNDO, 2000); 2000L
            }
            item == null || !tickable(item, checked[item.instanceKey].orEmpty()) -> {
                Swigo.setTemp(context, "curious", Swigo.OPEN_APP, 1800); 1800L
            }
            else -> {
                repo.setState(a, item, TaskState.COMPLETED)
                val xp = "+${Xp.forTask(item.task, a.settings.scoring)} XP"
                if (firstToday) {
                    val streak = Streaks.current(a.streakRecords(repo.daysFlow(a.enrollment.id).first(), true), a.settings.streak.freezes)
                    Swigo.setTemp(context, "celebrate", Swigo.STREAK, 3200, mapOf("s" to "$streak")); 3200L
                } else {
                    Swigo.setTemp(context, "celebrate", Swigo.QUEST_DONE, Swigo.CELEBRATE_MS, mapOf("xp" to xp)); Swigo.CELEBRATE_MS
                }
            }
        }
        react(context, ms)
    }
}

/** Shows the reaction now and reverts after [ms]; if the process dies first, the next update ignores the expired reaction. */
private suspend fun react(context: Context, ms: Long) {
    SwigoWidget().updateAll(context)
    delay(ms)
    SwigoWidget().updateAll(context)
}
