package com.grittech.pathfit.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.grittech.pathfit.MainActivity
import com.grittech.pathfit.R

/** Deep links carried by notifications and widget buttons. */
object LaunchActions {
    const val EXTRA = "fp_action"
}

object Notifier {
    const val CH_MEALS = "meals"
    const val CH_WATER = "water"
    const val CH_ACTIVITY = "activity"
    const val CH_SLEEP = "sleep"
    const val CH_GOALS = "goals"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        fun channel(id: String, name: Int, desc: Int) = NotificationChannel(
            id, context.getString(name), NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(desc) }
        manager.createNotificationChannels(
            listOf(
                channel(CH_MEALS, R.string.channel_meals, R.string.channel_meals_desc),
                channel(CH_WATER, R.string.channel_water, R.string.channel_water_desc),
                channel(CH_ACTIVITY, R.string.channel_activity, R.string.channel_activity_desc),
                channel(CH_SLEEP, R.string.channel_sleep, R.string.channel_sleep_desc),
                channel(CH_GOALS, R.string.channel_goals, R.string.channel_goals_desc),
            ),
        )
    }

    /** True when the user has allowed notifications (runtime permission on Android 13+). */
    fun canPost(context: Context): Boolean {
        val allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val permission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return allowed && permission
    }

    @SuppressLint("MissingPermission")
    fun post(context: Context, channel: String, id: Int, title: String, text: String, action: String?) {
        if (!canPost(context)) return
        createChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (action != null) putExtra(LaunchActions.EXTRA, action)
        }
        val pending = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_fitpath)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }
}
