<h1 align="center">Power Button</h1>

<p align="center">
  A tiny Android app that adds a big, easy-to-reach <b>power button</b> — and a <b>Quick Settings tile</b> — so you can lock your screen with a single tap.
</p>

<p align="center">
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%2015%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Language" src="https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white">
  <img alt="minSdk" src="https://img.shields.io/badge/minSdk-35-blue">
  <img alt="Dependencies" src="https://img.shields.io/badge/dependencies-none-success">
</p>

<p align="center">
  <img src="screenshots/main.png" width="30%" alt="Main screen">
  <img src="screenshots/setup-guide.png" width="30%" alt="One-time setup guide">
  <img src="screenshots/quick-settings.png" width="30%" alt="Power tile in Quick Settings">
</p>

## Why

Phones keep getting bigger and physical power buttons keep getting harder to reach — and when one breaks, locking the screen becomes a daily annoyance. **Power Button** puts a large, always-available replacement inside Android itself: one big button in the app and one **Power** tile in Quick Settings.

It is a single-module app with **no third-party dependencies** (pure Android framework + Kotlin), built to be small, readable and easy to audit.

## Features

- **Big on-screen power button** — a custom-drawn button with a subtle glow and haptic feedback. One tap locks the screen.
- **Quick Settings tile** — the *Power* tile lives in the notification shade, so locking is always one swipe away.
- **Guided one-time setup** — the app walks you through enabling the Accessibility service, including the "allow restricted settings" step some OEM builds require.
- **Keep it running** — an optional silent, ongoing notification makes the service harder to kill, plus one-tap shortcuts to battery-optimization, background-activity and auto-launch settings.
- **No screen reading** — the Accessibility service is used only to perform a single global action; it declares `canRetrieveWindowContent="false"` and never inspects what is on screen.

### The Quick Settings tile

<p align="center">
  <img src="screenshots/power-tile.png" width="280" alt="Power Quick Settings tile">
</p>

## Requirements

- **Android 15 (API 35) or newer.** The lock-screen global action used here is only available on modern Android, so `minSdk` is pinned to 35.
- To build: **JDK 17+** and the **Android SDK (compile SDK 36)**.

## Getting started

1. Install and open the app.
2. On first launch, tap **Setup guide** (or the button itself) to open the one-time setup.
3. Tap **Open accessibility settings**, then go to **Settings → Accessibility → Downloaded apps → Power Button** and turn the service on.
   - If the toggle is greyed out, open **App info → ⋮ → Allow restricted settings**, then try again.
4. Return to the app — the status turns green and the big button starts working. The app will offer to add the **Power** tile to Quick Settings.

Once set up:

- Tap the big button to lock the screen.
- Tap the **Power** tile in Quick Settings to lock from anywhere.

## Build from source

```bash
# Build a debug APK
./gradlew assembleDebug

# Or install directly onto a connected device / emulator
./gradlew installDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`, for example:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## How it works

Android does not expose a public "lock the screen" API to normal apps. The supported route is an **Accessibility service**: `PowerAccessibilityService` performs the `GLOBAL_ACTION_LOCK_SCREEN` global action when the button or tile is used. `GLOBAL_ACTION_RECENTS` is also used by one of the "keep it running" tips.

The Accessibility service declares `canRetrieveWindowContent="false"` and receives no events — it only holds the capability to lock the screen.

## Permissions

| Permission | Why |
| --- | --- |
| `BIND_ACCESSIBILITY_SERVICE` | Lets the service lock the screen via a global action. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the accessibility service alive with an optional ongoing notification. |
| `POST_NOTIFICATIONS` | Shows that optional ongoing notification (Android 13+). |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Lets the app offer to exempt itself from battery optimization so it keeps working. |

## Project structure

| File | Responsibility |
| --- | --- |
| `MainActivity.kt` | Main screen, status, setup guide and "keep it running" dialogs. |
| `PowerButtonView.kt` | The custom-drawn power button. |
| `PowerAccessibilityService.kt` | Performs lock/recents and (optionally) promotes itself to the foreground. |
| `PowerTileService.kt` | The Quick Settings tile. |
| `TileLongPressActivity.kt` | Locks the screen when the tile is long-pressed. |
| `AccessibilityHelper.kt` | Checks whether the accessibility service is enabled. |
| `ServiceSettings.kt` | Persists the "ongoing notification" preference. |
| `DeviceSettings.kt` | Resolves OEM settings screens (ColorOS / OPPO / OnePlus / realme). |

## Notes & limitations

- **Accessibility warning.** Android shows a warning whenever an app uses an Accessibility service. Power Button only uses it to lock the screen and never reads screen content.
- **OEM background restrictions.** On OPPO / OnePlus / realme / ColorOS devices, Android may switch the accessibility service off after the app is cleaned up. The in-app **Keep it running** section links to the relevant background-activity, auto-launch and battery settings.
- **Not on Google Play.** This is a small sideload-only project; build it yourself or install the debug APK.
