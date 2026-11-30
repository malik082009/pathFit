package com.grittech.pathfit.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grittech.pathfit.R
import com.grittech.pathfit.ui.theme.InkDim

/** Single source of truth for health and safety wording (store-review sensitive). */
object LegalCopy {
    const val SHORT = "Estimates only. Not medical advice."

    const val FULL =
        "FitPath provides general nutrition and fitness estimates for information only. " +
            "It is not medical advice and does not diagnose, treat or prevent any condition. " +
            "Calorie and nutrient values are approximate. " +
            "Talk to a doctor or registered dietitian before changing your diet or exercise, " +
            "especially if you are pregnant, under 18, have a medical condition, or take medication."

    const val ALLERGEN =
        "Allergen and diet filters use catalogue data and can be incomplete. " +
            "Always check ingredient labels if you have an allergy."

    const val TARGETS =
        "Targets are estimates from standard equations. Actual needs vary from person to person."
}

/** Small, unobtrusive disclaimer line for the bottom of data-heavy screens. */
@Composable
fun DisclaimerNote(modifier: Modifier = Modifier, text: String? = null) {
    val shown = text ?: (stringResource(R.string.legal_targets) + " " + stringResource(R.string.legal_short))
    Row(modifier, verticalAlignment = Alignment.Top) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = InkDim, modifier = Modifier.size(14.dp).padding(top = 1.dp))
        Text(shown, color = InkDim, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(start = 6.dp))
    }
}
