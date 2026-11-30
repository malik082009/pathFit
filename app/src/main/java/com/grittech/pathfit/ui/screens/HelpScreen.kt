package com.grittech.pathfit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grittech.pathfit.R
import com.grittech.pathfit.ui.components.FitScaffold
import com.grittech.pathfit.ui.components.MutedText
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint

private val helpItems = listOf(
    R.string.help_q1 to R.string.help_a1,
    R.string.help_q2 to R.string.help_a2,
    R.string.help_q3 to R.string.help_a3,
    R.string.help_q4 to R.string.help_a4,
    R.string.help_q5 to R.string.help_a5,
    R.string.help_q6 to R.string.help_a6,
    R.string.help_q7 to R.string.help_a7,
    R.string.help_q8 to R.string.help_a8,
)

@Composable
fun HelpScreen(onBack: () -> Unit) {
    var open by remember { mutableStateOf<Int?>(0) }
    FitScaffold(title = stringResource(R.string.help_title), onBack = onBack) {
        MutedText(stringResource(R.string.help_subtitle))
        Spacer(Modifier.height(14.dp))
        helpItems.forEachIndexed { index, (q, a) ->
            val expanded = open == index
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardRest)
                    .border(1.dp, if (expanded) Mint.copy(alpha = 0.5f) else Line, RoundedCornerShape(16.dp)),
            ) {
                Row(
                    Modifier.fillMaxWidth().clickable { open = if (expanded) null else index }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(q), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = InkMuted)
                }
                if (expanded) {
                    Text(
                        stringResource(a),
                        color = InkMuted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    )
                }
            }
        }
        DisclaimerLine()
    }
}
