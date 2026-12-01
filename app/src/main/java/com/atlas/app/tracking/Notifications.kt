package com.atlas.app.tracking

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.atlas.app.MainActivity
import com.atlas.app.R
import com.atlas.app.util.Fmt

object Notifications {

    const val CHANNEL_TRACKING = "atlas_tracking"
    const val CHANNEL_GAME = "atlas_game"
    const val TRACKING_NOTIFICATION_ID = 1001

    fun createChannels(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_TRACKING, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.notification_channel_tracking))
                .setDescription(context.getString(R.string.notification_channel_tracking_desc))
                .build()
        )
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_GAME, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName("ATLAS")
                .setDescription("Update misi, level, dan zona")
                .build()
        )
    }

    fun tracking(context: Context, state: TrackingState): Notification {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("ATLAS • ${state.type}")
            .setContentText(
                "${Fmt.distance(state.distanceM)} • ${Fmt.duration(state.durationSec)} • ${Fmt.pace(state.paceSecPerKm)}"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)
            .build()
    }

    fun activityFinished(context: Context, title: String, body: String) {
        NotificationCompat.Builder(context, CHANNEL_GAME)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
            .let { notification ->
                runCatching {
                    NotificationManagerCompat.from(context)
                        .notify(TRACKING_NOTIFICATION_ID + 1, notification)
                }
            }
    }

    fun startForegroundSafely(
        service: android.app.Service,
        notification: Notification
    ) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
        ServiceCompat.startForeground(service, TRACKING_NOTIFICATION_ID, notification, type)
    }

    fun stopForeground(service: android.app.Service) {
        ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }
}
