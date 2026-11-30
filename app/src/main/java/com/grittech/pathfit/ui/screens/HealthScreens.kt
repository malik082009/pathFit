@file:OptIn(ExperimentalLayoutApi::class)

package com.grittech.pathfit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.R
import com.grittech.pathfit.domain.DayClock
import com.grittech.pathfit.domain.ExerciseCatalog
import com.grittech.pathfit.domain.ProfileRules
import com.grittech.pathfit.domain.SleepRules
import com.grittech.pathfit.ui.components.ChoicePill
import com.grittech.pathfit.ui.components.FieldCard
import com.grittech.pathfit.ui.components.FitScaffold
import com.grittech.pathfit.ui.components.MiniProgress
import com.grittech.pathfit.ui.components.MutedText
import com.grittech.pathfit.ui.components.PrimaryButton
import com.grittech.pathfit.ui.components.RoundStepButton
import com.grittech.pathfit.ui.components.SectionLabel
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.Canvas
import com.grittech.pathfit.ui.theme.CardHighest
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Cyan
import com.grittech.pathfit.ui.theme.Danger
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

// ───────────────────────────── Exercise ─────────────────────────────

@Composable
fun ExerciseScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var type by remember { mutableStateOf("walk") }
    var minutes by remember { mutableStateOf(30) }
    var note by remember { mutableStateOf("") }
    val kcal = ExerciseCatalog.kcal(type, minutes, state.draft.weightKg)
    val goal = state.settings.exerciseGoalMin.coerceAtLeast(1)
    val done = state.exercise.sumOf { it.minutes }

    FitScaffold(
        title = stringResource(R.string.exercise_title),
        onBack = onBack,
        footer = {
            PrimaryButton(
                stringResource(R.string.exercise_save),
                onClick = {
                    vm.logExercise(type, minutes, note)
                    note = ""
                },
                showArrow = false,
            )
        },
    ) {
        StatusStrip(state.snackbar, state.error) { vm.clearError() }
        MutedText(stringResource(R.string.exercise_subtitle))
        Spacer(Modifier.height(14.dp))

        FieldCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.exercise_today), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.exercise_total, done, goal), color = Mint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.height(10.dp))
            MiniProgress(done.toFloat() / goal)
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel(stringResource(R.string.exercise_type_label))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExerciseCatalog.types.forEach { t ->
                ChoicePill(stringResource(exerciseLabelRes(t.key)), type == t.key) { type = t.key }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel(stringResource(R.string.exercise_duration))
        FieldCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundStepButton(plus = false, enabled = minutes > 5, onClick = { minutes = (minutes - 5).coerceAtLeast(5) })
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.exercise_minutes_value, minutes), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.exercise_estimate, kcal), color = Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                RoundStepButton(plus = true, enabled = minutes < 240, onClick = { minutes = (minutes + 5).coerceAtMost(240) })
            }
            Slider(
                value = minutes.toFloat(),
                onValueChange = { minutes = ((it / 5f).roundToInt() * 5).coerceIn(5, 240) },
                valueRange = 5f..240f,
                colors = SliderDefaults.colors(thumbColor = Mint, activeTrackColor = Mint, inactiveTrackColor = CardHighest),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { m -> ChoicePill(stringResource(R.string.exercise_minutes_value, m), minutes == m) { minutes = m } }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardRest)
                .border(1.dp, Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            BasicTextField(
                value = note,
                onValueChange = { note = it.take(120) },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 15.sp),
                cursorBrush = SolidColor(Mint),
                modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                decorationBox = { inner ->
                    if (note.isEmpty()) Text(stringResource(R.string.exercise_note_hint), color = InkMuted, fontSize = 15.sp)
                    inner()
                },
            )
        }

        Spacer(Modifier.height(20.dp))
        if (state.exercise.isEmpty()) {
            MutedText(stringResource(R.string.exercise_none))
        } else {
            state.exercise.sortedByDescending { it.loggedAt }.forEach { entry ->
                LogRow(
                    title = stringResource(exerciseLabelRes(entry.type)),
                    detail = stringResource(R.string.exercise_entry_detail, entry.minutes, entry.kcal),
                    onDelete = { vm.deleteExercise(entry.id) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        DisclaimerLine()
    }
}

// ───────────────────────────── Sleep ─────────────────────────────

@Composable
fun SleepScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var bed by remember { mutableStateOf(state.settings.bedtimeMin) }
    var wake by remember { mutableStateOf(7 * 60) }
    var quality by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { vm.loadHistory(7) }

    val range = SleepRules.recommended(ProfileRules.ageYears(state.draft.dateOfBirth))
    val hours = SleepRules.hoursBetween(bed, wake)
    val verdict = SleepRules.verdict(hours, range)
    val verdictRes = when (verdict) {
        SleepRules.Verdict.Short -> R.string.sleep_verdict_short
        SleepRules.Verdict.OnTarget -> R.string.sleep_verdict_ok
        SleepRules.Verdict.Long -> R.string.sleep_verdict_long
    }
    val verdictColor = when (verdict) {
        SleepRules.Verdict.Short -> Amber
        SleepRules.Verdict.OnTarget -> Mint
        SleepRules.Verdict.Long -> Cyan
    }
    val qualityLabels = listOf(
        R.string.sleep_quality_1, R.string.sleep_quality_2, R.string.sleep_quality_3,
        R.string.sleep_quality_4, R.string.sleep_quality_5,
    )

    FitScaffold(
        title = stringResource(R.string.sleep_title),
        onBack = onBack,
        footer = {
            PrimaryButton(
                stringResource(R.string.sleep_save),
                onClick = { vm.logSleep(bed, wake, quality) },
                showArrow = false,
            )
        },
    ) {
        StatusStrip(state.snackbar, state.error) { vm.clearError() }
        MutedText(stringResource(R.string.sleep_subtitle))
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeField(stringResource(R.string.sleep_bedtime), bed, { bed = it }, Modifier.weight(1f))
            TimeField(stringResource(R.string.sleep_wake), wake, { wake = it }, Modifier.weight(1f))
        }

        Spacer(Modifier.height(14.dp))
        FieldCard {
            Text(stringResource(R.string.sleep_duration, SleepRules.formatHours(hours)), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.sleep_recommended, range.minHours, range.maxHours), color = InkMuted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(verdictRes), color = verdictColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel(stringResource(R.string.sleep_quality))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            qualityLabels.forEachIndexed { index, res ->
                val value = index + 1
                ChoicePill(stringResource(res), quality == value, Modifier.weight(1f)) { quality = if (quality == value) 0 else value }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel(stringResource(R.string.sleep_recent))
        RecentNights(state.history?.sleep.orEmpty(), state.draft.timezone, range.minHours)

        val tonight = state.sleep.sortedByDescending { it.wakeAt }
        if (tonight.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SectionLabel(stringResource(R.string.sleep_logged_today))
            tonight.forEach { entry ->
                LogRow(
                    title = SleepRules.formatHours(entry.hours),
                    detail = "${timeLabelOf(entry.bedtimeAt)} → ${timeLabelOf(entry.wakeAt)}",
                    onDelete = { vm.deleteSleep(entry.id) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        MutedText(stringResource(R.string.sleep_tip))
        DisclaimerLine()
    }
}

private fun timeLabelOf(epochMs: Long): String {
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = epochMs }
    return timeLabel(cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE))
}

@Composable
private fun RecentNights(sleep: List<com.grittech.pathfit.model.SleepLog>, tz: String, goalHours: Int) {
    val today = DayClock.todayKey(tz)
    val days = DayClock.dayKeysInclusive(today, 7, tz)
    val byDay = sleep.groupBy { it.dayKey }.mapValues { (_, rows) -> rows.sumOf { it.hours } }
    if (byDay.isEmpty()) {
        MutedText(stringResource(R.string.sleep_none))
        return
    }
    val maxHours = 10.0
    Row(
        Modifier.fillMaxWidth().height(110.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEach { key ->
            val h = byDay[key] ?: 0.0
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(38.dp)) {
                Text(if (h > 0) String.format(Locale.getDefault(), "%.1f", h) else "–", color = InkMuted, fontSize = 10.sp)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(22.dp)
                        .height((70 * (h / maxHours).coerceIn(0.03, 1.0)).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (h >= goalHours) Mint else if (h > 0) Amber else CardHighest),
                )
                Spacer(Modifier.height(4.dp))
                Text(dayLabel(key).substringBefore(','), color = InkMuted, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

// ───────────────────────────── Shared bits ─────────────────────────────

@Composable
fun LogRow(title: String, detail: String, onDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.action_delete)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(detail, color = InkMuted, fontSize = 12.sp)
        }
        Icon(
            Icons.Filled.DeleteOutline,
            contentDescription = deleteLabel,
            tint = InkMuted,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onDelete).padding(8.dp).size(20.dp),
        )
    }
}

/** Confirmation or error message shown at the top of secondary screens. Auto-dismisses. */
@Composable
fun StatusStrip(message: String?, error: String?, onDismiss: () -> Unit) {
    val text = error ?: message ?: return
    val isError = error != null
    LaunchedEffect(text) {
        delay(if (isError) 6_000 else 2_500)
        onDismiss()
    }
    val tone = if (isError) Danger else Mint
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tone.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (isError) Icons.Filled.ErrorOutline else Icons.Filled.Info, contentDescription = null, tint = tone, modifier = Modifier.size(18.dp))
        Text(text, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close), tint = InkMuted, modifier = Modifier.size(16.dp).clickable(onClick = onDismiss))
    }
}

@Composable
fun DisclaimerLine() {
    Spacer(Modifier.height(16.dp))
    com.grittech.pathfit.ui.components.DisclaimerNote()
}
