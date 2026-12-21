# Solar Cleaner (Android)

Native Kotlin + Jetpack Compose app for the ESP32 solar panel cleaning machine.
Everything is free and works offline (no internet, no servers, no paid services).

## Status

| Stage | Description | State |
|---|---|---|
| 1 | Architecture, Gradle, theme/design system | Source written, **not yet compiled** |
| 2 | Screens (splash, dashboard, control, connection, history, settings) | Source written, **not yet compiled** |
| 3 | Room database + DataStore | Source written, **not yet compiled** |
| 4 | ESP32 networking, polling, error handling | Source written, **not yet compiled**, not tested on real hardware |
| 5 | Integration testing (needs your real ESP32) | **Not done** |
| 6 | Debug APK | **No APK exists yet.** Build with Android Studio or the GitHub Actions workflow (`.github/workflows/build-apk.yml`) |

## Known assumptions (verify against your firmware)

Checked against the supplied sketch (WebServer, SoftAP 192.168.4.1):

- Status keys are `connected, Machine, Motor, Pump, LeftLimit, RightLimit`; values are upper case (`IDLE`, `CLEANING`, `STOPPED`, `RUNNING`). The app accepts both capitalisations.
- POST endpoints need no body; the app sends an empty one.
- Each POST replies `{"success":true, ...status}`. A command is shown as confirmed only when HTTP is 2xx AND `success` is true; the returned state is then applied and status re-read.
- Limit switches are shown as "Left/Right" (`LeftLimit`/`RightLimit`); edit `LimitLabels` in `ui/components/MachineUi.kt` once you know which is upper/lower.

## Firmware limitations (not app bugs)

The sketch is a **simulation**: it only flips variables. It does not drive a motor or pump pin, read limit switches (they are always false), reverse direction, or stop on its own. Real motor control, limit handling and a safety timeout must be added in the firmware. The sketch's `/api/test/pump-off` GET route changes state via GET and should be removed before real use.
- Gradle wrapper files are not included; Android Studio creates them on first sync.

## Architecture (MVVM)

```
com.solarcleaner.app
├── di/        AppContainer (manual dependency injection)
├── data/
│   ├── db/        Room entities + DAOs          (Stage 3)
│   ├── prefs/     DataStore settings            (Stage 3)
│   ├── remote/    OkHttp ESP32 client           (Stage 4)
│   └── repo/      Repositories                  (Stages 3-4)
├── domain/    Machine state models, command rules (Stage 4)
└── ui/
    ├── theme/     Colors, typography, spacing   (done)
    ├── components/ Reusable Compose cards       (Stage 2)
    └── screens/   One package per screen + ViewModel (Stage 2)
```

## Build the debug APK (Android Studio, free)

1. Install Android Studio (https://developer.android.com/studio).
2. File > Open > select this `SolarCleaner` folder. Let Gradle sync finish
   (needs internet once, to download libraries).
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Find it at `app/build/outputs/apk/debug/app-debug.apk`; copy to your phone and install
   (allow "install unknown apps" when asked).

Command line equivalent (after the first Android Studio sync): `./gradlew assembleDebug`

If sync suggests newer library versions, the versions in `gradle/libs.versions.toml` are the only place to change.

## Release APK (later)

Build > Generate Signed App Bundle / APK > APK > create a new keystore and keep it
safe (you need the same one for every future update).

## 1.1.0 redesign

- One big element: the machine hero with a live schematic. Threads turn only while the ESP32 reports the motor running, droplets fall only while it reports the pump on, end stops light only when a limit switch is active. No fresh data = dimmed and still.
- Start and Stop are pinned above the navigation bar on Dashboard and Control; command results appear right there. Other screens get a floating Stop.
- Flat label/value rows with dividers instead of a card around every line; History is a flat grouped list.
- Same dark navy / cyan / green tokens as the web control panel (`ui/theme/Color.kt`).
- Logic, database, networking and safety rules are unchanged.

## 1.4.0 - dashboard and Stop button

- The floating Stop button no longer appears on History, Settings and Connection. Start and Stop stay pinned on Dashboard and Control.
- Dashboard rebuilt: header with link status, one machine status card, three quick tiles (Motor, Pump, Updated), water pump switch, recent activity.

## 1.3.0 - simple and polished

- Dashboard cut to three blocks: machine, water pump, recent activity.
- New full-width water pump switch: On is cyan, Off is neutral, with a spinner while a command waits for the ESP32.
- Title Case for titles, buttons and labels across every screen.
- Shorter text on Control, Settings and Connection, with no long paragraphs.
- Behaviour and safety logic are unchanged.

## 1.2.0 cleaner dashboard

- The hero now carries all machine state: status, live diagram (limit-switch name and state under each end stop), Motor / Pump / Updated stats. The separate Limit switches card is gone.
- Water pump is one On/Off switch. Its highlight shows what the ESP32 reports, never what was just tapped; a spinner shows while a command awaits confirmation.
- Dashboard is four blocks: hero, pump, machine information, recent activity. Tighter dock and a flatter diagram.
