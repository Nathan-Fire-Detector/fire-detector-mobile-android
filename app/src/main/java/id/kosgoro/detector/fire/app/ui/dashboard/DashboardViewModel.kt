package id.kosgoro.detector.fire.app.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.kosgoro.detector.fire.app.FireDetectorApp
import id.kosgoro.detector.fire.app.data.mqtt.MqttConfig
import id.kosgoro.detector.fire.app.domain.model.AlarmLevel
import id.kosgoro.detector.fire.app.domain.model.ConnectionState
import id.kosgoro.detector.fire.app.domain.model.DeviceStatus
import id.kosgoro.detector.fire.app.domain.model.FanState
import id.kosgoro.detector.fire.app.domain.model.Telemetry
import id.kosgoro.detector.fire.app.service.MqttService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val config: MqttConfig = MqttConfig(),
    val connection: ConnectionState = ConnectionState.DISCONNECTED,
    val telemetry: Telemetry? = null,
    val fanState: FanState? = null,
    val deviceStatus: DeviceStatus? = null,
    val monitoring: Boolean = false,
) {
    val alarm: AlarmLevel get() = telemetry?.alarm ?: AlarmLevel.NORMAL
    val fanOn: Boolean get() = fanState?.fan ?: telemetry?.fan ?: false
    val deviceOnline: Boolean get() = deviceStatus?.online == true
}

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as FireDetectorApp).container
    private val mqtt = container.mqttManager
    private val settings = container.settingsRepository

    private val sensorState = combine(
        settings.config,
        mqtt.connection,
        mqtt.telemetry,
        mqtt.fanState,
        mqtt.deviceStatus,
    ) { config, connection, telemetry, fanState, deviceStatus ->
        DashboardUiState(
            config = config,
            connection = connection,
            telemetry = telemetry,
            fanState = fanState,
            deviceStatus = deviceStatus,
        )
    }

    val uiState: StateFlow<DashboardUiState> = combine(sensorState, MqttService.running) { state, monitoring ->
        state.copy(monitoring = monitoring)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun setFan(on: Boolean) = mqtt.publishFan(on)

    fun saveConfig(config: MqttConfig) {
        viewModelScope.launch { settings.save(config) }
    }

    fun startMonitoring() = MqttService.start(getApplication())

    fun stopMonitoring() = MqttService.stop(getApplication())
}
