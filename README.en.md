# Opusetta

<img src="assets/icon/Opusetta-icon.svg" align="right" width="96" height="96" alt="Opusetta Logo" />

**LSPosed (API 102) Device Region & Environment Guard Module for Android**

[简体中文](README.md) · **English**

A modern Android device-environment spoofing and guard module built on `libxposed` API 102. Tailored for region-sensitive clients such as TargetApp, it provides fine-grained overrides for Telephony/SIM, Locale & TimeZone, GPS/Fused Location (with micro-drift), Device Model (`Build.*`), deterministic `ANDROID_ID`, Wi-Fi sanitization & synthetic nearby APs, and unmetered/VPN masking — paired with a fail-closed Pre-Launch Guard, local IP & anti-ban audit, and a dual Miuix / Material 3 Expressive UI.

![Android](https://img.shields.io/badge/Android-io.github.shintokosei.opusetta-DB7656?logo=android&logoColor=white)
![LSPosed](https://img.shields.io/badge/libxposed-API%20102-3482FF)
![License](https://img.shields.io/badge/License-GPLv3-blue)

<br clear="right" />

---

## Core Features

- **7 Fine-Grained Device Hook Groups (with Per-App Overrides)**: Overrides Telephony/SIM (ISO, MCC/MNC, carrier, cell info), Locale & TimeZone (`Locale`, `LocaleList`, `TimeZone`, `ZoneId`), GPS & GMS Fused Location (with periodic random micro-drift and `isMock` hiding), Device Model (`Build.*`), deterministic `ANDROID_ID`, Wi-Fi sanitization with city-matched synthetic nearby APs, and unmetered network / TUN-VPN masking.
- **Fail-Closed Pre-Launch Guard**: Evaluates raw system baseline signals, blocked-country rules, and proxy state before target app startup and Activity presentation, blocking risky launches before real environment metadata can leak.
- **Live Hot Reload & Scope Management**: Leverages `libxposed` API 102 services to push configuration updates into running target processes without restarting (restart is only required after changing `Build.*` model fields), with built-in app scanning and one-click TargetApp scope requests.
- **Local IP & Anti-Ban Audit + 4-Source Map Picker**: Runs parallel checks against TargetApp edges, IPv4/IPv6 dual-stack, IPPure/IPInfo risk databases, and system DNS with optional exit-IP auto-region matching; includes a zero-API-key AMap / Baidu / Google / OpenStreetMap tile picker with automatic WGS-84 / GCJ-02 / BD-09 coordinate conversion.
- **Rich Presets & JSON Config Backup**: Ships with multi-region carrier presets, pinning, custom region/device editors, full JSON export/import, and optional diagnostic log export.
- **Dual UI Engines, Dynamic HCT Color & Predictive Back**: Live switching between **Miuix** (with Liquid Glass and real-time Gaussian blur) and **Material 3 Expressive**, powered by Monet HCT palettes (Spec 2021 / Spec 2025), 10 palette styles, and customizable predictive back transitions.

---

## Quickstart

1. **Download**: Grab the signed release APK (`Opusetta-v*-release.apk`) — or `Opusetta-v*-debug.apk` for debugging — from [Releases](../../releases).
2. **Enable in LSPosed**: Install the APK, open an LSPosed Manager supporting `libxposed` API 102, enable **Opusetta**, and select your target apps (e.g. `com.example.target`).
3. **Select Region & Audit**: Open Opusetta, run **Local IP Check** on the Home tab, pick a spoof region matching your exit IP, configure Pre-Launch Guard or per-app overrides as needed, and restart the target app.

---

## Build from Source

### Clone Repository
```powershell
git clone https://github.com/ShintoKosei/Opusetta.git
```

### Prerequisites
- **JDK**: JDK 21 (Eclipse Temurin recommended)
- **Android SDK**: API 37.2 (`compileSdk = 37.2`, `minSdk = 27`, `targetSdk = 36`)

### Build & Test Android APKs (`io.github.shintokosei.opusetta`)
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon --console=plain
```
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`

> **Release Signing**: For local signed release builds, place an untracked `keystore.properties` in the project root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) or pass `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` via environment variables. When omitted, release builds fall back to debug signing for local verification.

---

## Privacy, Security & Disclaimer

- **Local-Only Device-Side Scope**: Opusetta only modifies device-side APIs inside your selected hooked target processes. It operates with no proprietary backend servers and collects zero telemetry.
- **Explicit Network Requests Only**: The manager UI only performs read-only network requests when you explicitly trigger Exit IP / Local IP Audit checks or browse map tiles on the Location tab. Service availability still depends on your exit IP reputation.
- **Configuration & Supply-Chain Integrity**: Config import/export uses Android's local Storage Access Framework (SAF). Release artifacts are signed in GitHub Actions via encrypted repository secrets and published with `SHA256SUMS.txt` and SLSA Build Provenance attestations.
- **Disclaimer**: This project is provided strictly for Android system research, privacy testing, and educational use. Do not use it in violation of applicable laws, regulations, or third-party rights. Modifying device environment signals may violate the terms of service of target applications; you assume full responsibility for any risk flags, service restrictions, account suspensions, or other direct or indirect consequences arising from using this software.

---

## Acknowledgments & License

This project builds upon and incorporates the following open-source projects:

- [libxposed/api](https://github.com/libxposed/api) — Modern Xposed API 102 & Service (Apache-2.0)
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) — Miuix KMP UI / Blur / Glass / Nav library (Apache-2.0)
- [AndroidX Jetpack Compose & Material 3](https://developer.android.com/jetpack/compose) — Declarative Android UI toolkit (Apache-2.0)
- [jordond/MaterialKolor](https://github.com/jordond/MaterialKolor) — HCT dynamic palette engine (MIT)
- [mozilla/twemoji-colr](https://github.com/mozilla/twemoji-colr) — Vector font used by this project (CC-BY 4.0 / Apache-2.0)

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) for full terms.
