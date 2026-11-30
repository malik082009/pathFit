package com.grittech.pathfit.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grittech.pathfit.R
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@StringRes
fun exerciseLabelRes(key: String): Int = when (key) {
    "walk" -> R.string.exercise_walk
    "run" -> R.string.exercise_run
    "bike" -> R.string.exercise_bike
    "swim" -> R.string.exercise_swim
    "strength" -> R.string.exercise_strength
    "hiit" -> R.string.exercise_hiit
    "yoga" -> R.string.exercise_yoga
    "sport" -> R.string.exercise_sport
    "rope" -> R.string.exercise_rope
    else -> R.string.exercise_other
}

@StringRes
fun slotLabelRes(slot: String): Int = when (slot) {
    "breakfast" -> R.string.slot_breakfast
    "lunch" -> R.string.slot_lunch
    "dinner" -> R.string.slot_dinner
    else -> R.string.slot_snack
}

/** "7:30 AM" or "07:30" following the device's locale and 12/24-hour setting. */
fun timeLabel(minuteOfDay: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        set(Calendar.MINUTE, minuteOfDay % 60)
    }
    return DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(cal.time)
}

/** "Mon, 12 Nov" for a yyyy-MM-dd key, in the user's language. */
fun dayLabel(dayKey: String): String = runCatching {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dayKey) ?: return dayKey
    SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(date)
}.getOrDefault(dayKey)

/** Tappable time row that opens a time picker dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, minuteOfDay: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .clickable { open = true }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = InkMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(timeLabel(minuteOfDay), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Icon(Icons.Filled.AccessTime, contentDescription = null, tint = Mint, modifier = Modifier.padding(start = 8.dp).size(18.dp))
    }
    if (open) {
        val is24 = android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)
        val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24)
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange(state.hour * 60 + state.minute)
                    open = false
                }) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) } },
            text = { TimePicker(state = state) },
        )
    }
}
