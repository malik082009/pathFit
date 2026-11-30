package com.grittech.pathfit.notify

import android.content.res.Resources
import com.grittech.pathfit.R
import com.grittech.pathfit.domain.CoachTip
import com.grittech.pathfit.domain.TipKind

/** Localized wording for coach tips. Used by the in-app card, notifications and the widget. */
object CoachText {
    data class Text(val title: String, val body: String)

    fun slotLabel(res: Resources, slot: String): String = res.getString(
        when (slot) {
            "breakfast" -> R.string.slot_breakfast
            "lunch" -> R.string.slot_lunch
            "dinner" -> R.string.slot_dinner
            else -> R.string.slot_snack
        },
    )

    fun render(res: Resources, tip: CoachTip): Text {
        val a = tip.args
        fun arg(i: Int) = a.getOrNull(i).orEmpty()
        return when (tip.kind) {
            TipKind.MealDue -> Text(
                res.getString(R.string.tip_meal_due_title, slotLabel(res, arg(0)).lowercase()),
                res.getString(R.string.tip_meal_due_body),
            )
            TipKind.StartDay -> Text(res.getString(R.string.tip_start_day_title, arg(0)), res.getString(R.string.tip_start_day_body))
            TipKind.KcalLeft -> Text(res.getString(R.string.tip_kcal_left_title, arg(0)), res.getString(R.string.tip_kcal_left_body))
            TipKind.KcalOver -> Text(res.getString(R.string.tip_kcal_over_title, arg(0)), res.getString(R.string.tip_kcal_over_body))
            TipKind.OnTrack -> Text(res.getString(R.string.tip_on_track_title), res.getString(R.string.tip_on_track_body))
            TipKind.WaterBehind -> Text(res.getString(R.string.tip_water_behind_title), res.getString(R.string.tip_water_behind_body, arg(0), arg(1)))
            TipKind.WaterDone -> Text(res.getString(R.string.tip_water_done_title), res.getString(R.string.tip_water_done_body))
            TipKind.ExerciseDue -> Text(res.getString(R.string.tip_exercise_due_title), res.getString(R.string.tip_exercise_due_body, arg(0)))
            TipKind.ExerciseDone -> Text(res.getString(R.string.tip_exercise_done_title), res.getString(R.string.tip_exercise_done_body, arg(0)))
            TipKind.SleepWindDown -> Text(res.getString(R.string.tip_sleep_wind_title), res.getString(R.string.tip_sleep_wind_body, arg(0), arg(1)))
            TipKind.SleepShort -> Text(res.getString(R.string.tip_sleep_short_title), res.getString(R.string.tip_sleep_short_body, arg(0), arg(1)))
            TipKind.SleepLog -> Text(res.getString(R.string.tip_sleep_log_title), res.getString(R.string.tip_sleep_log_body))
        }
    }
}
