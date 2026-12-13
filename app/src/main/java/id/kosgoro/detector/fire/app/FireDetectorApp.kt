package id.kosgoro.detector.fire.app

import android.app.Application
import android.content.Context
import id.kosgoro.detector.fire.app.data.mqtt.MqttManager
import id.kosgoro.detector.fire.app.data.settings.SettingsRepository

class FireDetectorApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/** Manual dependency container shared by the activity, the service and the view model. */
class AppContainer(context: Context) {
    val settingsRepository = SettingsRepository(context)
    val mqttManager = MqttManager()
}
