package com.grittech.pathfit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.Cyan
import com.grittech.pathfit.ui.theme.Ink

/** Copy for the sync indicator; pure so it can be unit-tested. */
object SyncCopy {
    fun message(offline: Boolean, pending: Int): String? = when {
        offline && pending > 0 -> "Offline · $pending ${changes(pending)} saved on this device and will sync when you're back online."
        offline -> "You're offline. Anything you log is saved on this device and syncs later."
        pending > 0 -> "Syncing $pending ${changes(pending)}…"
        else -> null
    }

    private fun changes(n: Int) = if (n == 1) "change" else "changes"
}

/** Shows connectivity and queued-write state. Hidden when everything is synced. */
@Composable
fun SyncBanner(offline: Boolean, pending: Int, modifier: Modifier = Modifier) {
    val message = SyncCopy.message(offline, pending)
    AnimatedVisibility(message != null, modifier = modifier) {
        val tone = if (offline) Amber else Cyan
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tone.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (offline) Icons.Filled.CloudOff else Icons.Filled.CloudSync,
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(18.dp),
            )
            Text(message.orEmpty(), color = Ink, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(start = 10.dp))
        }
    }
}
