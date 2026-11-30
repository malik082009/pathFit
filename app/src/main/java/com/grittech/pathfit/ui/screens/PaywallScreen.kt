package com.grittech.pathfit.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.R
import com.grittech.pathfit.billing.PlanOffer
import com.grittech.pathfit.domain.SubscriptionRules
import com.grittech.pathfit.ui.components.FitScaffold
import com.grittech.pathfit.ui.components.PrimaryButton
import com.grittech.pathfit.ui.components.SecondaryButton
import com.grittech.pathfit.ui.components.findActivity
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkDim
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import com.grittech.pathfit.ui.theme.OnMint
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Subscription screen. While the trial runs it can be dismissed; once the trial has ended it is the
 * only way forward, apart from exporting data (the user's data is always theirs).
 */
@Composable
fun PaywallScreen(onClose: () -> Unit, onContinue: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val access = remember(state.entitlementInfo, state.billingMessage) { vm.accessState() }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val plans = state.plans
    val chosen = plans.firstOrNull { it.productId == selectedId }
        ?: plans.firstOrNull { it.period == "year" }
        ?: plans.firstOrNull()
    val subscribed = access.access == SubscriptionRules.Access.Subscribed
    val blocked = access.access == SubscriptionRules.Access.Blocked

    FitScaffold(
        title = stringResource(R.string.paywall_nav_title),
        onBack = onClose,
        footer = {
            if (subscribed) {
                PrimaryButton(stringResource(R.string.paywall_continue), onClick = onContinue, showArrow = false)
                SecondaryButton(stringResource(R.string.paywall_manage), onClick = { openSubscriptionSettings(context, state.entitlementInfo.productId) })
            } else {
                PrimaryButton(
                    if (state.billingBusy) stringResource(R.string.paywall_working) else stringResource(R.string.paywall_subscribe),
                    onClick = { chosen?.let { vm.purchase(context.findActivity(), it) } },
                    enabled = chosen != null && !state.billingBusy,
                    showArrow = false,
                )
                if (blocked) {
                    SecondaryButton(stringResource(R.string.paywall_export), onClick = { vm.openHistory() })
                } else {
                    SecondaryButton(stringResource(R.string.paywall_not_now), onClick = onClose)
                }
                Text(
                    stringResource(R.string.paywall_restore),
                    color = Mint,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !state.billingBusy) { vm.restorePurchases() }.padding(vertical = 6.dp),
                )
            }
        },
    ) {
        // Hero
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Mint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Star, contentDescription = null, tint = Amber, modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(
                    when {
                        subscribed -> R.string.paywall_title_active
                        blocked -> R.string.paywall_title_ended
                        else -> R.string.paywall_title
                    },
                ),
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 31.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    subscribed -> stringResource(R.string.paywall_sub_active)
                    blocked -> stringResource(R.string.paywall_sub_ended)
                    else -> stringResource(R.string.paywall_sub_trial, access.trialDaysLeft ?: SubscriptionRules.TRIAL_DAYS)
                },
                color = InkMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
        }

        state.billingMessage?.let {
            Spacer(Modifier.height(14.dp))
            Text(
                it,
                color = Ink,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Mint.copy(alpha = 0.12f))
                    .clickable { vm.clearBillingMessage() }
                    .padding(12.dp),
            )
        }

        Spacer(Modifier.height(20.dp))
        listOf(R.string.paywall_benefit_1, R.string.paywall_benefit_2, R.string.paywall_benefit_3, R.string.paywall_benefit_4).forEach { res ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Mint, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Text(stringResource(res), color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 10.dp))
            }
        }

        if (subscribed) {
            val end = access.endsAtMs ?: state.entitlementInfo.periodEndMs
            if (end != null) {
                Spacer(Modifier.height(16.dp))
                val date = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date(end))
                Text(
                    stringResource(if (access.willRenew) R.string.paywall_renews else R.string.paywall_ends, date),
                    color = InkMuted,
                    fontSize = 13.sp,
                )
            }
        } else {
            Spacer(Modifier.height(20.dp))
            when {
                state.plansLoading -> Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Mint, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.paywall_loading), color = InkMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp))
                }
                plans.isEmpty() -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.paywall_unavailable), color = InkMuted, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.paywall_retry),
                        color = Mint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(CircleShape).clickable { vm.loadPlans() }.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                else -> {
                    val monthly = plans.firstOrNull { it.period == "month" }
                    val yearly = plans.firstOrNull { it.period == "year" }
                    val savings = SubscriptionRules.yearlySavingsPercent(monthly?.priceMicros, yearly?.priceMicros)
                    plans.forEach { plan ->
                        PlanCard(
                            plan = plan,
                            selected = plan.productId == chosen?.productId,
                            badge = if (plan.period == "year" && savings > 0) stringResource(R.string.paywall_save, savings) else null,
                            onClick = { selectedId = plan.productId },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.paywall_fine_print), color = InkDim, fontSize = 11.sp, lineHeight = 15.sp)
        }
        DisclaimerLine()
    }
}

@Composable
private fun PlanCard(plan: PlanOffer, selected: Boolean, badge: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Mint.copy(alpha = 0.10f) else CardRest)
            .border(if (selected) 2.dp else 1.dp, if (selected) Mint else Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (selected) Mint else Line, CircleShape).background(if (selected) Mint else CardRest),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = OnMint, modifier = Modifier.size(14.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                stringResource(if (plan.period == "year") R.string.paywall_plan_yearly else R.string.paywall_plan_monthly),
                color = Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
            Text(
                stringResource(if (plan.period == "year") R.string.paywall_per_year else R.string.paywall_per_month, plan.price),
                color = InkMuted,
                fontSize = 13.sp,
            )
        }
        if (badge != null) {
            Text(
                badge,
                color = OnMint,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.clip(CircleShape).background(Mint).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** Opens the Google Play page where the user can change or cancel their subscription. */
fun openSubscriptionSettings(context: android.content.Context, productId: String?) {
    val sku = productId?.let { "&sku=$it" }.orEmpty()
    val uri = Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}$sku")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
