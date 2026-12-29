# WristRoute

<p align="center">
  <img src="branding/wristroute-logo.svg" width="128" height="128" alt="WristRoute Logo">
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/Platform-Android%20%7C%20Wear%20OS-green?style=flat-square&logo=android" alt="Platform">
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?style=flat-square&logo=kotlin" alt="Kotlin">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-blue?style=flat-square&logo=jetpackcompose" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Version-v1.0.0-0ea5e9?style=flat-square" alt="Version">
</p>

**WristRoute** is an open-source Android companion app that forwards turn-by-turn navigation from **Google Maps** and **OpenStreetMap / GPX routes** to your smartwatch or smartband. It also includes a standalone **Wear OS** app (`:wear`) and a **HarmonyOS Lite Wearable** companion source project (`watch-harmonyos/`) for Huawei Watch GT devices.

---

## Language / Bahasa
* [English (Main)](README.md)
* [Bahasa Indonesia](README.id.md)

---

## Table of Contents
- [Features](#features)
- [Supported Devices](#supported-devices)
- [Installation (Signed APK)](#installation-signed-apk)
- [In-App Update Checker](#in-app-update-checker)
- [Project Structure](#project-structure)
- [Build & Test Locally](#build--test-locally)
- [CI/CD & Release Standards](#cicd--release-standards)
- [HarmonyOS Wear Engine Status](#harmonyos-wear-engine-status)
- [Contributing & License](#contributing--license)

---

## Features
- **Google Maps Turn-by-Turn Relay** — Reads active navigation notifications and delivers crisp directional arrows, street names, distance, and ETA to your wrist.
- **OpenStreetMap & GPX Routes** — Paste a Google Maps route link or calculate a route via OSRM/Nominatim, preview it on an interactive map, and export `.gpx` files.
- **Live Navigation Engine** — Background navigation service with heading-up frames, telemetry, and configurable eco/update intervals.
- **Standalone Wear OS App (`:wear`)** — Connects automatically with the phone app via the Wearable Data Layer using the same `applicationId` and signing key, and supports offline route maneuvers.
- **Visual Device Onboarding** — Choose your watch brand and form factor with live previews.
- **Bilingual UI** — Full English and Indonesian localization.
- **Privacy First** — No backend, no account login, and no analytics.

## Supported Devices
| Platform / Brand | Supported Mode |
| --- | --- |
| **Wear OS** | Standalone Wear OS APK (`:wear`) + Notification Mode |
| **Huawei Watch GT 2–7, Watch 3–6, Ultimate, Buds, Fit, D** | Notification Mode (`watch-harmonyos/` source prepared for DevEco Studio) |
| **Huawei Band 6–11** | Notification Mode |
| **Other Smartwatches & Smartbands** | Notification Mode via your watch companion app |

## Installation (Signed APK)
1. Open the **[GitHub Releases](https://github.com/putuwahyu29/wristroute/releases)** page.
2. Download the signed release APK for your device:
   - **`wristroute-v<version>-universal-release.apk`** — Android phone app (`minSdk 26`).
   - **`wristroute-wear-v<version>-universal-release.apk`** — Optional Wear OS companion app (`minSdk 30`).
3. Allow installation from your browser/file manager if prompted, then install.
4. Grant **Notification Access** and enable forwarding in your watch companion app.

> Only **signed release APKs** are published on GitHub Releases. Debug builds are never published as releases.

## In-App Update Checker
Open **Settings → About App → Check for Updates on GitHub**. WristRoute queries `https://api.github.com/repos/putuwahyu29/wristroute/releases/latest`, compares semantic versions against `BuildConfig.VERSION_NAME`, and provides a direct link to the latest signed phone APK.

## Project Structure
```text
wristroute/
├── app/                     # Phone Android app (:app, Kotlin + Compose + Material 3)
├── wear/                    # Standalone Wear OS app (:wear, minSdk 30)
├── watch-harmonyos/         # DevEco Studio FA Lite Wearable source (Huawei Watch GT)
├── branding/                # Vector logo asset (SVG)
├── CHANGELOG.md
├── LICENSE                  # MIT License
└── .github/workflows/       # Android CI/Release & HarmonyOS HAP validation workflows
```

## Build & Test Locally
**Prerequisites:** JDK 17+, Android SDK 35 (`platforms;android-35`, `build-tools;35.0.0`).

```bash
# Run unit tests and compile debug builds for phone & Wear OS
./gradlew :app:testDebugUnitTest :app:assembleDebug :wear:assembleDebug
```

## CI/CD & Release Standards
- **Workflow:** [`.github/workflows/build-android.yml`](.github/workflows/build-android.yml)
  - On pushes/PRs to `main`: runs unit tests and verifies debug compilation.
  - On version tags (`v*`): **requires** all four signing secrets below (`apksigner verify` runs before upload; the workflow fails instead of falling back to debug builds):
    - `ANDROID_KEYSTORE_BASE64`
    - `ANDROID_KEYSTORE_PASSWORD`
    - `ANDROID_KEY_ALIAS`
    - `ANDROID_KEY_PASSWORD`
  - **Release Title:** `WristRoute vX.Y.Z`
  - **Release Assets:** `wristroute-vX.Y.Z-universal-release.apk` and `wristroute-wear-vX.Y.Z-universal-release.apk`
- **Versioning:** Semantic Versioning (`MAJOR.MINOR.PATCH`). Keep `versionCode` and `versionName` synchronized in `app/build.gradle.kts` and `wear/build.gradle.kts`. Both modules must keep the same `applicationId` and signing key for Wearable Data Layer P2P.
- **HarmonyOS Workflow:** [`.github/workflows/build-harmonyos-hap.yml`](.github/workflows/build-harmonyos-hap.yml) runs manually (`workflow_dispatch`) to validate `watch-harmonyos/` sources; see [`watch-harmonyos/WATCH_SETUP_GUIDE.md`](watch-harmonyos/WATCH_SETUP_GUIDE.md).

## HarmonyOS Wear Engine Status
`HarmonyOsWearEngineBridge` uses reflective binding (`ReflectiveWearEngineTransport`) so Android builds stay green while Huawei Wear Engine approval, SDK coordinates, and `wearPeerFingerprint` are not yet configured. When unconfigured, it cleanly reports `NotConfigured` without crashing.

## Contributing & License
- **Author & Maintainer:** Agus Wahyu Dupayana ([@putuwahyu29](https://github.com/putuwahyu29))
- **License:** [MIT License](LICENSE)
- Contributions, bug reports, and pull requests are welcome. Please keep secrets, keystores, and compiled APKs out of Git commits.
