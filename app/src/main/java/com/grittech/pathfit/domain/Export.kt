package com.grittech.pathfit.domain

import com.grittech.pathfit.model.HistoryData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Turns the user's logs into files they can keep: one CSV for spreadsheets, one JSON for everything else. */
object ExportBuilder {
    private val HEADER = listOf(
        "date", "time", "entry", "name", "meal_slot", "kcal", "protein_g", "carbs_g", "fat_g",
        "water_ml", "duration_min", "sleep_hours", "sleep_quality", "note",
    )

    fun fileName(data: HistoryData, extension: String) = "fitpath-${data.startKey}_to_${data.endKey}.$extension"

    private fun clock(tz: String): SimpleDateFormat =
        SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone(tz.ifBlank { "UTC" }) }

    private fun num(v: Double) = String.format(Locale.US, "%.1f", v)

    fun csv(data: HistoryData, tz: String): String {
        val time = clock(tz)
        fun at(ms: Long) = if (ms > 0) time.format(Date(ms)) else ""
        val rows = mutableListOf<List<String>>()
        data.meals.forEach { m ->
            rows += listOf(
                m.dayKey, at(m.loggedAt), "meal", m.title, m.mealSlot, m.kcal.toString(),
                num(m.proteinG), num(m.carbsG), num(m.fatG), "", "", "", "", m.status,
            )
        }
        data.waterMlByDay.toSortedMap().forEach { (day, ml) ->
            rows += listOf(day, "", "water", "", "", "", "", "", "", ml.toString(), "", "", "", "")
        }
        data.exercise.forEach { e ->
            rows += listOf(
                e.dayKey, at(e.loggedAt), "exercise", e.type, "", e.kcal.toString(),
                "", "", "", "", e.minutes.toString(), "", "", e.note,
            )
        }
        data.sleep.forEach { s ->
            rows += listOf(
                s.dayKey, at(s.bedtimeAt), "sleep", "", "", "", "", "", "", "", "",
                num(s.hours), if (s.quality > 0) s.quality.toString() else "", "",
            )
        }
        val sorted = rows.sortedWith(compareBy({ it[0] }, { it[1] }))
        return (listOf(HEADER) + sorted).joinToString("\r\n") { row -> row.joinToString(",") { csvCell(it) } } + "\r\n"
    }

    internal fun csvCell(value: String): String {
        // Guard against spreadsheet formula injection from free text.
        val safe = if (value.isNotEmpty() && value[0] in "=+-@" && value.toDoubleOrNull() == null) "'$value" else value
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    fun json(data: HistoryData, tz: String): String {
        val time = clock(tz)
        fun at(ms: Long) = if (ms > 0) time.format(Date(ms)) else ""
        fun s(v: String) = "\"" + jsonEscape(v) + "\""
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"app\": \"FitPath\",\n")
        sb.append("  \"note\": ${s(DISCLAIMER)},\n")
        sb.append("  \"range\": {\"start\": ${s(data.startKey)}, \"end\": ${s(data.endKey)}},\n")
        sb.append("  \"meals\": [")
        sb.append(data.meals.joinToString(",") { m ->
            "\n    {\"date\": ${s(m.dayKey)}, \"time\": ${s(at(m.loggedAt))}, \"slot\": ${s(m.mealSlot)}, " +
                "\"name\": ${s(m.title)}, \"status\": ${s(m.status)}, \"kcal\": ${m.kcal}, " +
                "\"protein_g\": ${num(m.proteinG)}, \"carbs_g\": ${num(m.carbsG)}, \"fat_g\": ${num(m.fatG)}}"
        })
        sb.append("\n  ],\n  \"water\": [")
        sb.append(data.waterMlByDay.toSortedMap().entries.joinToString(",") { (d, ml) ->
            "\n    {\"date\": ${s(d)}, \"ml\": $ml}"
        })
        sb.append("\n  ],\n  \"exercise\": [")
        sb.append(data.exercise.joinToString(",") { e ->
            "\n    {\"date\": ${s(e.dayKey)}, \"time\": ${s(at(e.loggedAt))}, \"type\": ${s(e.type)}, " +
                "\"minutes\": ${e.minutes}, \"kcal\": ${e.kcal}, \"note\": ${s(e.note)}}"
        })
        sb.append("\n  ],\n  \"sleep\": [")
        sb.append(data.sleep.joinToString(",") { x ->
            "\n    {\"date\": ${s(x.dayKey)}, \"bedtime\": ${s(at(x.bedtimeAt))}, \"wake\": ${s(at(x.wakeAt))}, " +
                "\"hours\": ${num(x.hours)}, \"quality\": ${x.quality}}"
        })
        sb.append("\n  ]\n}\n")
        return sb.toString()
    }

    internal fun jsonEscape(v: String): String = buildString {
        v.forEach { c ->
            when {
                c == '\\' -> append("\\\\")
                c == '"' -> append("\\\"")
                c == '\n' -> append("\\n")
                c == '\r' -> append("\\r")
                c == '\t' -> append("\\t")
                c < ' ' -> append(String.format(Locale.US, "\\u%04x", c.code))
                else -> append(c)
            }
        }
    }

    const val DISCLAIMER = "Estimates only. Not medical advice."
}
