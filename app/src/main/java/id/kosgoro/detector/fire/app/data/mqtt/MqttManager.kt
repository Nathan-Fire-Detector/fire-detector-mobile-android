package id.kosgoro.detector.fire.app.data.mqtt

import android.util.Log
import id.kosgoro.detector.fire.app.domain.model.AlarmEvent
import id.kosgoro.detector.fire.app.domain.model.ConnectionState
import id.kosgoro.detector.fire.app.domain.model.DeviceStatus
import id.kosgoro.detector.fire.app.domain.model.FanState
import id.kosgoro.detector.fire.app.domain.model.Telemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID

/**
 * Owns the single Paho MQTT connection and exposes the contract messages as flows.
 * All payload parsing is delegated to [PayloadCodec].
 */
class MqttManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _connection = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connection: StateFlow<ConnectionState> = _connection.asStateFlow()

    private val _telemetry = MutableStateFlow<Telemetry?>(null)
    val telemetry: StateFlow<Telemetry?> = _telemetry.asStateFlow()

    private val _alarmEvents = MutableSharedFlow<AlarmEvent>(extraBufferCapacity = 8)
    val alarmEvents: SharedFlow<AlarmEvent> = _alarmEvents.asSharedFlow()

    private val _fanState = MutableStateFlow<FanState?>(null)
    val fanState: StateFlow<FanState?> = _fanState.asStateFlow()

    private val _deviceStatus = MutableStateFlow<DeviceStatus?>(null)
    val deviceStatus: StateFlow<DeviceStatus?> = _deviceStatus.asStateFlow()

    private var client: MqttAsyncClient? = null
    private var config: MqttConfig? = null

    fun start(newConfig: MqttConfig) {
        stop()
        config = newConfig
        _connection.value = ConnectionState.CONNECTING

        scope.launch {
            try {
                val clientId = "nathan-app-" + UUID.randomUUID().toString().take(8)
                val newClient = MqttAsyncClient(newConfig.serverUri(), clientId, MemoryPersistence())
                newClient.setCallback(callback)
                client = newClient

                val options = MqttConnectOptions().apply {
                    setCleanSession(true)
                    setConnectionTimeout(10)
                    setKeepAliveInterval(30)
                    setAutomaticReconnect(true)
                    setMaxReconnectDelay(30_000)
                }
                newClient.connect(options).waitForCompletion(CONNECT_TIMEOUT_MS)
                Log.i(TAG, "Connected to ${newConfig.serverUri()}")
            } catch (e: Exception) {
                Log.e(TAG, "Connection failed", e)
                _connection.value = ConnectionState.DISCONNECTED
            }
        }
    }

    fun stop() {
        val oldClient = client
        client = null
        config = null
        _connection.value = ConnectionState.DISCONNECTED
        if (oldClient != null) {
            scope.launch {
                runCatching {
                    if (oldClient.isConnected) oldClient.disconnect().waitForCompletion(2000)
                    oldClient.close()
                }.onFailure { Log.w(TAG, "Error while closing client", it) }
            }
        }
    }

    /** Publishes a fan command on `<root>/cmd/fan` (QoS 1, not retained). */
    fun publishFan(on: Boolean) {
        val currentClient = client ?: return
        val currentConfig = config ?: return
        val payload = if (on) {
            """{"v":1,"action":"on"}"""
        } else {
            """{"v":1,"action":"off"}"""
        }
        val message = MqttMessage(payload.toByteArray()).apply { qos = 1 }

        scope.launch {
            runCatching { currentClient.publish(currentConfig.topics.fanCommand, message) }
                .onFailure { Log.e(TAG, "Fan command failed", it) }
        }
    }

    private val callback = object : MqttCallbackExtended {
        override fun connectComplete(reconnect: Boolean, serverURI: String?) {
            _connection.value = ConnectionState.CONNECTED
            val currentConfig = config ?: return
            scope.launch {
                runCatching { client?.subscribe(currentConfig.topics.wildcard, 1) }
                    .onFailure { Log.e(TAG, "Subscribe failed", it) }
            }
        }

        override fun connectionLost(cause: Throwable?) {
            Log.w(TAG, "Connection lost", cause)
            _connection.value =
                if (config != null) ConnectionState.RECONNECTING else ConnectionState.DISCONNECTED
        }

        override fun messageArrived(topic: String, message: MqttMessage) {
            val currentConfig = config ?: return
            val payload = message.payload.toString(Charsets.UTF_8)
            when (topic) {
                currentConfig.topics.telemetry -> PayloadCodec.telemetry(payload)?.let {
                    _telemetry.value = it.copy(receivedAt = System.currentTimeMillis())
                }

                currentConfig.topics.alarmEvent -> PayloadCodec.alarmEvent(payload)?.let {
                    _alarmEvents.tryEmit(it)
                }

                currentConfig.topics.fanState -> PayloadCodec.fanState(payload)?.let {
                    _fanState.value = it
                }

                currentConfig.topics.status -> PayloadCodec.deviceStatus(payload)?.let {
                    _deviceStatus.value = it
                }
            }
        }

        override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
    }

    private companion object {
        const val TAG = "MqttManager"
        const val CONNECT_TIMEOUT_MS = 15_000L
    }
}
