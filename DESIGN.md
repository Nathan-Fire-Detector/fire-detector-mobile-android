# DESIGN.md - Fire Detector App

UI/UX and interaction design for the Android app. Implementation lives in
`app/src/main/java/id/kosgoro/detector/fire/app/ui/`.

## 1. Product idea

The app is a remote control and alarm panel for a fire detector. It should answer
three questions at a glance:

1. **Is everything okay?** (alarm banner, connection, device status)
2. **What is happening?** (temperature, smoke, flame)
3. **Can I act?** (fan switch)

Primary users are residents who want to be warned and act from their phone, and the
student team demonstrating the system.

## 2. Design principles

- **Glanceable first.** A single dashboard, big values, no navigation depth.
- **Safety over cleverness.** The banner is the most prominent element and uses the
  universal green/orange/red language.
- **The device is the truth.** The fan switch shows the state reported by the device,
  not a local guess, so the UI never claims something that did not happen.
- **Works without the device.** Missing data shows as `--`, the app does not crash or
  block.
- **Simple and native.** Material 3 components, no custom navigation, one screen plus a
  settings dialog.

## 3. Information architecture

```
MainActivity
└── DashboardScreen
    ├── Header (title, connection state, Start/Stop monitoring, Settings)
    ├── AlarmBanner
    ├── Metric cards: Temperature | Smoke
    ├── Metric cards: Flame | WiFi RSSI
    ├── FanCard (switch + source)
    ├── DeviceCard (online, firmware, broker, device ID)
    └── SettingsDialog (host, port, device ID, TLS)
```

There is no bottom navigation in v1; the scope does not justify it.

## 4. Dashboard

### 4.1 Header

| Element | Content |
|---|---|
| Title | "Fire Detector" (`headlineSmall`) |
| Subtitle | Connection state + monitoring state, e.g. `Connected · monitoring` |
| Action 1 | `Start` / `Stop` monitoring (foreground service) |
| Action 2 | `Settings` |

### 4.2 Alarm banner

Full-width `Surface` with a colored background and white text:

| Level | Label | Color |
|---|---|---|
| `normal` | "All normal" | Green `#388E3C` |
| `warning` | "WARNING - smoke or heat" | Orange `#F57C00` |
| `fire` | "FIRE DETECTED - evacuate" | Red `#D32F2F` |

### 4.3 Metric cards

Two rows of two cards. Label (`labelMedium`) + value (`titleLarge`).

| Card | Value | Fallback |
|---|---|---|
| Temperature | `31.4 °C` | `--` |
| Smoke | `907 ppm` | `--` |
| Flame | `Detected` / `Clear` | `--` |
| WiFi RSSI | `-85 dBm` | `--` |

### 4.4 Fan card

`Fan` title, a subtitle with the state source (`auto`, `app`, `boot`), and a Material
`Switch`. Toggling publishes `{"v":1,"action":"on|off"}` to `cmd/fan`; the switch
updates when the device confirms via `state/fan`.

### 4.5 Device card

Shows online/offline, firmware version, broker address and device ID. This doubles as a
debugging aid when the device ID or broker is wrong.

## 5. States

| State | Banner | Metrics | Device card |
|---|---|---|---|
| No data | `normal` (green) | `--` | Offline |
| Connected, normal | Green | Live | Online |
| Warning | Orange | Live | Online |
| Fire | Red | Live | Online |
| Device offline (LWT) | Last level | Last values | Offline |
| Broker disconnected | Last level | Last values | Last known |

The alarm level always comes from the device; the app never re-classifies.

## 6. Colors and typography

- Material 3 dynamic theme (`FireDetectorTheme`), custom app colors for the banner.
- App accent: `--theme-color: #d9480f` on the documentation site; the app keeps the
  Material defaults.
- Typography from the Material 3 scale: `headlineSmall` for the title,
  `titleMedium`/`titleLarge` for cards, `labelMedium` for labels, `bodySmall` for
  secondary text.

## 7. Notifications

| Channel | Importance | Purpose |
|---|---|---|
| `fire_alarm` | High | Alarm transitions (`warning`/`fire`) |
| `mqtt_service` | Low | Ongoing foreground-service notification |

- Alarm notification: title "Fire detected!" / "Fire warning", body with reasons,
  temperature, smoke and flame; tapping opens the app.
- Only transitions produce notifications (the device publishes one event per change).
- Notification permission is requested on first launch (Android 13+).

## 8. Platform behavior

- **Foreground service** (`dataSync`) keeps MQTT connected while the app is in the
  background; it starts with the app and can be stopped from the header.
- **Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`,
  `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`.
- **Reconnect:** the MQTT client reconnects automatically with a capped backoff; a
  settings change restarts the connection.

## 9. Accessibility and polish (backlog)

- Add `contentDescription` to the switch and action buttons.
- Use `strings.xml` for user-visible text and localize to Indonesian (OQ-05).
- Add a stale-data hint when the last telemetry is older than ~15 s.
- Add a confirmation snackbar after a fan command.

## 10. Future

- M4: notification polish, background alarm behavior.
- Later: sensor history chart, multi-device support, Indonesian UI, TLS.
