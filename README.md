# Fire Detector - Android App

Native Android app for the **Fire Detector** IoT project. It connects to the ESP32
device over MQTT, shows live sensor data and alarm state, lets the user control the
fan, and raises local notifications.

| Part | Folder |
|---|---|
| Mobile app (this project) | `fire-detector-app` |
| Documentation (source of truth) | `fire-detector-doc` |
| ESP32 firmware / Wokwi simulation | `fire-detector-wokwi` |

## Features

- **Live dashboard** - temperature, smoke (ppm), flame, WiFi RSSI, alarm level.
- **Alarm banner** - `normal` (green), `warning` (orange), `fire` (red).
- **Fan control** - on/off switch that publishes a command and reflects the device's
  authoritative state.
- **Background monitoring** - a foreground service keeps the MQTT connection alive.
- **Notifications** - high-priority alarm notification on `warning`/`fire`.
- **Configurable connection** - broker host, port, device ID and TLS toggle, persisted
  with DataStore.
- **Offline aware** - shows the device as offline via the MQTT Last Will message.

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM, single activity, `StateFlow` |
| MQTT | Eclipse Paho (`org.eclipse.paho.client.mqttv3`) |
| Persistence | DataStore Preferences |
| JSON | `org.json` |
| Background | Foreground service (`dataSync`) |
| Min / target SDK | 24 / 37 |

## MQTT contract

The app implements the contract documented in
[`fire-detector-doc/api/README.md`](../fire-detector-doc/api/README.md). Topic root:
`nathan/fire/{deviceId}`.

| Topic | Direction | Purpose |
|---|---|---|
| `.../telemetry` | device -> app | Sensor snapshot every 5 s |
| `.../event/alarm` | device -> app | Alarm level transitions |
| `.../state/fan` | device -> app | Actual fan state (retained) |
| `.../cmd/fan` | app -> device | Fan request |
| `.../status` | device -> app | Online status (retained, Last Will) |

Default device ID: `esp32-01-a1b2` (change it in Settings, or in the Wokwi sketch).

## Getting started

### Requirements

- Android Studio (or the Android SDK + Gradle wrapper)
- **JDK 17+** - Gradle 9.6 does not run on JDK 11. In this workspace:

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.5-tem"
```

- Android SDK 37 (`local.properties` points at the SDK)

### Build, test and install

```bash
./gradlew assembleDebug          # build the APK
./gradlew testDebugUnitTest      # unit tests (payload codec)
./gradlew installDebug           # install on a connected device/emulator
```

Or open the project in Android Studio and press Run.

### Try it with the Wokwi simulation

1. Start the Wokwi simulation from `fire-detector-wokwi` (device ID must match).
2. Launch the app - monitoring starts automatically.
3. Watch the dashboard react to the MQ2 / LDR / DS18B20 sliders.
4. Toggle the fan and check the relay/LED in Wokwi.

## Project structure

```
app/src/main/java/id/kosgoro/detector/fire/app/
  FireDetectorApp.kt          Application + manual dependency container
  MainActivity.kt             Single activity, starts the MQTT service
  data/mqtt/                  Paho client, topics, config, payload codec
  data/settings/              DataStore settings
  domain/model/               Telemetry, alarm, fan, status models
  notification/               Channels and notifications
  service/                    Foreground MQTT service
  ui/dashboard/               Dashboard screen + view model
  ui/settings/                Connection settings dialog
  ui/theme/                   Material 3 theme
app/src/test/                 JVM unit tests
```

## Team

- NATHAN RIANDA
- DANI KURNIAWAN
- MUHAMMAD WIRDIAWAN SYAIFULLOH NAJIB
- MOHAMAD RIZKI DAFIANTO
- ALYA IDZIHAN
- IBNU RAMDAN

## Related documents

- [`AGENTS.md`](AGENTS.md) - conventions for AI agents and contributors
- [`DESIGN.md`](DESIGN.md) - UI/UX and interaction design
- [`../fire-detector-doc/README.md`](../fire-detector-doc/README.md) - full project documentation

## License

MIT
