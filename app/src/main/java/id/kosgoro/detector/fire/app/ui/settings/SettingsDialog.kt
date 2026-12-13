package id.kosgoro.detector.fire.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.kosgoro.detector.fire.app.data.mqtt.MqttConfig

/** Broker and device settings; saving reconnects the MQTT manager via the service. */
@Composable
fun SettingsDialog(
    config: MqttConfig,
    onDismiss: () -> Unit,
    onSave: (MqttConfig) -> Unit,
) {
    var host by remember(config) { mutableStateOf(config.host) }
    var port by remember(config) { mutableStateOf(config.port.toString()) }
    var deviceId by remember(config) { mutableStateOf(config.deviceId) }
    var useTls by remember(config) { mutableStateOf(config.useTls) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connection settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Broker host") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter(Char::isDigit) },
                    label = { Text("Port") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = deviceId,
                    onValueChange = { deviceId = it },
                    label = { Text("Device ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = useTls, onCheckedChange = { useTls = it })
                    Text("TLS")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        MqttConfig(
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 1883,
                            deviceId = deviceId.trim(),
                            useTls = useTls,
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
