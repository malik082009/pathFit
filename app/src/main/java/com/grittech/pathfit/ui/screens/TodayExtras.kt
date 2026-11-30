package com.grittech.pathfit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.R
import com.grittech.pathfit.domain.CoachEngine
import com.grittech.pathfit.domain.DayClock
import com.grittech.pathfit.domain.SleepRules
import com.grittech.pathfit.domain.TodaySnapshot
import com.grittech.pathfit.notify.CoachText
import com.grittech.pathfit.notify.Notifier
import com.grittech.pathfit.ui.components.MiniProgress
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.Canvas
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Cyan
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import com.grittech.pathfit.ui.theme.OnMint
import java.util.Calendar
import java.util.Locale

/**
 * Quick-log shortcuts, today's goal progress and the coach tip. Sits at the top of the Today tab so
 * the common actions are always one tap away.
 */
@Composable
fun TodayHealthSection(onOpenQuickLog: (String) -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val res = context.resources
    val snap = remember(state) { vm.todaySnapshot() }
    val settings = state.settings

    TrialBanner()
    Spacer(Modifier.height(14.dp))
    SectionHeading(stringResource(R.string.quick_log_title))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickTile(Icons.Filled.Restaurant, stringResource(R.string.quick_meal), Mint, Modifier.weight(1f)) { onOpenQuickLog(state.selectedSlot) }
        QuickTile(Icons.Filled.WaterDrop, stringResource(R.string.quick_water), Cyan, Modifier.weight(1f)) { vm.addGlass() }
        QuickTile(Icons.Filled.FitnessCenter, stringResource(R.string.quick_exercise), Amber, Modifier.weight(1f)) { vm.openExercise() }
        QuickTile(Icons.Filled.Bedtime, stringResource(R.string.quick_sleep), Mint, Modifier.weight(1f)) { vm.openSleep() }
    }

    if (snap != null) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProgressTile(
                stringResource(R.string.coach_progress_water),
                stringResource(R.string.coach_water_value, snap.glasses, TodaySnapshot.WATER_GOAL_GLASSES),
                snap.glasses.toFloat() / TodaySnapshot.WATER_GOAL_GLASSES,
                Cyan,
                Modifier.weight(1f),
            )
            ProgressTile(
                stringResource(R.string.coach_progress_activity),
                stringResource(R.string.coach_activity_value, snap.exerciseMin, settings.exerciseGoalMin),
                snap.exerciseMin.toFloat() / settings.exerciseGoalMin.coerceAtLeast(1),
                Amber,
                Modifier.weight(1f),
            )
            ProgressTile(
                stringResource(R.string.coach_progress_sleep),
                if (snap.sleepHours > 0) SleepRules.formatHours(snap.sleepHours) else "–",
                (snap.sleepHours / snap.sleepMinHours.coerceAtLeast(1)).toFloat(),
                Mint,
                Modifier.weight(1f),
            )
        }

        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val tip = remember(snap, settings, nowMin / 15) { CoachEngine.tips(snap, settings, nowMin).firstOrNull() }
        Spacer(Modifier.height(14.dp))
        CoachCard(
            title = tip?.let { CoachText.render(res, it).title } ?: stringResource(R.string.coach_title),
            body = tip?.let { CoachText.render(res, it).body } ?: stringResource(R.string.coach_all_good),
            actionLabel = tip?.action?.let { stringResource(R.string.coach_do_it) },
            onAction = {
                vm.handleLaunchAction(tip?.action)
                vm.consumeLaunchAction()
            },
        )
    }

    // One-time offer to switch reminders on.
    val canPost = remember(state.settings) { Notifier.canPost(context) }
    val requestAccess = rememberNotificationAccess()
    if (!canPost && !settings.notifPromptDismissed && settings.anyReminderOn) {
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CardRest)
                .border(1.dp, Mint.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Mint, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.notif_prompt_title), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.notif_prompt_body), color = InkMuted, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.notif_prompt_enable),
                    color = OnMint,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(CircleShape).background(Mint).clickable { requestAccess() }.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                Text(
                    stringResource(R.string.notif_prompt_later),
                    color = InkMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(CircleShape).clickable { vm.updateSettings { it.copy(notifPromptDismissed = true) } }.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun QuickTile(icon: ImageVector, label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ProgressTile(label: String, value: String, fraction: Float, tint: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Text(label, color = InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(value, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        MiniProgress(fraction, color = tint)
    }
}

@Composable
private fun CoachCard(title: String, body: String, actionLabel: String?, onAction: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(com.grittech.pathfit.ui.components.SelectedTint)
            .border(1.dp, Mint.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Mint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Mint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(body, color = InkMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        if (actionLabel != null) {
            Text(
                actionLabel,
                color = OnMint,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.clip(CircleShape).background(Mint).clickable(onClick = onAction).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** Entry point to the history and export screen, shown at the top of the Diary tab. */
@Composable
fun HistoryEntryCard(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Cyan.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Cyan, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.history_title), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(stringResource(R.string.history_entry_subtitle), color = InkMuted, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = InkMuted)
    }
}

/** "Free trial: N days left" with a Subscribe shortcut. Turns amber for the last two days. */
@Composable
fun TrialBanner() {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val access = remember(state.entitlementInfo) { vm.accessState() }
    if (access.access != com.grittech.pathfit.domain.SubscriptionRules.Access.Trial) return
    val days = access.trialDaysLeft ?: return
    val tone = if (days <= 2) Amber else Mint
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tone.copy(alpha = 0.12f))
            .border(1.dp, tone.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable { vm.openPaywall() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (days <= 1) stringResource(R.string.trial_banner_last) else stringResource(R.string.trial_banner_days, days),
            color = Ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(R.string.trial_banner_cta),
            color = OnMint,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.clip(CircleShape).background(tone).padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
