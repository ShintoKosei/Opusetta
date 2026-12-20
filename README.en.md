# Opusetta

<img src="assets/icon/opusetta-icon.svg" align="right" width="96" height="96" alt="Opusetta Logo" />

**LSPosed (API 102) Device Region & Environment Guard Module for Android**

[简体中文](README.md) · **English**

A modern Android device-environment spoofing and guard module built on `libxposed` API 102. Designed for region-sensitive Android applications such as Claude, it provides fine-grained overrides for Telephony/SIM, TimeZone, Locale & Configuration, GPS/Fused Location (with micro-drift), Device Model (`Build.*`), deterministic `ANDROID_ID`, Wi-Fi sanitization & synthetic nearby APs, and unmetered/VPN masking — paired with a fail-closed Pre-Launch Guard, local IP & environment audit, and a dual Miuix / Material 3 Expressive UI.

> Blending *Opus* (Latin for a musical work) with the Italian diminutive suffix *-etta* (as in *operetta*, echoing small-form pieces like a *sonatina*), **Opusetta** means *"a little opus"*—reflected in its two-tone `Opus` + `etta` wordmark and nimble, under 4 MB footprint.

![Android](https://img.shields.io/badge/Android-io.github.shintokosei.opusetta-DB7656?logo=android&logoColor=white)
![LSPosed](https://img.shields.io/badge/libxposed-API%20102-3482FF)
[![Translation status](https://l10n.8526.nl/widget/opusetta/svg-badge.svg)](https://l10n.8526.nl/engage/opusetta/)
[![License: SCNC-1.0](https://img.shields.io/badge/License-SCNC--1.0-red.svg)](LICENSE)

<br clear="right" />

---

## Screenshots

<p align="center">
  <img src="assets/screenshots/preview.jpg" alt="Opusetta Preview" width="100%" />
</p>

---

## Core Features

- **8 Independent Signal Groups (with Per-App Overrides)**: Overrides Telephony/SIM (ISO, MCC/MNC, carrier, cell info), TimeZone (`TimeZone`, `ZoneId`), Locale & Configuration (`Locale`, `LocaleList`, `Configuration` — decoupled from TimeZone with built-in Google / Gemini locale exemption), GPS & GMS Fused Location (with periodic random micro-drift and `isMock` hiding), Device Model (`Build.*`), deterministic `ANDROID_ID`, Wi-Fi sanitization with city-matched synthetic nearby APs, and unmetered network / TUN-VPN masking.
- **Fail-Closed Pre-Launch Guard**: Evaluates raw system baseline signals, blocked-country rules, and proxy state before target app startup and Activity presentation, blocking risky launches before real environment metadata can leak.
- **Lock-Free Live Config & Dual-Framework Adaptation**: Built on `libxposed` API 102 services, runtime configuration takes effect live inside target processes via a lock-free memory snapshot (zero main-thread I/O stalls; restarting the target app is only required after changing static `Build.*` model fields). The Home screen supports bidirectional sub-second activation detection, automatic framework branding, and one-click scope management for both **LSPosed** and **Vector**.
- **Local IP & Environment Audit + 4-Source Map Picker**: Runs parallel checks against target service edges, IPv4/IPv6 dual-stack, IPPure/IPInfo risk databases, and system DNS with optional exit-IP auto-region matching, plus **one-tap companion domain routing rule export (Clash · Mihomo / Sing-box / v2rayNG)**; includes a zero-API-key AMap / Baidu / Google / OpenStreetMap tile picker with automatic WGS-84 / GCJ-02 / BD-09 coordinate conversion.
- **Multi-Region Presets, Secure Updates & Privacy Diagnostics**: Ships with multi-region carrier & device presets, full JSON export/import, in-app updates (**compact update prompt, concurrent multi-mirror selection & strict official signing certificate verification**), and zero-PII diagnostic snapshot / local log export.
- **Dual UI Engines, Dynamic HCT Color & Predictive Back**: Live switching between **Miuix** (with Liquid Glass and real-time Gaussian blur) and **Material 3 Expressive**, powered by Monet HCT palettes (Spec 2021 / Spec 2025), 10 palette styles, and customizable predictive back transitions.

---

## Open-Core Architecture

To balance community transparency in the UI/data layers with sustainable maintenance of low-level runtime compatibility, Opusetta adopts a layered **Source-Available Manager Shell + Proprietary Runtime Core** architecture:

- **Public Repository (`SCNC-1.0` / `LicenseRef-SCNC-1.0` with Appendix A)**: Full manager UI (dual Miuix / Material 3 Expressive engines), configuration schema & codec, local network & exit-IP audit, 4-source map picker, LSPosed service & scope management, and a standalone compilable `XposedModule` stub (`app/src/publicHook`).
- **Proprietary Runtime Core (`core-private`)**: In-process environment consistency hooks, signal isolation, and pre-launch network guard are maintained privately by ShintoKosei; official releases are built, hardened, and signed in a private pipeline, distributing **signed Release APKs only**.

---

## Quickstart

1. **Download**: Grab the official signed release APK (`Opusetta-v*-release.apk`) from [GitHub Releases](https://github.com/ShintoKosei/Opusetta/releases) or [LSPosed Module Repository](https://modules.lsposed.org/module/io.github.shintokosei.opusetta).
2. **Enable in Framework Manager**: Install the APK, open an **LSPosed or Vector** Manager supporting `libxposed` API 102, enable **Opusetta**, and select your target apps (e.g. `com.anthropic.claude`).
3. **Select Region & Audit**: Open Opusetta, run **Local IP & Environment Audit** on the Home tab, pick a spoof region matching your exit IP, configure Pre-Launch Guard or per-app overrides as needed, and restart the target app.

---

## Build from Source

### Clone Repository
```powershell
git clone https://github.com/ShintoKosei/Opusetta.git
```

### Prerequisites
- **JDK**: JDK 21 (Eclipse Temurin recommended)
- **Android SDK**: API 37.2 (`compileSdk = 37.2`, `minSdk = 27`, `targetSdk = 36`)

### Build & Test Public Shell (`io.github.shintokosei.opusetta`)
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain
```
> By default, the public repository builds with the `app/src/publicHook` stub so anyone can audit or contribute to the UI and data layers. When the private `core-private/` overlay is present locally, Gradle automatically compiles the full module.

---

## Privacy, Network Access & Disclaimer

- **Device-Side Isolation Boundary**: Opusetta only modifies device-side system signals locally inside the sandboxed processes of your selected target apps. It never proxies, intercepts, or relays target app business traffic or account credentials.
- **Transparent Network Access**:
  - **User-Initiated Features**: Network requests are made when you manually trigger Exit IP / Local IP & Environment Audit checks, browse online map tiles or search POIs on the Location tab, or manually check for and download updates. All multilingual UI strings are statically bundled into the APK at build time, so switching languages works completely offline (tapping "Contribute Translations" simply opens Weblate in your external browser).
  - **Automatic Update Checks**: The manager checks for release updates on launch or when returning to the foreground, with automatic multi-mirror failover (standard update prompts can be adjusted under **Settings → Auto-check updates**).
  - **Usage & Diagnostics**: In official signed releases, while **Settings → Usage & Diagnostics** is enabled (on by default and toggleable anytime in Settings), anonymized, de-identified environment and compatibility statistics (such as Android SDK, ROM family, UI engine type, and a daily de-identified hash) are sent to help improve compatibility; personal accounts, precise coordinates, contacts, and clipboard data are not included. Shell builds compiled from this public repository (`publicHook`) do not include this reporting logic.
- **Configuration & Release Integrity**: Config import/export and diagnostic log export run strictly locally via Android's Storage Access Framework (SAF). Official releases are signed in a private build pipeline with `SHA256SUMS.txt` checksums, and the in-app updater strictly verifies official signing certificate consistency before launching the installer.
- **Disclaimer**: This project is provided strictly for Android system research, privacy testing, and educational use. Do not use it in violation of applicable laws, regulations, or third-party rights. Modifying device environment signals may violate the terms of service of target applications; you assume full responsibility for any risk flags, service restrictions, account suspensions, or other direct or indirect consequences arising from using this software.

---

## Contributing Translations

Opusetta's UI strings are managed as standard Android XML resources on our self-hosted Weblate instance. Contributions to additional languages are welcome:

[![Translation progress](https://l10n.8526.nl/widget/opusetta/multi-auto.svg)](https://l10n.8526.nl/engage/opusetta/)

- Join collaborative translation on [Weblate (l10n.8526.nl)](https://l10n.8526.nl/engage/opusetta/).

---

## License & Acknowledgments (SCNC-1.0)

> Summary: This project is licensed under the **Strong Copyleft + No Claude License v1.0 (`SCNC-1.0` / `LicenseRef-SCNC-1.0`, with Appendix A Open-Core & Trademark Reservations)**; canonical specification at [ShintoKosei/scnc](https://github.com/ShintoKosei/scnc):
>
> - **Strong Copyleft**: Any permitted derivative distributed to third parties must remain free and disclose its complete Corresponding Source under `SCNC-1.0`.
> - **Complete Exclusion of Anthropic & Prohibition of Claude Processing (Sections 2.1–2.6)**: Zero rights are granted to Anthropic, PBC or any Claude model/agent/tool, with no personal-tool/IDE carve-out and no verbal or prompt-based author waiver; Section 2.6 provides only a narrow safe harbor for undisclosed third-party auto-routing halted immediately upon notice, while knowing or post-notice continuation triggers immediate permanent termination.
> - **Appendix A Reservations**: Reserves a personal Open-Core linking/combination exception exclusively for original Licensor `ShintoKosei (NL8526)` (`core-private` / `libopst_rt.so`) as well as official project names, package namespaces, and signing identities.

See [LICENSE](LICENSE) and [ShintoKosei/scnc](https://github.com/ShintoKosei/scnc) for the full terms, and please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

### Independent Font Assets & Third-Party Libraries

- **Independent Font Asset Notice**: The bundled emoji flag font (`twemoji_flags.ttf` / `TwemojiMozilla.ttf` derived from [mozilla/twemoji-colr](https://github.com/mozilla/twemoji-colr)) is retained as an independent asset under its original **CC-BY 4.0 / Apache-2.0** licenses and is **NOT relicensed under SCNC-1.0**.
- [libxposed/api](https://github.com/libxposed/api) — Modern Xposed API 102 & Service (Apache-2.0)
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) — Miuix KMP UI / Blur / Glass / Nav library (Apache-2.0)
- [AndroidX Jetpack Compose & Material 3](https://developer.android.com/jetpack/compose) — Declarative Android UI toolkit (Apache-2.0)
- [jordond/MaterialKolor](https://github.com/jordond/MaterialKolor) — HCT dynamic palette engine (MIT)

---

## Trademark Disclaimer / 商标声明

> **Notice / 重要提示**
>
> **English**: Opusetta is an independent source-available (Open-Core) software project and is not affiliated with, endorsed by, sponsored by, or connected to Anthropic, Google, Xiaomi, or any third-party application vendor. All third-party trademarks, product names, and package identifiers referenced herein (such as *Claude*, `com.anthropic.claude`, *Android*, *Google*) remain the property of their respective owners and are used solely for compatibility identification.
>
> **中文**：本项目为独立开发的强著佐权源码可用（Open-Core）软件项目，与 Anthropic、Google、Xiaomi 或任何第三方应用开发商均无任何隶属、合作、授权或背书关系。文中及代码中可能提及的第三方品牌、产品名称、软件包名或商标（例如 *Claude*、`com.anthropic.claude`、*Android*、*Google* 等）仅用于兼容性说明与目标识别用途，其所有权均归各自商标持有人所有。
