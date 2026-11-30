package com.grittech.pathfit

import com.grittech.pathfit.data.AppSettings
import com.grittech.pathfit.domain.CoachEngine
import com.grittech.pathfit.domain.ExerciseCatalog
import com.grittech.pathfit.domain.ExportBuilder
import com.grittech.pathfit.domain.SleepRules
import com.grittech.pathfit.domain.TipKind
import com.grittech.pathfit.domain.TodaySnapshot
import com.grittech.pathfit.model.ExerciseLog
import com.grittech.pathfit.model.HistoryData
import com.grittech.pathfit.model.MealLog
import com.grittech.pathfit.model.SleepLog
import com.grittech.pathfit.notify.ReminderEvent
import com.grittech.pathfit.notify.ReminderPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthLogicTest {
    private val defaults = AppSettings()
    private val allOff = AppSettings(
        mealReminders = false, waterReminders = false, exerciseReminder = false,
        sleepReminder = false, goalNudges = false,
    )

    // ── Reminder planner ──

    @Test
    fun noReminderFiresInQuietHours() {
        val events = ReminderPlanner.eventsFor(defaults)
        assertTrue(events.isNotEmpty())
        assertTrue(events.none { defaults.inQuietHours(it.minute) })
        assertEquals(events.sortedBy { it.minute }, events)
    }

    @Test
    fun nextReminderWrapsToTomorrowMorning() {
        val lateNight = 23 * 3600 + 50 * 60
        val next = ReminderPlanner.next(lateNight, defaults)
        assertNotNull(next)
        // 8:30 is the earliest reminder: 10 minutes to midnight plus 8.5 hours.
        assertEquals(8 * 60 + 30, next!!.event.minute)
        assertEquals(10L * 60 + 8L * 3600 + 30L * 60, next.delaySeconds)
    }

    @Test
    fun nextReminderIsStrictlyInTheFuture() {
        val atBreakfast = (8 * 60 + 30) * 60
        val next = ReminderPlanner.next(atBreakfast, defaults)!!
        assertTrue(next.delaySeconds > 0)
        assertTrue(next.event.minute > 8 * 60 + 30)
    }

    @Test
    fun switchingEverythingOffSchedulesNothing() {
        assertNull(ReminderPlanner.next(12 * 3600, allOff))
        assertFalse(allOff.anyReminderOn)
    }

    @Test
    fun waterRemindersFollowTheChosenInterval() {
        val s = allOff.copy(waterReminders = true, waterEveryMin = 180)
        val minutes = ReminderPlanner.eventsFor(s).map { it.minute }
        assertEquals(listOf(9 * 60, 12 * 60, 15 * 60, 18 * 60, 21 * 60), minutes)
        assertTrue(ReminderPlanner.eventsFor(s).all { it.kind == ReminderEvent.WATER })
    }

    // ── Coach engine ──

    private fun snap(
        logged: Set<String> = emptySet(),
        water: Int = 0,
        exercise: Int = 0,
        eaten: Int = 0,
        target: Int = 2000,
        sleep: Double = 0.0,
    ) = TodaySnapshot(
        dayKey = "2026-01-01", firstName = "Sam", kcalTarget = target, kcalEaten = eaten,
        loggedSlots = logged, waterMl = water * 250, exerciseMin = exercise, sleepHours = sleep,
    )

    @Test
    fun overdueMealIsFlaggedOnce() {
        val tips = CoachEngine.tips(snap(logged = setOf("breakfast")), defaults, nowMin = 14 * 60)
        val meal = tips.first { it.kind == TipKind.MealDue }
        assertEquals("lunch", meal.args.first())
        assertEquals("${CoachEngine.ACTION_LOG_MEAL}:lunch", meal.action)
    }

    @Test
    fun loggedAndSkippedMealsAreNotNagged() {
        val s = snap(logged = setOf("breakfast", "lunch")).copy(skippedSlots = setOf("dinner"))
        val tips = CoachEngine.tips(s, defaults, nowMin = 22 * 60)
        assertTrue(tips.none { it.kind == TipKind.MealDue })
    }

    @Test
    fun waterNudgeAppearsWhenBehindSchedule() {
        val behind = CoachEngine.tips(snap(logged = setOf("breakfast", "lunch"), water = 1), defaults, nowMin = 16 * 60)
        assertTrue(behind.any { it.kind == TipKind.WaterBehind })
        val done = CoachEngine.tips(snap(logged = setOf("breakfast", "lunch"), water = 8), defaults, nowMin = 16 * 60)
        assertTrue(done.any { it.kind == TipKind.WaterDone })
        assertTrue(done.none { it.kind == TipKind.WaterBehind })
    }

    @Test
    fun exerciseNudgeOnlyAfterWorkoutTimeAndBelowGoal() {
        val s = snap(logged = setOf("breakfast", "lunch"), water = 6)
        assertTrue(CoachEngine.tips(s, defaults, nowMin = 10 * 60).none { it.kind == TipKind.ExerciseDue })
        assertTrue(CoachEngine.tips(s, defaults, nowMin = 18 * 60 + 5).any { it.kind == TipKind.ExerciseDue })
        assertTrue(CoachEngine.tips(s.copy(exerciseMin = 40), defaults, nowMin = 18 * 60 + 5).any { it.kind == TipKind.ExerciseDone })
    }

    @Test
    fun calorieGuidanceMatchesProgress() {
        val logged = setOf("breakfast", "lunch", "dinner")
        val over = CoachEngine.tips(snap(logged = logged, eaten = 2400), defaults, nowMin = 21 * 60)
        assertTrue(over.any { it.kind == TipKind.KcalOver })
        val left = CoachEngine.tips(snap(logged = setOf("breakfast", "lunch"), eaten = 1200), defaults, nowMin = 18 * 60 + 30)
        assertTrue(left.any { it.kind == TipKind.KcalLeft })
        val onTrack = CoachEngine.tips(snap(logged = logged, eaten = 1950), defaults, nowMin = 20 * 60)
        assertTrue(onTrack.any { it.kind == TipKind.OnTrack })
    }

    @Test
    fun sleepTipsMorningAndEvening() {
        assertTrue(CoachEngine.tips(snap(), defaults, nowMin = 9 * 60).any { it.kind == TipKind.SleepLog })
        assertTrue(CoachEngine.tips(snap(sleep = 5.0), defaults, nowMin = 9 * 60).any { it.kind == TipKind.SleepShort })
        assertTrue(CoachEngine.tips(snap(sleep = 8.0), defaults, nowMin = 9 * 60).none { it.kind == TipKind.SleepShort })
        assertTrue(CoachEngine.tips(snap(), defaults, nowMin = 22 * 60 + 20).any { it.kind == TipKind.SleepWindDown })
    }

    @Test
    fun tipsAreOrderedByPriority() {
        val tips = CoachEngine.tips(snap(), defaults, nowMin = 15 * 60)
        assertEquals(tips.sortedByDescending { it.priority }, tips)
    }

    @Test
    fun expectedWaterSpreadsAcrossTheDay() {
        assertEquals(0, CoachEngine.expectedGlasses(6 * 60))
        assertEquals(4, CoachEngine.expectedGlasses(14 * 60))
        assertEquals(8, CoachEngine.expectedGlasses(22 * 60))
    }

    // ── Sleep and exercise ──

    @Test
    fun sleepGuidanceByAge() {
        assertEquals(SleepRules.Range(9, 11), SleepRules.recommended(10))
        assertEquals(SleepRules.Range(8, 10), SleepRules.recommended(16))
        assertEquals(SleepRules.Range(7, 9), SleepRules.recommended(35))
        assertEquals(SleepRules.Range(7, 8), SleepRules.recommended(70))
        assertEquals(SleepRules.Range(7, 9), SleepRules.recommended(null))
    }

    @Test
    fun sleepDurationCrossesMidnight() {
        assertEquals(8.0, SleepRules.hoursBetween(23 * 60, 7 * 60), 0.001)
        assertEquals(6.0, SleepRules.hoursBetween(60, 7 * 60), 0.001)
        assertEquals("7h 30m", SleepRules.formatHours(7.5))
    }

    @Test
    fun sleepVerdicts() {
        val range = SleepRules.Range(7, 9)
        assertEquals(SleepRules.Verdict.Short, SleepRules.verdict(5.5, range))
        assertEquals(SleepRules.Verdict.OnTarget, SleepRules.verdict(8.0, range))
        assertEquals(SleepRules.Verdict.Long, SleepRules.verdict(10.5, range))
    }

    @Test
    fun exerciseCalories() {
        // MET 4.3 × 3.5 × 70 kg / 200 × 30 min
        assertEquals(158, ExerciseCatalog.kcal("walk", 30, 70.0))
        assertTrue(ExerciseCatalog.kcal("run", 30, 70.0) > ExerciseCatalog.kcal("walk", 30, 70.0))
        assertEquals(ExerciseCatalog.find("other").met, ExerciseCatalog.find("nonsense").met, 0.0)
    }

    // ── Export ──

    private val history = HistoryData(
        startKey = "2026-01-01",
        endKey = "2026-01-02",
        meals = listOf(
            MealLog("m1", "2026-01-01", "lunch", "eaten", "Daal, \"special\"", 220, 14.0, 32.0, 6.0, 0L, false, null),
        ),
        waterMlByDay = mapOf("2026-01-01" to 1500),
        exercise = listOf(ExerciseLog("e1", "2026-01-01", "walk", 30, 158, 0L, "=cmd", false)),
        sleep = listOf(SleepLog("s1", "2026-01-02", 0L, 0L, 7.5, 4, false)),
    )

    @Test
    fun csvHasHeaderAndEveryEntryType() {
        val csv = ExportBuilder.csv(history, "UTC")
        val lines = csv.trim().split("\r\n")
        assertTrue(lines.first().startsWith("date,time,entry,name"))
        assertEquals(1 + 4, lines.size)
        listOf("meal", "water", "exercise", "sleep").forEach { type -> assertTrue(lines.any { it.contains(",$type,") }) }
        assertTrue(csv.contains("\"Daal, \"\"special\"\"\""))
    }

    @Test
    fun csvNeutralisesSpreadsheetFormulas() {
        assertEquals("'=cmd", ExportBuilder.csvCell("=cmd"))
        assertEquals("-5", ExportBuilder.csvCell("-5"))
        assertEquals("plain", ExportBuilder.csvCell("plain"))
    }

    @Test
    fun jsonIsEscapedAndNamed() {
        val json = ExportBuilder.json(history, "UTC")
        assertTrue(json.contains("\"app\": \"FitPath\""))
        assertTrue(json.contains("Daal, \\\"special\\\""))
        assertEquals("fitpath-2026-01-01_to_2026-01-02.csv", ExportBuilder.fileName(history, "csv"))
        assertEquals("a\\nb", ExportBuilder.jsonEscape("a\nb"))
    }

    @Test
    fun snapshotGlassMath() {
        assertEquals(3, TodaySnapshot(waterMl = 750).glasses)
        assertEquals(500, TodaySnapshot(kcalTarget = 2000, kcalEaten = 1500).kcalLeft)
    }
}
