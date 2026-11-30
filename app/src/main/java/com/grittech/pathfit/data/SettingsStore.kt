package com.grittech.pathfit.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** User-controlled app preferences. Minutes are "minutes after midnight" in local time. */
data class AppSettings(
    /** "system" | "light" | "dark" */
    val themeMode: String = "system",
    /** "system" or a BCP-47 tag from [SupportedLanguages]. */
    val language: String = "system",

    val mealReminders: Boolean = true,
    val waterReminders: Boolean = true,
    val exerciseReminder: Boolean = true,
    val sleepReminder: Boolean = true,
    val goalNudges: Boolean = true,

    val breakfastMin: Int = 8 * 60 + 30,
    val lunchMin: Int = 13 * 60,
    val dinnerMin: Int = 20 * 60,
    val exerciseMin: Int = 18 * 60,
    /** Planned bedtime; the sleep reminder fires [SLEEP_REMINDER_LEAD_MIN] before it. */
    val bedtimeMin: Int = 23 * 60,
    val waterEveryMin: Int = 120,
    val quietStartMin: Int = 22 * 60 + 30,
    val quietEndMin: Int = 7 * 60,

    /** Daily active-minutes goal. */
    val exerciseGoalMin: Int = 30,

    /** The Today screen asks once whether to enable reminders; this remembers a "not now". */
    val notifPromptDismissed: Boolean = false,
) {
    val anyReminderOn get() = mealReminders || waterReminders || exerciseReminder || sleepReminder || goalNudges

    fun inQuietHours(minuteOfDay: Int): Boolean =
        if (quietStartMin <= quietEndMin) minuteOfDay in quietStartMin until quietEndMin
        else minuteOfDay >= quietStartMin || minuteOfDay < quietEndMin

    companion object {
        const val SLEEP_REMINDER_LEAD_MIN = 45
    }
}

object SupportedLanguages {
    /** tag → name in its own language, so users can always find theirs. */
    val all = listOf(
        "system" to "",
        "en" to "English",
        "ur" to "اردو",
        "ar" to "العربية",
        "hi" to "हिन्दी",
        "bn" to "বাংলা",
        "es" to "Español",
        "fr" to "Français",
    )
}

/** SharedPreferences-backed settings with a [StateFlow] for Compose. Safe to read from workers and receivers. */
class SettingsStore private constructor(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(read())
    val flow: StateFlow<AppSettings> = _flow.asStateFlow()

    val current: AppSettings get() = _flow.value

    fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_flow.value)
        _flow.value = next
        write(next)
    }

    private fun read() = AppSettings(
        themeMode = prefs.getString("themeMode", "system") ?: "system",
        language = prefs.getString("language", "system") ?: "system",
        mealReminders = prefs.getBoolean("mealReminders", true),
        waterReminders = prefs.getBoolean("waterReminders", true),
        exerciseReminder = prefs.getBoolean("exerciseReminder", true),
        sleepReminder = prefs.getBoolean("sleepReminder", true),
        goalNudges = prefs.getBoolean("goalNudges", true),
        breakfastMin = prefs.getInt("breakfastMin", 8 * 60 + 30),
        lunchMin = prefs.getInt("lunchMin", 13 * 60),
        dinnerMin = prefs.getInt("dinnerMin", 20 * 60),
        exerciseMin = prefs.getInt("exerciseMin", 18 * 60),
        bedtimeMin = prefs.getInt("bedtimeMin", 23 * 60),
        waterEveryMin = prefs.getInt("waterEveryMin", 120),
        quietStartMin = prefs.getInt("quietStartMin", 22 * 60 + 30),
        quietEndMin = prefs.getInt("quietEndMin", 7 * 60),
        exerciseGoalMin = prefs.getInt("exerciseGoalMin", 30),
        notifPromptDismissed = prefs.getBoolean("notifPromptDismissed", false),
    )

    private fun write(s: AppSettings) {
        prefs.edit()
            .putString("themeMode", s.themeMode)
            .putString("language", s.language)
            .putBoolean("mealReminders", s.mealReminders)
            .putBoolean("waterReminders", s.waterReminders)
            .putBoolean("exerciseReminder", s.exerciseReminder)
            .putBoolean("sleepReminder", s.sleepReminder)
            .putBoolean("goalNudges", s.goalNudges)
            .putInt("breakfastMin", s.breakfastMin)
            .putInt("lunchMin", s.lunchMin)
            .putInt("dinnerMin", s.dinnerMin)
            .putInt("exerciseMin", s.exerciseMin)
            .putInt("bedtimeMin", s.bedtimeMin)
            .putInt("waterEveryMin", s.waterEveryMin)
            .putInt("quietStartMin", s.quietStartMin)
            .putInt("quietEndMin", s.quietEndMin)
            .putInt("exerciseGoalMin", s.exerciseGoalMin)
            .putBoolean("notifPromptDismissed", s.notifPromptDismissed)
            .apply()
    }

    companion object {
        const val PREFS = "fitpath_settings"

        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore =
            instance ?: synchronized(this) { instance ?: SettingsStore(context).also { instance = it } }

        /** Language tag saved by the user, read without creating the store (used before the app context exists). */
        fun savedLanguage(context: Context): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("language", "system") ?: "system"
    }
}
