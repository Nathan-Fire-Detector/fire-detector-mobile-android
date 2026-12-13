package id.kosgoro.detector.fire.app.notification

import android.Manifest
import android.app.Notification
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
import id.kosgoro.detector.fire.app.MainActivity
import id.kosgoro.detector.fire.app.domain.model.AlarmEvent
import id.kosgoro.detector.fire.app.domain.model.AlarmLevel
import java.util.concurrent.atomic.AtomicInteger

/** Creates the channels and shows the monitoring and alarm notifications. */
class NotificationHelper(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "Fire alarm",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Fire and smoke alarms from the device" }
        val serviceChannel = NotificationChannel(
            SERVICE_CHANNEL_ID,
            "Monitoring",
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = "Keeps the MQTT connection alive" }
        manager.createNotificationChannels(listOf(alarmChannel, serviceChannel))
    }

    fun serviceNotification(text: String): Notification =
        NotificationCompat.Builder(context, SERVICE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Fire Detector")
            .setContentText(text)
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    fun showAlarm(event: AlarmEvent) {
        if (event.level == AlarmLevel.NORMAL) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val title = if (event.level == AlarmLevel.FIRE) "Fire detected!" else "Fire warning"
        val details = buildList {
            if (event.reasons.isNotEmpty()) add(event.reasons.joinToString(", ") { it })
            event.temperatureC?.let { add("%.1f °C".format(it)) }
            add("%.0f ppm smoke".format(event.smokePpm))
            if (event.flame) add("flame")
        }.joinToString(" · ")

        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(details)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(ALARM_NOTIFICATION_ID.getAndIncrement(), notification)
    }

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val SERVICE_CHANNEL_ID = "mqtt_service"
        const val ALARM_CHANNEL_ID = "fire_alarm"
        const val SERVICE_NOTIFICATION_ID = 1
        private val ALARM_NOTIFICATION_ID = AtomicInteger(2)
    }
}
