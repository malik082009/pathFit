package com.grittech.pathfit.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.R
import com.grittech.pathfit.data.AppSettings
import com.grittech.pathfit.data.SupportedLanguages
import com.grittech.pathfit.notify.Notifier
import com.grittech.pathfit.ui.components.FieldCard
import com.grittech.pathfit.ui.components.FitScaffold
import com.grittech.pathfit.ui.components.MutedText
import com.grittech.pathfit.ui.components.RoundStepButton
import com.grittech.pathfit.ui.components.SecondaryButton
import com.grittech.pathfit.ui.components.SegmentedToggle
import com.grittech.pathfit.ui.components.findActivity
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import com.grittech.pathfit.ui.theme.OnMint

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state.settings
    val context = LocalContext.current
    var canPost by remember { mutableStateOf(Notifier.canPost(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canPost = Notifier.canPost(context) }
    val requestAccess = rememberNotificationAccess { canPost = Notifier.canPost(context) }
    var showLanguage by remember { mutableStateOf(false) }
    val access = remember(state.entitlementInfo) { vm.accessState() }
    val subscriptionLabel = stringResource(
        when (access.access) {
            com.grittech.pathfit.domain.SubscriptionRules.Access.Trial -> R.string.plan_trial
            com.grittech.pathfit.domain.SubscriptionRules.Access.Subscribed -> R.string.plan_member
            com.grittech.pathfit.domain.SubscriptionRules.Access.Blocked -> R.string.plan_expired
        },
    )
    var showDisclaimer by remember { mutableStateOf(false) }

    fun update(block: (AppSettings) -> AppSettings) = vm.updateSettings(block)

    /** Turning a reminder on should also make sure the system will let us show it. */
    fun toggleReminder(on: Boolean, block: (AppSettings) -> AppSettings) {
        update(block)
        if (on && !canPost) requestAccess()
    }

    FitScaffold(title = stringResource(R.string.settings_title), onBack = onBack) {
        // ── Appearance ──
        GroupTitle(stringResource(R.string.settings_appearance))
        FieldCard {
            Text(stringResource(R.string.settings_theme), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            SegmentedToggle(
                options = listOf(
                    stringResource(R.string.theme_system),
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark),
                ),
                selectedIndex = when (s.themeMode) { "light" -> 1; "dark" -> 2; else -> 0 },
                onSelect = { index -> update { it.copy(themeMode = listOf("system", "light", "dark")[index]) } },
                modifier = Modifier.fillMaxWidth(),
                height = 44.dp,
            )
        }
        Spacer(Modifier.height(10.dp))
        NavLine(
            title = stringResource(R.string.settings_language),
            value = languageName(s.language),
            onClick = { showLanguage = true },
        )

        // ── Reminders ──
        Spacer(Modifier.height(22.dp))
        GroupTitle(stringResource(R.string.settings_reminders))
        MutedText(stringResource(R.string.settings_reminders_hint))
        Spacer(Modifier.height(10.dp))
        if (!canPost && s.anyReminderOn) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Amber.copy(alpha = 0.12f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = Amber, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.settings_notifications_blocked), color = Ink, fontSize = 13.sp, lineHeight = 18.sp)
                }
                TextButton(onClick = requestAccess) { Text(stringResource(R.string.action_enable)) }
            }
            Spacer(Modifier.height(10.dp))
        }
        FieldCard {
            SwitchRow(stringResource(R.string.reminder_meals), s.mealReminders) { on -> toggleReminder(on) { it.copy(mealReminders = on) } }
            SwitchRow(stringResource(R.string.reminder_water), s.waterReminders) { on -> toggleReminder(on) { it.copy(waterReminders = on) } }
            SwitchRow(stringResource(R.string.reminder_exercise), s.exerciseReminder) { on -> toggleReminder(on) { it.copy(exerciseReminder = on) } }
            SwitchRow(stringResource(R.string.reminder_sleep), s.sleepReminder) { on -> toggleReminder(on) { it.copy(sleepReminder = on) } }
            SwitchRow(stringResource(R.string.reminder_goals), s.goalNudges) { on -> toggleReminder(on) { it.copy(goalNudges = on) } }
        }

        Spacer(Modifier.height(16.dp))
        GroupTitle(stringResource(R.string.settings_times))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeField(stringResource(R.string.slot_breakfast), s.breakfastMin, { v -> update { it.copy(breakfastMin = v) } }, Modifier.fillMaxWidth())
            TimeField(stringResource(R.string.slot_lunch), s.lunchMin, { v -> update { it.copy(lunchMin = v) } }, Modifier.fillMaxWidth())
            TimeField(stringResource(R.string.slot_dinner), s.dinnerMin, { v -> update { it.copy(dinnerMin = v) } }, Modifier.fillMaxWidth())
            TimeField(stringResource(R.string.time_workout), s.exerciseMin, { v -> update { it.copy(exerciseMin = v) } }, Modifier.fillMaxWidth())
            TimeField(stringResource(R.string.sleep_bedtime), s.bedtimeMin, { v -> update { it.copy(bedtimeMin = v) } }, Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(16.dp))
        FieldCard {
            Text(stringResource(R.string.time_water_every), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            val options = listOf(60, 120, 180)
            SegmentedToggle(
                options = options.map { stringResource(R.string.hours_short, it / 60) },
                selectedIndex = options.indexOf(s.waterEveryMin).coerceAtLeast(0),
                onSelect = { index -> update { it.copy(waterEveryMin = options[index]) } },
                modifier = Modifier.fillMaxWidth(),
                height = 44.dp,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_exercise_goal), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(stringResource(R.string.exercise_minutes_value, s.exerciseGoalMin), color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                RoundStepButton(plus = false, enabled = s.exerciseGoalMin > 10, onClick = { update { it.copy(exerciseGoalMin = (it.exerciseGoalMin - 5).coerceAtLeast(10)) } })
                Spacer(Modifier.width(10.dp))
                RoundStepButton(plus = true, enabled = s.exerciseGoalMin < 120, onClick = { update { it.copy(exerciseGoalMin = (it.exerciseGoalMin + 5).coerceAtMost(120)) } })
            }
        }

        Spacer(Modifier.height(16.dp))
        GroupTitle(stringResource(R.string.settings_quiet))
        MutedText(stringResource(R.string.settings_quiet_hint))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeField(stringResource(R.string.quiet_from), s.quietStartMin, { v -> update { it.copy(quietStartMin = v) } }, Modifier.weight(1f))
            TimeField(stringResource(R.string.quiet_to), s.quietEndMin, { v -> update { it.copy(quietEndMin = v) } }, Modifier.weight(1f))
        }

        // ── Widget ──
        Spacer(Modifier.height(22.dp))
        GroupTitle(stringResource(R.string.settings_widget))
        FieldCard { MutedText(stringResource(R.string.settings_widget_body)) }

        // ── Subscription ──
        Spacer(Modifier.height(22.dp))
        GroupTitle(stringResource(R.string.settings_subscription))
        NavLine(stringResource(R.string.settings_subscription), subscriptionLabel) { vm.openPaywall() }

        // ── Data & help ──
        Spacer(Modifier.height(22.dp))
        GroupTitle(stringResource(R.string.settings_data))
        NavLine(stringResource(R.string.settings_export), null) { vm.openHistory() }
        Spacer(Modifier.height(8.dp))
        NavLine(stringResource(R.string.settings_help), null) { vm.openHelp() }
        Spacer(Modifier.height(8.dp))
        NavLine(stringResource(R.string.settings_disclaimer), null) { showDisclaimer = true }

        Spacer(Modifier.height(22.dp))
        val version = remember {
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
        }
        Text(
            stringResource(R.string.settings_version, version),
            color = InkMuted,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showLanguage) {
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            confirmButton = { TextButton(onClick = { showLanguage = false }) { Text(stringResource(R.string.action_close)) } },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column {
                    SupportedLanguages.all.forEach { (tag, _) ->
                        val selected = s.language == tag
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showLanguage = false
                                    if (!selected) {
                                        update { it.copy(language = tag) }
                                        context.findActivity().recreate()
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                languageName(tag),
                                color = if (selected) Mint else Ink,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = Mint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            },
        )
    }
    if (showDisclaimer) {
        AlertDialog(
            onDismissRequest = { showDisclaimer = false },
            confirmButton = { TextButton(onClick = { showDisclaimer = false }) { Text(stringResource(R.string.action_got_it)) } },
            title = { Text(stringResource(R.string.settings_disclaimer)) },
            text = {
                Text(
                    listOf(
                        stringResource(R.string.legal_full),
                        stringResource(R.string.legal_allergen),
                        stringResource(R.string.legal_targets),
                    ).joinToString("\n\n"),
                )
            },
        )
    }
}

@Composable
private fun languageName(tag: String): String =
    if (tag == "system") stringResource(R.string.language_system)
    else SupportedLanguages.all.firstOrNull { it.first == tag }?.second ?: tag

@Composable
private fun GroupTitle(text: String) {
    Text(text, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = OnMint, checkedTrackColor = Mint),
        )
    }
}

@Composable
private fun NavLine(title: String, value: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (value != null) Text(value, color = InkMuted, fontSize = 14.sp, modifier = Modifier.padding(end = 6.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = InkMuted)
    }
}
