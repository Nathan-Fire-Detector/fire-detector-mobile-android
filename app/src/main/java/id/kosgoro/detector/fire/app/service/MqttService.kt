package id.kosgoro.detector.fire.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import id.kosgoro.detector.fire.app.FireDetectorApp
import id.kosgoro.detector.fire.app.domain.model.AlarmLevel
import id.kosgoro.detector.fire.app.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Keeps the MQTT connection alive while the app is in the background and
 * posts alarm notifications. The connection itself lives in MqttManager.
 */
class MqttService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notifications: NotificationHelper

    override fun onCreate() {
        super.onCreate()
        _running.value = true

        notifications = NotificationHelper(this)
        notifications.createChannels()
        startForeground(
            NotificationHelper.SERVICE_NOTIFICATION_ID,
            notifications.serviceNotification("Monitoring for fire alarms"),
        )

        val container = (application as FireDetectorApp).container

        scope.launch {
            container.settingsRepository.config
                .distinctUntilChanged()
                .collectLatest { container.mqttManager.start(it) }
        }

        scope.launch {
            // QoS 1 can deliver duplicates: notify once per alarm level change.
            var lastNotifiedLevel: AlarmLevel? = null
            container.mqttManager.alarmEvents.collect { event ->
                when {
                    event.level == AlarmLevel.NORMAL -> lastNotifiedLevel = null
                    event.level != lastNotifiedLevel -> {
                        lastNotifiedLevel = event.level
                        notifications.showAlarm(event)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        scope.cancel()
        (application as FireDetectorApp).container.mqttManager.stop()
        _running.value = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running.asStateFlow()

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, MqttService::class.java),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MqttService::class.java))
        }
    }
}
