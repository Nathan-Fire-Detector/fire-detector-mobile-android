package id.kosgoro.detector.fire.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.kosgoro.detector.fire.app.data.mqtt.MqttConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Persists broker/device settings with DataStore. */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val HOST = stringPreferencesKey("broker_host")
        val PORT = intPreferencesKey("broker_port")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val TLS = booleanPreferencesKey("use_tls")
    }

    val config: Flow<MqttConfig> = context.settingsDataStore.data.map { prefs ->
        val defaults = MqttConfig()
        MqttConfig(
            host = prefs[Keys.HOST] ?: defaults.host,
            port = prefs[Keys.PORT] ?: defaults.port,
            deviceId = prefs[Keys.DEVICE_ID] ?: defaults.deviceId,
            useTls = prefs[Keys.TLS] ?: defaults.useTls,
        )
    }

    suspend fun save(config: MqttConfig) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HOST] = config.host
            prefs[Keys.PORT] = config.port
            prefs[Keys.DEVICE_ID] = config.deviceId
            prefs[Keys.TLS] = config.useTls
        }
    }
}
