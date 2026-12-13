package id.kosgoro.detector.fire.app.data.mqtt

/** MQTT topics for one device, as defined in fire-detector-doc/api/README.md. */
data class Topics(val root: String) {
    val telemetry: String = "$root/telemetry"
    val alarmEvent: String = "$root/event/alarm"
    val fanState: String = "$root/state/fan"
    val fanCommand: String = "$root/cmd/fan"
    val status: String = "$root/status"
    val wildcard: String = "$root/#"

    companion object {
        fun forDevice(deviceId: String): Topics = Topics("nathan/fire/$deviceId")
    }
}
