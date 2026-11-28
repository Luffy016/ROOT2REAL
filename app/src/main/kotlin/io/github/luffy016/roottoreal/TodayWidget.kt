package io.github.luffy016.roottoreal

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.luffy016.rtr.DayStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home-screen widget (09 §3): text and a progress bar only, no bitmaps (Android 17 RemoteViews budget).
 * Plain RemoteViews instead of Glance: one layout doesn't justify the extra dependency.
 * Read-only: it never closes days, so it can't race the app's writes.
 */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val done = goAsync()
        CoroutineScope(Dispatchers.Default).launch { try { update(ctx) } finally { done.finish() } }
    }

    companion object {
        fun refresh(ctx: Context) { CoroutineScope(Dispatchers.Default).launch { update(ctx) } }

        suspend fun update(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, TodayWidget::class.java))
            if (ids.isEmpty()) return
            val v = RemoteViews(ctx.packageName, R.layout.widget_today)
            val repo = (ctx.applicationContext as RtrApp).repo
            val a = repo.active()
            if (a == null) {
                v.setTextViewText(R.id.w_title, "ROOT//TO//REAL")
                v.setTextViewText(R.id.w_day, "No roadmap active")
                v.setTextViewText(R.id.w_count, ""); v.setTextViewText(R.id.w_next, "Open the app to import one")
                v.setProgressBar(R.id.w_progress, 1, 0, false)
            } else {
                val m = repo.mission(a)
                val req = m.items.filter { it.task.priority == "required" }
                val doneCount = req.count { it.done }
                v.setTextViewText(R.id.w_title, a.roadmap.roadmap!!.title)
                v.setTextViewText(R.id.w_day, when (val s = m.status) {
                    is DayStatus.Journey -> "DAY %03d / %03d".format(s.day, a.roadmap.roadmap!!.durationDays) + if (s.attempt > 0) " · RETRY" else ""
                    is DayStatus.Maintenance -> "MAINTENANCE"
                    DayStatus.Paused -> "PAUSED"
                    DayStatus.NotStarted -> "Starts ${a.plan.startDate}"
                })
                v.setTextViewText(R.id.w_count, "$doneCount / ${req.size}")
                v.setProgressBar(R.id.w_progress, maxOf(1, req.size), doneCount, false)
                v.setTextViewText(R.id.w_next, m.items.firstOrNull { !it.done }?.let { "Next: ${it.task.title}" } ?: "All done today")
            }
            v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            mgr.updateAppWidget(ids, v)
        }
    }
}
