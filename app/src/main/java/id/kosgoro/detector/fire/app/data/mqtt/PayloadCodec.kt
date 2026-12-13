package id.kosgoro.detector.fire.app.data.mqtt

import id.kosgoro.detector.fire.app.domain.model.AlarmEvent
import id.kosgoro.detector.fire.app.domain.model.AlarmLevel
import id.kosgoro.detector.fire.app.domain.model.DeviceStatus
import id.kosgoro.detector.fire.app.domain.model.FanState
import id.kosgoro.detector.fire.app.domain.model.Telemetry
import org.json.JSONObject

/**
 * Decodes the JSON payloads of the MQTT contract (v1).
 * Invalid or unexpected payloads return null instead of throwing.
 */
object PayloadCodec {

    private fun JSONObject.optTemperature(name: String): Float? =
        if (isNull(name)) null else optDouble(name).toFloat().takeIf { it > -100f }

    fun telemetry(json: String): Telemetry? = runCatching {
        val o = JSONObject(json)
        Telemetry(
            timestamp = o.optLong("ts"),
            temperatureC = o.optTemperature("temp_c"),
            smokePpm = o.optDouble("smoke_ppm", 0.0).toFloat(),
            smokeRaw = o.optInt("smoke_raw"),
            flame = o.optBoolean("flame"),
            flameRaw = o.optInt("flame_raw"),
            alarm = AlarmLevel.from(o.optString("alarm")),
            fan = o.optBoolean("fan"),
            rssi = o.optInt("rssi"),
        )
    }.getOrNull()

    fun alarmEvent(json: String): AlarmEvent? = runCatching {
        val o = JSONObject(json)
        val reasons = o.optJSONArray("reasons")?.let { array ->
            (0 until array.length()).map { array.optString(it) }
        } ?: emptyList()
        AlarmEvent(
            timestamp = o.optLong("ts"),
            level = AlarmLevel.from(o.optString("level")),
            reasons = reasons,
            temperatureC = o.optTemperature("temp_c"),
            smokePpm = o.optDouble("smoke_ppm", 0.0).toFloat(),
            flame = o.optBoolean("flame"),
        )
    }.getOrNull()

    fun fanState(json: String): FanState? = runCatching {
        val o = JSONObject(json)
        FanState(
            timestamp = o.optLong("ts"),
            fan = o.optBoolean("fan"),
            source = o.optString("source", "unknown"),
        )
    }.getOrNull()

    fun deviceStatus(json: String): DeviceStatus? = runCatching {
        val o = JSONObject(json)
        DeviceStatus(
            online = o.optBoolean("online"),
            ip = o.optString("ip").takeIf { it.isNotBlank() },
            firmware = o.optString("fw").takeIf { it.isNotBlank() },
        )
    }.getOrNull()
}
