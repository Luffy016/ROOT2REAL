package io.github.luffy016.roottoreal

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.luffy016.rtr.DayStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Daily mission reminder (09-notifications-and-widget §2): one inexact alarm armed for the next
 * occurrence; on firing it re-checks state, posts at most once per logical date, and re-arms.
 */
object Reminders {
    const val CHANNEL = "mission"
    private const val PREFS = "reminders"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun enabled(ctx: Context) = prefs(ctx).getBoolean("on", false)
    fun time(ctx: Context): LocalTime = LocalTime.ofSecondOfDay(prefs(ctx).getInt("at", 7 * 3600).toLong())

    fun set(ctx: Context, on: Boolean, at: LocalTime) {
        prefs(ctx).edit().putBoolean("on", on).putInt("at", at.toSecondOfDay()).apply()
        schedule(ctx)
    }

    private fun intent(ctx: Context, dayStart: Boolean = false) = PendingIntent.getBroadcast(
        ctx, if (dayStart) 2 else 1, Intent(ctx, AlarmReceiver::class.java).putExtra("dayStart", dayStart),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The app records the active enrollment's day start so the widget can roll over without opening the DB here. */
    fun rememberDayStart(ctx: Context, minutes: Int) {
        if (prefs(ctx).getInt("dayStart", -1) != minutes) { prefs(ctx).edit().putInt("dayStart", minutes).apply(); schedule(ctx) }
    }

    private fun nextAt(t: LocalTime): Long {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        var next = now.with(t).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    /** Arms the next reminder and the day-start widget refresh. Recomputed from local time, so DST and travel are handled. */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(intent(ctx)); am.cancel(intent(ctx, dayStart = true))
        // shortcut: inexact 10-minute windows, no exact-alarm permission; add the "on-time reminders" opt-in later (09 §2.1).
        if (enabled(ctx)) am.setWindow(AlarmManager.RTC_WAKEUP, nextAt(time(ctx)), 10 * 60_000L, intent(ctx))
        val ds = prefs(ctx).getInt("dayStart", 4 * 60)
        am.setWindow(AlarmManager.RTC, nextAt(LocalTime.of(ds / 60, ds % 60)), 10 * 60_000L, intent(ctx, dayStart = true))
    }

    /** Posts today's mission unless it's already posted, the day is done, or nothing is active. */
    suspend fun postIfDue(ctx: Context) {
        val repo = (ctx.applicationContext as RtrApp).repo
        val a = repo.active() ?: return
        val m = repo.mission(a)
        val today = a.today()
        if (prefs(ctx).getString("posted", null) == today.toString()) return
        val day = (m.status as? DayStatus.Journey)?.day ?: return
        val open = m.items.filter { !it.done && it.task.priority == "required" }
        if (open.isEmpty()) return
        val total = a.roadmap.roadmap!!.durationDays
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setContentTitle("Day %03d / %03d is ready".format(day, total))
            .setContentText(open.first().task.title + if (open.size > 1) " and ${open.size - 1} more" else "")
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        nm.notify(1, n)
        prefs(ctx).edit().putString("posted", today.toString()).apply()
    }

    /** Recovery after reboot or time change (09 §2.3): post once if today's time passed, within the morning grace window. */
    suspend fun recover(ctx: Context) {
        if (enabled(ctx) && LocalTime.now() >= time(ctx) && LocalTime.now() < LocalTime.NOON) postIfDue(ctx)
        schedule(ctx)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val done = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { if (!intent.getBooleanExtra("dayStart", false)) Reminders.postIfDue(ctx); TodayWidget.update(ctx) }
            finally { Reminders.schedule(ctx); done.finish() }
        }
    }
}

/** Alarms are cleared on reboot and drift on clock changes: re-arm and refresh (NOT-02). */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val done = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { Reminders.recover(ctx); TodayWidget.update(ctx); io.github.luffy016.roottoreal.focus.Focus.restore(ctx) } finally { done.finish() }
        }
    }
}

