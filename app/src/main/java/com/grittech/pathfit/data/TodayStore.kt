package com.grittech.pathfit.data

import android.content.Context
import com.grittech.pathfit.domain.TodaySnapshot
import org.json.JSONArray
import org.json.JSONObject

/**
 * Last known "today" numbers, kept on the device so background workers and the home-screen widget
 * can show and react to them without starting the app or hitting the network.
 */
class TodayStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("fitpath_today", Context.MODE_PRIVATE)

    fun load(): TodaySnapshot {
        val raw = prefs.getString(KEY, null) ?: return TodaySnapshot()
        return runCatching { decode(JSONObject(raw)) }.getOrDefault(TodaySnapshot())
    }

    fun save(snapshot: TodaySnapshot) {
        prefs.edit().putString(KEY, encode(snapshot).toString()).apply()
    }

    /** Epoch ms when free access ends (trial end, or end of a cancelled period). 0 means no known limit. */
    var accessUntilMs: Long
        get() = prefs.getLong("accessUntilMs", 0L)
        set(value) = prefs.edit().putLong("accessUntilMs", value).apply()

    /** True once the trial or subscription has ended, so reminders and the widget stop prompting new logs. */
    fun isBlocked(nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = accessUntilMs
        return until in 1..nowMs
    }

    fun clear() {
        prefs.edit().remove(KEY).remove("accessUntilMs").apply()
    }

    private fun encode(s: TodaySnapshot) = JSONObject().apply {
        put("dayKey", s.dayKey)
        put("firstName", s.firstName)
        put("goal", s.goal)
        put("kcalTarget", s.kcalTarget)
        put("kcalEaten", s.kcalEaten)
        put("loggedSlots", JSONArray(s.loggedSlots.toList()))
        put("skippedSlots", JSONArray(s.skippedSlots.toList()))
        put("waterMl", s.waterMl)
        put("exerciseMin", s.exerciseMin)
        put("sleepHours", s.sleepHours)
        put("sleepMinHours", s.sleepMinHours)
        put("sleepMaxHours", s.sleepMaxHours)
        put("updatedAt", s.updatedAt)
    }

    private fun decode(j: JSONObject) = TodaySnapshot(
        dayKey = j.optString("dayKey"),
        firstName = j.optString("firstName"),
        goal = j.optString("goal", "lose"),
        kcalTarget = j.optInt("kcalTarget"),
        kcalEaten = j.optInt("kcalEaten"),
        loggedSlots = j.optJSONArray("loggedSlots").strings(),
        skippedSlots = j.optJSONArray("skippedSlots").strings(),
        waterMl = j.optInt("waterMl"),
        exerciseMin = j.optInt("exerciseMin"),
        sleepHours = j.optDouble("sleepHours", 0.0),
        sleepMinHours = j.optInt("sleepMinHours", 7),
        sleepMaxHours = j.optInt("sleepMaxHours", 9),
        updatedAt = j.optLong("updatedAt"),
    )

    private fun JSONArray?.strings(): Set<String> {
        if (this == null) return emptySet()
        return buildSet { for (i in 0 until length()) optString(i).takeIf { it.isNotBlank() }?.let(::add) }
    }

    companion object {
        private const val KEY = "snapshot"
    }
}
