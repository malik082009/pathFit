package com.grittech.pathfit.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.R
import com.grittech.pathfit.domain.DayClock
import com.grittech.pathfit.domain.SleepRules
import com.grittech.pathfit.domain.TodaySnapshot
import com.grittech.pathfit.model.HistoryData
import com.grittech.pathfit.ui.components.FieldCard
import com.grittech.pathfit.ui.components.FitScaffold
import com.grittech.pathfit.ui.components.MutedText
import com.grittech.pathfit.ui.components.SecondaryButton
import com.grittech.pathfit.ui.components.SegmentedToggle
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class DaySummary(
    val key: String,
    val kcal: Int,
    val mealCount: Int,
    val glasses: Int,
    val exerciseMin: Int,
    val sleepHours: Double,
) {
    val hasData get() = mealCount > 0 || glasses > 0 || exerciseMin > 0 || sleepHours > 0
}

private fun summarize(data: HistoryData, key: String): DaySummary {
    val meals = data.meals.filter { it.dayKey == key && it.status in setOf("eaten", "partial") }
    return DaySummary(
        key = key,
        kcal = meals.sumOf { it.kcal },
        mealCount = meals.size,
        glasses = (data.waterMlByDay[key] ?: 0) / TodaySnapshot.WATER_GLASS_ML,
        exerciseMin = data.exercise.filter { it.dayKey == key }.sumOf { it.minutes },
        sleepHours = data.sleep.filter { it.dayKey == key }.sumOf { it.hours },
    )
}

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf<String?>(null) }
    val history = state.history

    fun write(uri: Uri?, format: String) {
        if (uri == null) return
        val file = vm.exportFile(format) ?: return
        vm.setExportBusy(true)
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        // A UTF-8 byte-order mark makes Excel show non-English text correctly.
                        if (format == "csv") out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        out.write(file.second.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            vm.setExportBusy(false)
            vm.postSnackbar(context.getString(if (ok) R.string.history_exported else R.string.history_export_failed))
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { write(it, "csv") }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { write(it, "json") }

    FitScaffold(title = stringResource(R.string.history_title), onBack = onBack) {
        StatusStrip(state.snackbar, state.error) { vm.clearError() }
        MutedText(stringResource(R.string.history_subtitle))
        Spacer(Modifier.height(14.dp))
        val ranges = listOf(7, 30, 90)
        SegmentedToggle(
            options = listOf(
                stringResource(R.string.history_range_7),
                stringResource(R.string.history_range_30),
                stringResource(R.string.history_range_90),
            ),
            selectedIndex = ranges.indexOf(state.historyDays).coerceAtLeast(0),
            onSelect = { vm.loadHistory(ranges[it]) },
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp,
        )
        Spacer(Modifier.height(16.dp))

        if (state.historyLoading && history == null) {
            Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = Mint, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            }
        }
        if (history != null) {
            val keys = DayClock.dayKeysInclusive(history.endKey, state.historyDays, state.draft.timezone).reversed()
            val days = keys.map { summarize(history, it) }
            val withData = days.filter { it.hasData }

            SummaryCard(withData, state.historyDays)
            Spacer(Modifier.height(16.dp))

            if (withData.isEmpty()) {
                MutedText(stringResource(R.string.history_empty))
            }
            withData.forEach { day ->
                val open = expanded == day.key
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardRest)
                        .border(1.dp, if (open) Mint.copy(alpha = 0.5f) else Line, RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        Modifier.fillMaxWidth().clickable { expanded = if (open) null else day.key }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(dayLabel(day.key), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                stringResource(R.string.history_day_summary, String.format(Locale.getDefault(), "%,d", day.kcal), day.glasses, day.exerciseMin),
                                color = InkMuted,
                                fontSize = 12.sp,
                            )
                        }
                        Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = InkMuted)
                    }
                    if (open) DayDetails(history, day)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        FieldCard {
            Text(stringResource(R.string.history_export), color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(4.dp))
            MutedText(stringResource(R.string.history_export_hint))
            Spacer(Modifier.height(12.dp))
            val ready = history != null && !state.exportBusy
            SecondaryButton(
                stringResource(R.string.history_export_csv),
                onClick = { if (ready) vm.exportFile("csv")?.let { csvLauncher.launch(it.first) } },
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                stringResource(R.string.history_export_json),
                onClick = { if (ready) vm.exportFile("json")?.let { jsonLauncher.launch(it.first) } },
            )
        }
        DisclaimerLine()
    }
}

@Composable
private fun SummaryCard(days: List<DaySummary>, range: Int) {
    val kcalDays = days.filter { it.mealCount > 0 }
    val avgKcal = if (kcalDays.isEmpty()) 0 else kcalDays.sumOf { it.kcal } / kcalDays.size
    val waterDays = days.filter { it.glasses > 0 }
    val avgWater = if (waterDays.isEmpty()) 0.0 else waterDays.sumOf { it.glasses }.toDouble() / waterDays.size
    val avgActive = days.sumOf { it.exerciseMin } / range.coerceAtLeast(1)
    val sleepDays = days.filter { it.sleepHours > 0 }
    val avgSleep = if (sleepDays.isEmpty()) 0.0 else sleepDays.sumOf { it.sleepHours } / sleepDays.size
    FieldCard {
        Text(stringResource(R.string.history_average), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat(stringResource(R.string.coach_progress_calories), String.format(Locale.getDefault(), "%,d", avgKcal))
            Stat(stringResource(R.string.coach_progress_water), String.format(Locale.getDefault(), "%.1f", avgWater))
            Stat(stringResource(R.string.coach_progress_activity), "$avgActive")
            Stat(stringResource(R.string.coach_progress_sleep), if (avgSleep > 0) SleepRules.formatHours(avgSleep) else "–")
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.history_average_units), color = InkMuted, fontSize = 11.sp)
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Mint, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(label, color = InkMuted, fontSize = 11.sp)
    }
}

@Composable
private fun DayDetails(data: HistoryData, day: DaySummary) {
    Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(1.dp).background(Line)) {}
        val meals = data.meals.filter { it.dayKey == day.key }
        if (meals.isNotEmpty()) {
            Text(stringResource(R.string.history_meals), color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            meals.forEach { m ->
                Row(Modifier.fillMaxWidth()) {
                    Text("${stringResource(slotLabelRes(m.mealSlot))} · ${m.title}", color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("${m.kcal} kcal", color = InkMuted, fontSize = 13.sp)
                }
            }
        }
        if (day.glasses > 0) {
            Text(stringResource(R.string.history_water), color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(stringResource(R.string.coach_water_value, day.glasses, TodaySnapshot.WATER_GOAL_GLASSES), color = Ink, fontSize = 13.sp)
        }
        val exercise = data.exercise.filter { it.dayKey == day.key }
        if (exercise.isNotEmpty()) {
            Text(stringResource(R.string.history_exercise), color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            exercise.forEach { e ->
                Text(
                    "${stringResource(exerciseLabelRes(e.type))} · ${stringResource(R.string.exercise_entry_detail, e.minutes, e.kcal)}",
                    color = Ink,
                    fontSize = 13.sp,
                )
            }
        }
        val sleep = data.sleep.filter { it.dayKey == day.key }
        if (sleep.isNotEmpty()) {
            Text(stringResource(R.string.history_sleep), color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            sleep.forEach { x -> Text(SleepRules.formatHours(x.hours), color = Ink, fontSize = 13.sp) }
        }
    }
}
