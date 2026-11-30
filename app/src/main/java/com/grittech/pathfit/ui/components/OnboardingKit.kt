package com.grittech.pathfit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grittech.pathfit.domain.OnboardingFlow
import com.grittech.pathfit.ui.theme.Canvas
import com.grittech.pathfit.ui.theme.CardHighest
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import com.grittech.pathfit.ui.theme.OnMint

/** Selected-card tint shared by option tiles. */
val SelectedTint: Color get() = com.grittech.pathfit.ui.theme.SelectedTintColor

/**
 * Onboarding header: back control, "Step n of N", segmented progress, then a left-aligned title and subtitle.
 */
@Composable
fun OnboardHeader(
    step: Int,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
) {
    val total = OnboardingFlow.total
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CardRest)
                        .border(1.dp, Line, CircleShape)
                        .clickable(onClick = onBack)
                        .semantics { contentDescription = "Back" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
            }
            Text("Step $step of $total", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                "  ·  ${OnboardingFlow.steps.getOrElse(step - 1) { "" }}",
                color = InkMuted,
                fontSize = 13.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (index in 1..total) {
                val color by animateColorAsState(
                    when {
                        index < step -> Mint.copy(alpha = 0.55f)
                        index == step -> Mint
                        else -> CardHighest
                    },
                    animationSpec = tween(300),
                    label = "seg$index",
                )
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(title, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = InkMuted, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

/** Field label with an optional info icon that opens a short explanation instead of an inline paragraph. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var showInfo by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (info != null) {
            Box(
                Modifier
                    .padding(start = 2.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { showInfo = true }
                    .semantics { contentDescription = "About $text" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = InkMuted, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
    if (showInfo && info != null) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Got it") } },
            title = { Text(text) },
            text = { Text(info, lineHeight = 20.sp) },
        )
    }
}

/** Pill segmented control with a sliding thumb. [selectedIndex] of -1 shows no selection. */
@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 40.dp,
) {
    BoxWithConstraints(
        modifier
            .height(height)
            .clip(CircleShape)
            .background(Canvas)
            .border(1.dp, Line, CircleShape)
            .padding(3.dp),
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(segment * selectedIndex.coerceAtLeast(0), tween(200), label = "thumb")
        if (selectedIndex >= 0) {
            Box(Modifier.offset(x = offset).width(segment).fillMaxHeight().clip(CircleShape).background(Mint))
        }
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val textColor by animateColorAsState(
                    if (index == selectedIndex) OnMint else InkMuted,
                    animationSpec = tween(200),
                    label = "segText$index",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(role = Role.RadioButton) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/** Circular − / + control used by steppers. */
@Composable
fun RoundStepButton(plus: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(CardHighest)
            .border(BorderStroke(1.dp, Line), CircleShape)
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (plus) "Increase" else "Decrease" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (plus) Icons.Filled.Add else Icons.Filled.Remove, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
    }
}

/** Rounded surface used for grouped controls. */
@Composable
fun FieldCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) { content() }
}
