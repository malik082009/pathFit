package com.grittech.pathfit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.google.firebase.auth.FirebaseAuth
import com.grittech.pathfit.MainActivity
import com.grittech.pathfit.R
import com.grittech.pathfit.data.DraftStore
import com.grittech.pathfit.data.FitPathRepository
import com.grittech.pathfit.data.LocaleHelper
import com.grittech.pathfit.data.Outcome
import com.grittech.pathfit.data.TodayStore
import com.grittech.pathfit.domain.CoachEngine
import com.grittech.pathfit.domain.DayClock
import com.grittech.pathfit.domain.SleepRules
import com.grittech.pathfit.domain.TodaySnapshot
import com.grittech.pathfit.notify.LaunchActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone

/**
 * Home-screen quick-log widget: today's calories, water, activity and sleep at a glance, plus
 * one-tap buttons. Content comes from [TodayStore], so it works offline and never wakes the network.
 */
class LogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        const val ACTION_ADD_WATER = "com.grittech.pathfit.widget.ADD_WATER"

        /** Push fresh numbers to every placed widget. Cheap; call after any logging change. */
        fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, LogWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = build(app)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun build(base: Context): RemoteViews {
            val context = LocaleHelper.wrap(base)
            val res = context.resources
            val stored = TodayStore(base).load()
            val today = DayClock.todayKey(TimeZone.getDefault().id)
            val snap = if (stored.dayKey == today) stored else stored.copy(
                dayKey = today, kcalEaten = 0, loggedSlots = emptySet(), skippedSlots = emptySet(),
                waterMl = 0, exerciseMin = 0, sleepHours = 0.0,
            )
            val views = RemoteViews(base.packageName, R.layout.widget_log)

            val kcalText = if (snap.hasTarget) {
                res.getString(R.string.widget_kcal_of, fmt(snap.kcalEaten), fmt(snap.kcalTarget))
            } else {
                res.getString(R.string.widget_kcal_only, fmt(snap.kcalEaten))
            }
            views.setTextViewText(R.id.widget_kcal, kcalText)
            val pct = if (snap.hasTarget) (snap.kcalEaten * 100 / snap.kcalTarget).coerceIn(0, 100) else 0
            views.setProgressBar(R.id.widget_progress, 100, pct, false)

            val sleep = if (snap.sleepHours > 0) SleepRules.formatHours(snap.sleepHours) else res.getString(R.string.widget_none)
            views.setTextViewText(
                R.id.widget_summary,
                res.getString(
                    R.string.widget_summary,
                    snap.glasses, TodaySnapshot.WATER_GOAL_GLASSES, snap.exerciseMin, sleep,
                ),
            )

            views.setOnClickPendingIntent(R.id.btn_meal, launch(base, 1, "${CoachEngine.ACTION_LOG_MEAL}:${CoachEngine.nextSlotHint()}"))
            views.setOnClickPendingIntent(R.id.btn_exercise, launch(base, 3, CoachEngine.ACTION_EXERCISE))
            views.setOnClickPendingIntent(R.id.btn_sleep, launch(base, 4, CoachEngine.ACTION_SLEEP))
            views.setOnClickPendingIntent(R.id.widget_root, launch(base, 5, null))
            if (TodayStore(base).isBlocked()) {
                // Trial or subscription ended: say so and send every tap to the app (paywall) instead of logging.
                views.setTextViewText(R.id.widget_summary, res.getString(R.string.widget_locked))
                views.setOnClickPendingIntent(R.id.btn_water, launch(base, 2, null))
            } else {
                val water = Intent(base, WidgetActionReceiver::class.java).setAction(ACTION_ADD_WATER)
                views.setOnClickPendingIntent(
                    R.id.btn_water,
                    PendingIntent.getBroadcast(base, 2, water, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                )
            }
            return views
        }

        private fun launch(context: Context, requestCode: Int, action: String?): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (action != null) putExtra(LaunchActions.EXTRA, action)
            }
            return PendingIntent.getActivity(
                context, 100 + requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun fmt(n: Int) = String.format(Locale.getDefault(), "%,d", n)
    }
}

/** Handles the widget's "+ Water" button without opening the app. */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LogWidgetProvider.ACTION_ADD_WATER) return
        val app = context.applicationContext
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (TodayStore(app).isBlocked()) {
            LogWidgetProvider.refresh(app)
            return
        }
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000) {
                    val store = TodayStore(app)
                    val tz = DraftStore(app).load(uid)?.timezone?.ifBlank { null } ?: TimeZone.getDefault().id
                    val today = DayClock.todayKey(tz)
                    val stored = store.load()
                    val current = if (stored.dayKey == today) stored.glasses else 0
                    val target = (current + 1).coerceAtMost(TodaySnapshot.WATER_GOAL_GLASSES)
                    val repo = FitPathRepository(app)
                    try {
                        if (repo.setWaterGlasses(today, target, tz) is Outcome.Ok) {
                            store.save(
                                (if (stored.dayKey == today) stored else TodaySnapshot(dayKey = today, firstName = stored.firstName,
                                    goal = stored.goal, kcalTarget = stored.kcalTarget))
                                    .copy(waterMl = target * TodaySnapshot.WATER_GLASS_ML, updatedAt = System.currentTimeMillis()),
                            )
                        }
                    } finally {
                        repo.close()
                    }
                }
                LogWidgetProvider.refresh(app)
            } finally {
                pending.finish()
            }
        }
    }
}
