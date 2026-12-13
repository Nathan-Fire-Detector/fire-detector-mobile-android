package id.kosgoro.detector.fire.app.ui.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.kosgoro.detector.fire.app.domain.model.AlarmLevel
import id.kosgoro.detector.fire.app.domain.model.ConnectionState
import id.kosgoro.detector.fire.app.domain.model.Telemetry
import id.kosgoro.detector.fire.app.ui.settings.SettingsDialog
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(
                state = state,
                onSettings = { showSettings = true },
                onToggleMonitoring = {
                    if (state.monitoring) viewModel.stopMonitoring() else viewModel.startMonitoring()
                },
            )

            AlarmBanner(state.alarm)
            LastUpdate(state.telemetry)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Temperature", temperatureLabel(state), Modifier.weight(1f))
                MetricCard("Smoke", smokeLabel(state), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Flame", flameLabel(state), Modifier.weight(1f))
                MetricCard("WiFi RSSI", state.telemetry?.let { "${it.rssi} dBm" } ?: "--", Modifier.weight(1f))
            }

            FanCard(state, onFanChange = viewModel::setFan)
            DeviceCard(state)
        }
    }

    if (showSettings) {
        SettingsDialog(
            config = state.config,
            onDismiss = { showSettings = false },
            onSave = {
                viewModel.saveConfig(it)
                showSettings = false
            },
        )
    }
}

@Composable
private fun Header(
    state: DashboardUiState,
    onSettings: () -> Unit,
    onToggleMonitoring: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Fire Detector", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = connectionLabel(state.connection) +
                    if (state.monitoring) " · monitoring" else " · stopped",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onToggleMonitoring) {
            Text(if (state.monitoring) "Stop" else "Start")
        }
        TextButton(onClick = onSettings) { Text("Settings") }
    }
}

@Composable
private fun AlarmBanner(level: AlarmLevel) {
    val (label, color) = when (level) {
        AlarmLevel.FIRE -> "FIRE DETECTED - evacuate" to Color(0xFFD32F2F)
        AlarmLevel.WARNING -> "WARNING - smoke or heat" to Color(0xFFF57C00)
        AlarmLevel.NORMAL -> "All normal" to Color(0xFF388E3C)
    }
    Surface(color = color, shape = MaterialTheme.shapes.medium) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )
    }
}

@Composable
private fun LastUpdate(telemetry: Telemetry?) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }

    val receivedAt = telemetry?.receivedAt ?: 0L
    val ageSeconds = if (receivedAt > 0) ((now - receivedAt) / 1_000).coerceAtLeast(0) else null
    val stale = ageSeconds == null || ageSeconds > 15
    val text = when {
        ageSeconds == null -> "Waiting for device data…"
        stale -> "Updated ${ageSeconds}s ago · stale"
        else -> "Updated ${ageSeconds}s ago"
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun FanCard(state: DashboardUiState, onFanChange: (Boolean) -> Unit) {
    Card {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Fan", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = state.fanState?.let { "state from ${it.source}" } ?: "no state yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { onFanChange(!state.fanOn) },
                enabled = state.connection == ConnectionState.CONNECTED,
            ) {
                Text(if (state.fanOn) "Turn OFF" else "Turn ON")
            }
        }
    }
}

@Composable
private fun DeviceCard(state: DashboardUiState) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Device", style = MaterialTheme.typography.titleMedium)
            Text(
                (if (state.deviceOnline) "Online" else "Offline") +
                    (state.deviceStatus?.firmware?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Broker: ${state.config.host}:${state.config.port}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Device ID: ${state.config.deviceId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun connectionLabel(connection: ConnectionState): String = when (connection) {
    ConnectionState.CONNECTED -> "Connected"
    ConnectionState.CONNECTING -> "Connecting"
    ConnectionState.RECONNECTING -> "Reconnecting"
    ConnectionState.DISCONNECTED -> "Disconnected"
}

private fun temperatureLabel(state: DashboardUiState): String =
    state.telemetry?.temperatureC?.let { "%.1f °C".format(it) } ?: "--"

private fun smokeLabel(state: DashboardUiState): String =
    state.telemetry?.let { "%.0f ppm".format(it.smokePpm) } ?: "--"

private fun flameLabel(state: DashboardUiState): String =
    when (state.telemetry?.flame) {
        true -> "Detected"
        false -> "Clear"
        null -> "--"
    }
