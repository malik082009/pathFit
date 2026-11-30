package com.grittech.pathfit.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.auth.FirebaseAuth
import com.grittech.pathfit.R
import com.grittech.pathfit.data.LocaleHelper
import com.grittech.pathfit.data.SettingsStore
import com.grittech.pathfit.data.TodayStore
import com.grittech.pathfit.domain.CoachEngine
import com.grittech.pathfit.domain.DayClock
import com.grittech.pathfit.domain.TipKind
import com.grittech.pathfit.domain.TodaySnapshot
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Chains one reminder at a time: the worker shows the nudge that is due (only if it still makes
 * sense given today's logs), then schedules the next one. No exact-alarm permission is needed.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = SettingsStore.get(context).current
        val kind = inputData.getString(KEY_KIND)
        val slot = inputData.getString(KEY_SLOT)
        val signedIn = FirebaseAuth.getInstance().currentUser != null
        if (signedIn && kind != null) runCatching { deliver(context, kind, slot) }
        // Whatever happens, line up the next reminder.
        if (settings.anyReminderOn) ReminderScheduler.scheduleNext(context)
        return Result.success()
    }

    private fun deliver(context: Context, kind: String, slot: String?) {
        // No nudges to log once the trial or subscription has ended; the paywall handles that.
        if (TodayStore(context).isBlocked()) return
        val settings = SettingsStore.get(context).current
        val res = LocaleHelper.wrap(context).resources
        val stored = TodayStore(context).load()
        val tz = TimeZone.getDefault().id
        val todayKey = DayClock.todayKey(tz)
        // Yesterday's numbers must never drive today's advice.
        val snap = if (stored.dayKey == todayKey) stored else stored.copy(
            dayKey = todayKey, kcalEaten = 0, loggedSlots = emptySet(), skippedSlots = emptySet(),
            waterMl = 0, exerciseMin = 0, sleepHours = 0.0,
        )
        val now = Calendar.getInstance()
        val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val tips = CoachEngine.tips(snap, settings, nowMin)

        when (kind) {
            ReminderEvent.MEAL_TIME -> {
                val s = slot ?: return
                if (s in snap.loggedSlots || s in snap.skippedSlots) return
                Notifier.post(
                    context, Notifier.CH_MEALS, ID_MEAL_TIME + (slotIndex(s)),
                    res.getString(R.string.notif_meal_time_title, CoachText.slotLabel(res, s).lowercase()),
                    res.getString(R.string.notif_meal_time_body),
                    "${CoachEngine.ACTION_LOG_MEAL}:$s",
                )
            }
            ReminderEvent.MEAL_LATE -> tips.firstOrNull { it.kind == TipKind.MealDue && it.args.firstOrNull() == slot }
                ?.let { post(context, res, Notifier.CH_MEALS, ID_MEAL_LATE, it) }
            ReminderEvent.WATER -> tips.firstOrNull { it.kind == TipKind.WaterBehind }
                ?.let { post(context, res, Notifier.CH_WATER, ID_WATER, it) }
            ReminderEvent.EXERCISE -> tips.firstOrNull { it.kind == TipKind.ExerciseDue }
                ?.let { post(context, res, Notifier.CH_ACTIVITY, ID_EXERCISE, it) }
            ReminderEvent.SLEEP -> tips.firstOrNull { it.kind == TipKind.SleepWindDown }
                ?.let { post(context, res, Notifier.CH_SLEEP, ID_SLEEP, it) }
            ReminderEvent.SLEEP_LOG -> tips.firstOrNull { it.kind == TipKind.SleepLog || it.kind == TipKind.SleepShort }
                ?.let { post(context, res, Notifier.CH_SLEEP, ID_SLEEP_LOG, it) }
            ReminderEvent.GOAL -> tips.firstOrNull {
                it.kind in setOf(TipKind.KcalLeft, TipKind.KcalOver, TipKind.OnTrack)
            }?.let { post(context, res, Notifier.CH_GOALS, ID_GOAL, it) }
        }
    }

    private fun post(context: Context, res: android.content.res.Resources, channel: String, id: Int, tip: com.grittech.pathfit.domain.CoachTip) {
        val text = CoachText.render(res, tip)
        Notifier.post(context, channel, id, text.title, text.body, tip.action)
    }

    private fun slotIndex(slot: String) = when (slot) { "breakfast" -> 0; "lunch" -> 1; else -> 2 }

    companion object {
        const val KEY_KIND = "kind"
        const val KEY_SLOT = "slot"
        private const val ID_MEAL_TIME = 1100
        private const val ID_MEAL_LATE = 1110
        private const val ID_WATER = 1120
        private const val ID_EXERCISE = 1130
        private const val ID_SLEEP = 1140
        private const val ID_SLEEP_LOG = 1150
        private const val ID_GOAL = 1160
        const val UNIQUE_NAME = "fitpath_reminder_chain"
    }
}

object ReminderScheduler {
    /** (Re)schedules the next reminder from the current settings. Safe to call any time. */
    fun scheduleNext(context: Context) {
        val settings = SettingsStore.get(context).current
        val work = WorkManager.getInstance(context.applicationContext)
        val now = Calendar.getInstance()
        val secondOfDay = now.get(Calendar.HOUR_OF_DAY) * 3600 + now.get(Calendar.MINUTE) * 60 + now.get(Calendar.SECOND)
        val next = ReminderPlanner.next(secondOfDay, settings)
        if (next == null) {
            work.cancelUniqueWork(ReminderWorker.UNIQUE_NAME)
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(next.delaySeconds, TimeUnit.SECONDS)
            .setInputData(workDataOf(ReminderWorker.KEY_KIND to next.event.kind, ReminderWorker.KEY_SLOT to next.event.slot))
            .build()
        work.enqueueUniqueWork(ReminderWorker.UNIQUE_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(ReminderWorker.UNIQUE_NAME)
    }
}
