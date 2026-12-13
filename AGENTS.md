# AGENTS.md - Android app

Guidance for AI agents and contributors working in `fire-detector-app`.

## Project

- Native Android app for the Fire Detector IoT project.
- Package / applicationId: `id.kosgoro.detector.fire.app`.
- Kotlin 2.2, Jetpack Compose + Material 3, single activity, MVVM with `StateFlow`.
- MQTT through Eclipse Paho; settings in DataStore; JSON parsed with `org.json`.
- minSdk 24, target/compile SDK 37.

## Build and test

Gradle 9.6 requires **JDK 17+**. On this machine:

```bash
export JAVA_HOME="$HOME/.sdkman/candidates/java/21.0.5-tem"
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew installDebug   # needs a connected device/emulator
```

Always run `assembleDebug` and `testDebugUnitTest` after code changes. Do not add
dependencies that need a newer JDK or Android SDK than the project already uses.

## Source layout

```
app/src/main/java/id/kosgoro/detector/fire/app/
  FireDetectorApp.kt     Application + AppContainer (manual DI)
  MainActivity.kt        Starts MqttService, hosts DashboardScreen
  data/mqtt/             MqttManager, Topics, MqttConfig, PayloadCodec
  data/settings/         SettingsRepository (DataStore)
  domain/model/          Plain Kotlin models
  notification/          NotificationHelper (channels + alarm)
  service/               MqttService (foreground, owns connection lifetime)
  ui/dashboard/          DashboardScreen + DashboardViewModel
  ui/settings/           SettingsDialog
  ui/theme/              Material 3 theme
app/src/test/            JVM unit tests
```

## Conventions

- **The MQTT contract is the source of truth.** It lives in
  `fire-detector-doc/api/README.md`. Never rename a topic or payload field in code
  without updating the contract first.
- **No DI framework.** Dependencies are created in `AppContainer` and shared through
  `FireDetectorApp.container`. Use that instead of introducing Hilt/Koin.
- **State flows.** `MqttManager` exposes read-only `StateFlow`/`SharedFlow`; the view
  model combines them into `DashboardUiState`; Compose collects with
  `collectAsStateWithLifecycle`.
- **Authoritative state.** The fan switch reflects `state/fan` (or telemetry), not an
  optimistic local value.
- **Threading.** Paho callbacks arrive on a background thread; `StateFlow` updates are
  thread-safe. UI work stays on the main thread.
- **Service lifetime.** `MqttService` owns the MQTT connection while the app is in the
  background. Settings changes are observed by the service and restart the connection.
- **Parsing.** `PayloadCodec` must never throw: invalid input returns `null`.
- **No secrets in the repo.** `local.properties` and broker credentials are
  machine-specific and must not be committed.

## Testing

- Unit tests for pure logic (codec, view model state) under `app/src/test`.
- Manual end-to-end: run the Wokwi simulation from `fire-detector-wokwi` with the same
  `deviceId`, then check dashboard updates, fan commands and notifications.
- Test scenarios are listed in `fire-detector-doc/testing.md` (TC-A-xx).

## Definition of done

- Code compiles (`assembleDebug`) and unit tests pass.
- The MQTT contract change (if any) is documented first.
- New UI states are reachable and shown correctly.
- The related roadmap item is updated in `fire-detector-doc/roadmap.md`.
