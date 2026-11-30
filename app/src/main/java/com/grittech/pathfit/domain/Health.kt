package com.grittech.pathfit.domain

import com.grittech.pathfit.data.AppSettings
import kotlin.math.roundToInt

/** Workout types with their MET value (energy cost). Labels live in string resources as `exercise_<key>`. */
object ExerciseCatalog {
    data class Type(val key: String, val met: Double)

    val types = listOf(
        Type("walk", 4.3),
        Type("run", 9.0),
        Type("bike", 6.8),
        Type("swim", 5.8),
        Type("strength", 5.0),
        Type("hiit", 8.0),
        Type("yoga", 3.0),
        Type("sport", 6.0),
        Type("rope", 10.0),
        Type("other", 4.0),
    )

    fun find(key: String): Type = types.firstOrNull { it.key == key } ?: types.last()

    /** kcal = MET × 3.5 × kg / 200 × minutes. An estimate, never a measurement. */
    fun kcal(key: String, minutes: Int, weightKg: Double): Int =
        (find(key).met * 3.5 * weightKg / 200.0 * minutes).roundToInt().coerceAtLeast(0)
}

/** General sleep-duration guidance by age (National Sleep Foundation ranges). Informational only. */
object SleepRules {
    data class Range(val minHours: Int, val maxHours: Int)

    fun recommended(ageYears: Int?): Range = when {
        ageYears == null -> Range(7, 9)
        ageYears < 14 -> Range(9, 11)
        ageYears < 18 -> Range(8, 10)
        ageYears < 65 -> Range(7, 9)
        else -> Range(7, 8)
    }

    /** Hours from [bedMin] to [wakeMin] (minutes after midnight), crossing midnight when needed. */
    fun hoursBetween(bedMin: Int, wakeMin: Int): Double {
        val minutes = if (wakeMin > bedMin) wakeMin - bedMin else wakeMin + 24 * 60 - bedMin
        return minutes / 60.0
    }

    enum class Verdict { Short, OnTarget, Long }

    fun verdict(hours: Double, range: Range): Verdict = when {
        hours < range.minHours - 0.25 -> Verdict.Short
        hours > range.maxHours + 0.25 -> Verdict.Long
        else -> Verdict.OnTarget
    }

    fun formatHours(hours: Double): String {
        val total = (hours * 60).roundToInt()
        return "${total / 60}h ${"%02d".format(total % 60)}m"
    }
}

/** A compact picture of "today", shared by the app, notifications and the home-screen widget. */
data class TodaySnapshot(
    val dayKey: String = "",
    val firstName: String = "",
    val goal: String = "lose",
    val kcalTarget: Int = 0,
    val kcalEaten: Int = 0,
    val loggedSlots: Set<String> = emptySet(),
    val skippedSlots: Set<String> = emptySet(),
    val waterMl: Int = 0,
    val exerciseMin: Int = 0,
    val sleepHours: Double = 0.0,
    val sleepMinHours: Int = 7,
    val sleepMaxHours: Int = 9,
    val updatedAt: Long = 0L,
) {
    val glasses get() = (waterMl / WATER_GLASS_ML).coerceAtLeast(0)
    val kcalLeft get() = (kcalTarget - kcalEaten)
    val hasTarget get() = kcalTarget > 0

    companion object {
        const val WATER_GLASS_ML = 250
        const val WATER_GOAL_GLASSES = 8
    }
}

enum class TipKind {
    MealDue, KcalLeft, KcalOver, WaterBehind, WaterDone, ExerciseDue, ExerciseDone,
    SleepWindDown, SleepShort, SleepLog, OnTrack, StartDay,
}

/** One piece of guidance. [args] fill the localized text; [action] is a deep link opened on tap. */
data class CoachTip(
    val kind: TipKind,
    val args: List<String> = emptyList(),
    val action: String? = null,
    val priority: Int = 0,
)

/**
 * Turns today's numbers into timely guidance. Pure and deterministic so it can run in the UI,
 * in a background worker and in the widget, and be unit-tested.
 */
object CoachEngine {
    const val ACTION_LOG_MEAL = "log_meal"
    const val ACTION_WATER = "add_water"
    const val ACTION_EXERCISE = "log_exercise"
    const val ACTION_SLEEP = "log_sleep"

    private val slotOrder = listOf("breakfast", "lunch", "dinner")

    /** The meal slot that fits the current time of day (used by the widget button). */
    fun nextSlotHint(): String = DayClock.defaultSlot(java.util.TimeZone.getDefault().id)

    fun slotMinute(slot: String, s: AppSettings): Int = when (slot) {
        "breakfast" -> s.breakfastMin
        "lunch" -> s.lunchMin
        else -> s.dinnerMin
    }

    /** Glasses a person should typically have had by [nowMin] when spreading 8 across 07:00–21:00. */
    fun expectedGlasses(nowMin: Int): Int {
        val start = 7 * 60
        val end = 21 * 60
        val fraction = ((nowMin - start).toDouble() / (end - start)).coerceIn(0.0, 1.0)
        return (fraction * TodaySnapshot.WATER_GOAL_GLASSES).toInt()
    }

    fun tips(snap: TodaySnapshot, settings: AppSettings, nowMin: Int): List<CoachTip> {
        val out = mutableListOf<CoachTip>()

        // Meals: the earliest slot whose time has passed and is still empty.
        val overdue = slotOrder.firstOrNull { slot ->
            nowMin >= slotMinute(slot, settings) + 30 && slot !in snap.loggedSlots && slot !in snap.skippedSlots
        }
        if (overdue != null) {
            out += CoachTip(TipKind.MealDue, listOf(overdue), "${ACTION_LOG_MEAL}:$overdue", priority = 90)
        } else if (snap.loggedSlots.isEmpty() && nowMin in (6 * 60) until settings.breakfastMin + 30) {
            out += CoachTip(TipKind.StartDay, listOf(snap.firstName), "${ACTION_LOG_MEAL}:breakfast", priority = 20)
        }

        // Calories vs target.
        if (snap.hasTarget && snap.kcalEaten > 0) {
            val ratio = snap.kcalEaten.toDouble() / snap.kcalTarget
            when {
                ratio > 1.10 -> out += CoachTip(
                    TipKind.KcalOver, listOf((snap.kcalEaten - snap.kcalTarget).toString()), ACTION_EXERCISE, priority = 70,
                )
                nowMin >= 18 * 60 && snap.kcalLeft > 150 -> out += CoachTip(
                    TipKind.KcalLeft, listOf(snap.kcalLeft.toString()), "${ACTION_LOG_MEAL}:dinner", priority = 60,
                )
                nowMin >= 18 * 60 && ratio in 0.90..1.10 -> out += CoachTip(TipKind.OnTrack, priority = 30)
            }
        }

        // Water.
        val expected = expectedGlasses(nowMin)
        if (snap.glasses >= TodaySnapshot.WATER_GOAL_GLASSES) {
            out += CoachTip(TipKind.WaterDone, priority = 10)
        } else if (snap.glasses < expected - 1) {
            out += CoachTip(
                TipKind.WaterBehind,
                listOf(snap.glasses.toString(), TodaySnapshot.WATER_GOAL_GLASSES.toString()),
                ACTION_WATER,
                priority = 80,
            )
        }

        // Exercise.
        if (snap.exerciseMin >= settings.exerciseGoalMin) {
            out += CoachTip(TipKind.ExerciseDone, listOf(snap.exerciseMin.toString()), priority = 10)
        } else if (nowMin >= settings.exerciseMin) {
            val left = settings.exerciseGoalMin - snap.exerciseMin
            out += CoachTip(TipKind.ExerciseDue, listOf(left.toString()), ACTION_EXERCISE, priority = 65)
        }

        // Sleep.
        val windDownAt = settings.bedtimeMin - AppSettings.SLEEP_REMINDER_LEAD_MIN
        if (nowMin >= windDownAt && nowMin < settings.bedtimeMin + 60) {
            out += CoachTip(
                TipKind.SleepWindDown,
                listOf(snap.sleepMinHours.toString(), snap.sleepMaxHours.toString()),
                priority = 75,
            )
        } else if (nowMin in (6 * 60)..(11 * 60)) {
            if (snap.sleepHours <= 0.0) {
                out += CoachTip(TipKind.SleepLog, action = ACTION_SLEEP, priority = 40)
            } else if (snap.sleepHours < snap.sleepMinHours - 0.5) {
                out += CoachTip(
                    TipKind.SleepShort,
                    listOf(SleepRules.formatHours(snap.sleepHours), snap.sleepMinHours.toString()),
                    priority = 45,
                )
            }
        }
        return out.sortedByDescending { it.priority }
    }
}
