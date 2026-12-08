<p align="center">
  <a href="README.md">🇷🇺 Русский</a> · <b>🇬🇧 English</b>
</p>

# Power Button

Power Button is a small, dependency-free Android utility that locks the screen from an on-screen button, a Quick Settings tile, and a 1×1 home-screen widget, and can open the system power menu. It was written for a phone with a broken hardware power button: locking the screen no longer requires the physical button.

<p align="center">
  <img alt="minSdk" src="https://img.shields.io/badge/minSdk-34-blue">
  <img alt="Language" src="https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Dependencies" src="https://img.shields.io/badge/dependencies-none-success">
</p>

<p align="center">
  <img src="screenshots/main.png" width="30%" alt="Main screen">
  <img src="screenshots/power-menu.png" width="30%" alt="Power menu">
  <img src="screenshots/setup-guide.png" width="30%" alt="Setup guide">
  <br>
  <img src="screenshots/quick-settings.png" width="30%" alt="Power tile in Quick Settings">
  <img src="screenshots/widget.png" width="30%" alt="Power widget on the home screen">
</p>

## What it does

- **On-screen power button** — a large custom-drawn button with a short haptic tick. One tap locks the screen; a **Power menu** button right below it opens the system power menu (power off, restart, screenshot).
- **Quick Settings tile** — a *Power* tile that locks the screen on tap. Long-press it to open the power menu instead.
- **Home-screen widget** — a 1×1 *Power* widget with the same button design; one tap locks the screen right from the launcher.
- **One-time setup guide** — walks through enabling the Accessibility service, including the "allow restricted settings" step that some OEM builds require.
- **Keep it running** — an optional silent ongoing notification, plus one-tap shortcuts to the battery-optimisation, background-activity and auto-launch settings that OEMs use to kill background services.
- **No screen reading** — the Accessibility service performs only global actions (lock, power menu, recents). It declares `canRetrieveWindowContent="false"` and receives no accessibility events.

## Requirements

- **Android 14 (API 34) or newer.** Screen locking uses the `GLOBAL_ACTION_LOCK_SCREEN` accessibility action; the Quick Settings tile and the `specialUse` foreground-service type used here require API 34, so `minSdk` is 34.
- The app has **no third-party dependencies** — it is plain Android framework + Kotlin.

## Getting started

1. Install and open the app.
2. On first launch, tap **Setup guide** (or the button) to open the one-time setup.
3. Tap **Open accessibility settings**, then go to **Settings → Accessibility → Downloaded apps → Power Button** and turn the service on.
   - If the toggle is greyed out, open **App Info → ⋮ → Allow restricted settings**, then try again.
4. Return to the app — the status turns green and the button starts working. The app will offer to add the **Power** tile to Quick Settings.

Once set up:

- Tap the big button to lock the screen.
- Tap **Power menu** in the app to open the system power menu.
- Tap the **Power** tile in Quick Settings to lock from anywhere; long-press it to open the power menu.
- Long-press the launcher, add the **Power** widget, then tap it — it locks the screen too.

## Build

```bash
./gradlew assembleDebug   # build a debug APK
./gradlew installDebug    # build and install on a connected device/emulator
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## How it works

Android does not expose a public "lock the screen" API to ordinary apps. The supported route is an **Accessibility service**: `PowerAccessibilityService` performs the `GLOBAL_ACTION_LOCK_SCREEN` global action when the button, tile or widget is used, `GLOBAL_ACTION_POWER_DIALOG` for the Power menu button and tile long-press, and `GLOBAL_ACTION_RECENTS` for one of the "keep it running" tips. The service declares `canRetrieveWindowContent="false"` and handles no events — it only holds the capability to lock the screen and open the power menu.

## Permissions

| Permission | Why |
| --- | --- |
| `BIND_ACCESSIBILITY_SERVICE` | Lets the service perform the lock-screen and power-menu global actions. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the accessibility service alive with an optional ongoing notification. |
| `POST_NOTIFICATIONS` | Shows that optional ongoing notification. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Lets the app offer to be exempted from battery optimisation so it keeps working. |

## Project structure

| File | Responsibility |
| --- | --- |
| `MainActivity.kt` | Main screen (lock button and Power menu button), status, setup guide and "keep it running" dialogs. |
| `PowerButtonView.kt` | The custom-drawn power button. |
| `PowerAccessibilityService.kt` | Performs lock / power menu / recents and (optionally) promotes itself to the foreground. |
| `PowerTileService.kt` | The Quick Settings tile. |
| `PowerWidgetProvider.kt` | The 1×1 home-screen widget that locks the screen. |
| `TileLongPressActivity.kt` | Opens the power menu when the tile is long-pressed. |
| `AccessibilityHelper.kt` | Checks whether the accessibility service is enabled. |
| `ServiceSettings.kt` | Persists the "ongoing notification" preference. |
| `DeviceSettings.kt` | Resolves OEM settings screens (ColorOS / OPPO / OnePlus / realme). |

## Notes & limitations

- **Accessibility warning.** Android shows a warning for any app that uses an Accessibility service. Power Button only uses it to lock the screen and open the power menu, and never reads screen content.
- **OEM background restrictions.** On OPPO / OnePlus / realme / ColorOS devices, the system may switch the accessibility service off after the app is cleaned up. The in-app **Keep it running** section links to the relevant background-activity, auto-launch and battery settings.
- **Widget long-press.** Home-screen widgets can't detect long-presses — the launcher uses that gesture to move and resize widgets. The power menu is available from the app's **Power menu** button and by long-pressing the Quick Settings tile.
- **Sideload only.** This is a small personal project, not published on Google Play.
