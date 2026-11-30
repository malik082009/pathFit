package com.grittech.pathfit.notify

import com.grittech.pathfit.data.AppSettings

/** One scheduled nudge. [kind] decides what the worker checks before showing it. */
data class ReminderEvent(val kind: String, val minute: Int, val slot: String? = null) {
    companion object {
        const val MEAL_TIME = "meal_time"
        const val MEAL_LATE = "meal_late"
        const val WATER = "water"
        const val EXERCISE = "exercise"
        const val SLEEP = "sleep"
        const val SLEEP_LOG = "sleep_log"
        const val GOAL = "goal"
    }
}

/** Decides *when* reminders fire. Pure, so the schedule can be unit-tested. */
object ReminderPlanner {
    private const val WATER_FIRST_MIN = 9 * 60
    private const val WATER_LAST_MIN = 21 * 60
    private const val GOAL_SUMMARY_MIN = 20 * 60 + 30
    private const val SLEEP_LOG_MIN = 8 * 60 + 30
    private const val DAY = 24 * 60

    /** All reminders for a day, sorted by time, with quiet hours already removed. */
    fun eventsFor(s: AppSettings): List<ReminderEvent> {
        val out = mutableListOf<ReminderEvent>()
        if (s.mealReminders) {
            listOf("breakfast" to s.breakfastMin, "lunch" to s.lunchMin, "dinner" to s.dinnerMin).forEach { (slot, at) ->
                out += ReminderEvent(ReminderEvent.MEAL_TIME, at, slot)
                out += ReminderEvent(ReminderEvent.MEAL_LATE, (at + 45) % DAY, slot)
            }
        }
        if (s.waterReminders) {
            var t = WATER_FIRST_MIN
            val step = s.waterEveryMin.coerceIn(30, 360)
            while (t <= WATER_LAST_MIN) {
                out += ReminderEvent(ReminderEvent.WATER, t)
                t += step
            }
        }
        if (s.exerciseReminder) out += ReminderEvent(ReminderEvent.EXERCISE, s.exerciseMin)
        if (s.sleepReminder) {
            out += ReminderEvent(ReminderEvent.SLEEP, Math.floorMod(s.bedtimeMin - AppSettings.SLEEP_REMINDER_LEAD_MIN, DAY))
            out += ReminderEvent(ReminderEvent.SLEEP_LOG, SLEEP_LOG_MIN)
        }
        if (s.goalNudges) out += ReminderEvent(ReminderEvent.GOAL, GOAL_SUMMARY_MIN)
        return out.filter { !s.inQuietHours(it.minute) }.sortedBy { it.minute }
    }

    data class Next(val event: ReminderEvent, val delaySeconds: Long)

    /**
     * The next reminder strictly after [nowSecondOfDay], wrapping to tomorrow. Null when every
     * reminder is switched off.
     */
    fun next(nowSecondOfDay: Int, s: AppSettings): Next? {
        val events = eventsFor(s)
        if (events.isEmpty()) return null
        val upcoming = events.firstOrNull { it.minute * 60 > nowSecondOfDay }
        return if (upcoming != null) {
            Next(upcoming, (upcoming.minute * 60 - nowSecondOfDay).toLong())
        } else {
            val first = events.first()
            Next(first, (DAY * 60 - nowSecondOfDay + first.minute * 60).toLong())
        }
    }
}
