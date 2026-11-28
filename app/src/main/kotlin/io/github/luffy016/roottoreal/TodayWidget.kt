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
import androidx.glance.layout.ContentScale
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
import io.github.luffy016.roottoreal.widget.Line
import io.github.luffy016.roottoreal.widget.Swigo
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
 * SWIGO home-screen widget (widget/ANDROID_HANDOFF.md): small 2x2, medium 4x2, large 4x4 from one receiver.
 * Kept under the old class name so a widget already on the home screen becomes SWIGO without re-adding it.
 * Glance instead of plain RemoteViews (ADR-0007 revisited): three responsive layouts and tap callbacks.
 * Poses are drawable resources (not bitmaps), so they stay inside the RemoteViews memory budget.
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
// The large layout needs ~380 dp of height; shorter 4-wide widgets (e.g. 4x3) get the medium one instead of clipping.
private val LARGE = DpSize(250.dp, 380.dp)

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
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val d = WidgetLoader.load(context)
        TodayWidget.scheduleMoodChange(context, d.nextMoodChange)
        provideContent { Content(d) }
    }
}

private val KEY = ActionParameters.Key<String>("mission")
/** Becomes the "focus" intent extra: MainActivity opens focus mode. */
private val FOCUS_KEY = ActionParameters.Key<Boolean>("focus")

@Composable
private fun Content(d: WidgetData) {
    val size = LocalSize.current
    val root = GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.swigo_surface)).padding(12.dp)
        .clickable(actionStartActivity<MainActivity>())
    when {
        size.width >= LARGE.width && size.height >= LARGE.height -> Large(d, root)
        size.width >= MEDIUM.width -> Medium(d, root)
        else -> Small(d, root)
    }
}

/** Tap = head pat. Fit scaling, so SWIGO shrinks with the space it's given instead of being cut off. */
@Composable
private fun Swigo(d: WidgetData, modifier: GlanceModifier) {
    Image(ImageProvider(d.pose), contentDescription = "SWIGO, ${d.mood.label}. Tap for a head pat.", contentScale = ContentScale.Fit,
        modifier = modifier.clickable(actionRunCallback<HeadPatAction>()))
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
private fun Chip(text: String, star: Boolean = false) {
    Row(GlanceModifier.background(ImageProvider(R.drawable.swigo_chip)).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (star) Image(ImageProvider(R.drawable.swigo_star), null, GlanceModifier.size(11.dp).padding(end = 3.dp))
        Text(text, style = style(11.sp, GOLD))
    }
}

@Composable
private fun Bar(fraction: Float) {
    LinearProgressIndicator(progress = fraction.coerceIn(0f, 1f), modifier = GlanceModifier.fillMaxWidth().height(7.dp), color = CYAN, backgroundColor = TRACK)
}

@Composable
private fun Label(text: String) = Text(text.uppercase(), style = style(10.5.sp, MUTED), maxLines = 1)

@Composable
private fun Small(d: WidgetData, root: GlanceModifier) {
    Box(root) {
        Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Bubble(d.bubble, 11.sp, 3)
            Image(ImageProvider(R.drawable.swigo_tail_down), null, GlanceModifier.size(12.dp, 6.dp))
            Swigo(d, GlanceModifier.fillMaxWidth().defaultWeight())
        }
        Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) { Chip("${d.streak}", star = true) }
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
                Spacer(GlanceModifier.defaultWeight()); Chip("${d.streak}", star = true)
                Spacer(GlanceModifier.width(6.dp)); Label("XP "); Text("${d.xp}", style = style(12.sp))
            }
            Spacer(GlanceModifier.height(4.dp))
            Text("NEXT: ${d.next}", maxLines = 1, style = style(10.5.sp, MUTED))
        }
    }
}

@Composable
private fun Large(d: WidgetData, root: GlanceModifier) {
    Column(root) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("Day "); Text(d.dayLabel, style = style(12.sp), modifier = GlanceModifier.defaultWeight())
            Chip("LV ${d.level}"); Spacer(GlanceModifier.width(6.dp)); Chip("${d.streak} day streak", star = true)
        }
        Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Swigo(d, GlanceModifier.size(150.dp, 125.dp))
            Spacer(GlanceModifier.width(6.dp))
            Box(GlanceModifier.defaultWeight()) { LeftBubble(d.bubble, 13.5.sp, 4) }
        }
        Bar(d.dayPct / 100f)
        Spacer(GlanceModifier.height(6.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            Label("Missions "); Text("${d.done} / ${d.count}", style = style(12.sp), modifier = GlanceModifier.defaultWeight())
            Label("XP "); Text("${d.levelXp} / ${d.levelSpan}", style = style(12.sp))
        }
        Bar(d.levelXp.toFloat() / maxOf(1, d.levelSpan))
        Spacer(GlanceModifier.height(6.dp))
        d.missions.forEach { m ->
            val tap = if (m.tickable) actionRunCallback<CompleteMissionAction>(actionParametersOf(KEY to m.key)) else actionStartActivity<MainActivity>()
            Row(GlanceModifier.fillMaxWidth().padding(bottom = 4.dp).background(ImageProvider(R.drawable.swigo_track)).padding(horizontal = 8.dp, vertical = 4.dp).clickable(tap),
                verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(if (m.done) R.drawable.swigo_box_on else R.drawable.swigo_box_off), null, GlanceModifier.size(12.dp))
                Spacer(GlanceModifier.width(7.dp))
                Text(m.title, maxLines = 1, style = style(11.5.sp, if (m.done) MUTED else INK, bold = false, strike = m.done))
            }
        }
        d.milestone?.let {
            Text("NEXT MILESTONE: $it", maxLines = 1, style = style(10.5.sp, MUTED), modifier = GlanceModifier.padding(top = 2.dp))
            Row(GlanceModifier.fillMaxWidth()) { Label("Countdown"); Spacer(GlanceModifier.defaultWeight()); Text(d.milestoneIn.orEmpty(), style = style(12.sp)) }
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(GlanceModifier.fillMaxWidth()) {
            Action("Start session", R.drawable.swigo_action, ON_ACTION, actionStartActivity<MainActivity>(actionParametersOf(FOCUS_KEY to true)), GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(6.dp))
            Action("Complete mission", R.drawable.swigo_action, ON_ACTION, actionRunCallback<CompleteMissionAction>(), GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(6.dp))
            Action("Pat", R.drawable.swigo_track, INK, actionRunCallback<HeadPatAction>(), GlanceModifier.width(56.dp))
        }
    }
}

@Composable
private fun Action(label: String, bg: Int, color: ColorProvider, onClick: androidx.glance.action.Action, modifier: GlanceModifier) {
    Box(modifier.height(34.dp).background(ImageProvider(bg)).clickable(onClick), contentAlignment = Alignment.Center) {
        Text(label, maxLines = 1, style = style(11.5.sp, color))
    }
}

/** Head pat: pat pose and line for 1.8 s, then back to the mood. */
class HeadPatAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        Swigo.pat(context)
        react(context, Swigo.PAT_MS)
    }
}

/**
 * Completes a real quest (the tapped one, or the next one that can be ticked by hand) with its normal XP,
 * then celebrates for 2.4 s. Rows that can't be ticked by hand open the app instead and never reach here.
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
        when {
            item == null && items.none { !it.done && it.state != TaskState.SKIPPED } ->
                Swigo.setTemp(context, R.drawable.swigo_celebrating, Swigo.ALL_DONE, Swigo.CELEBRATE_MS)
            item == null || !tickable(item, checked[item.instanceKey].orEmpty()) ->
                Swigo.setTemp(context, R.drawable.swigo_curious, Line("Open the app for this one, {n}!", "Open the app for this one, {n}!", "App de yatte ne, {n}!"), Swigo.PAT_MS)
            else -> {
                repo.setState(a, item, TaskState.COMPLETED)
                Swigo.setTemp(context, R.drawable.swigo_celebrating, Swigo.CELEBRATE, Swigo.CELEBRATE_MS, " +${Xp.forTask(item.task, a.settings.scoring)} XP")
            }
        }
        react(context, Swigo.CELEBRATE_MS)
    }
}

/** Shows the reaction now and reverts after [ms]; if the process dies first, the next update ignores the expired reaction. */
private suspend fun react(context: Context, ms: Long) {
    SwigoWidget().updateAll(context)
    delay(ms)
    SwigoWidget().updateAll(context)
}
