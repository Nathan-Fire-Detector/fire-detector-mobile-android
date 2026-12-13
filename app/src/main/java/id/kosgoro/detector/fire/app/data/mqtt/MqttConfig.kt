package id.kosgoro.detector.fire.app.data.mqtt

/** Broker and device settings. Persisted by SettingsRepository. */
data class MqttConfig(
    val host: String = "broker.hivemq.com",
    val port: Int = 1883,
    val deviceId: String = "esp32-01-a1b2",
    val useTls: Boolean = false,
) {
    val topics: Topics get() = Topics.forDevice(deviceId)

    fun serverUri(): String = "${if (useTls) "ssl" else "tcp"}://$host:$port"
}
