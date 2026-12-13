package id.kosgoro.detector.fire.app.domain.model

/** Alarm level reported by the device. */
enum class AlarmLevel {
    NORMAL,
    WARNING,
    FIRE;

    companion object {
        fun from(value: String?): AlarmLevel = when (value?.lowercase()) {
            "fire" -> FIRE
            "warning" -> WARNING
            else -> NORMAL
        }
    }
}

/** Sensor snapshot from `<root>/telemetry`. */
data class Telemetry(
    val timestamp: Long = 0,
    val receivedAt: Long = 0,
    val temperatureC: Float? = null,
    val smokePpm: Float = 0f,
    val smokeRaw: Int = 0,
    val flame: Boolean = false,
    val flameRaw: Int = 0,
    val alarm: AlarmLevel = AlarmLevel.NORMAL,
    val fan: Boolean = false,
    val rssi: Int = 0,
)

/** Alarm transition from `<root>/event/alarm`. */
data class AlarmEvent(
    val timestamp: Long = 0,
    val level: AlarmLevel = AlarmLevel.NORMAL,
    val reasons: List<String> = emptyList(),
    val temperatureC: Float? = null,
    val smokePpm: Float = 0f,
    val flame: Boolean = false,
)

/** Actual fan state from `<root>/state/fan` (retained). */
data class FanState(
    val timestamp: Long = 0,
    val fan: Boolean = false,
    val source: String = "unknown",
)

/** Device presence from `<root>/status` (retained, Last Will aware). */
data class DeviceStatus(
    val online: Boolean = false,
    val ip: String? = null,
    val firmware: String? = null,
)

/** Connection state of the app's MQTT client. */
enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
}
