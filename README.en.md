# Opusetta

<img src="assets/icon/opusetta-icon.svg" align="right" width="96" height="96" alt="Opusetta Logo" />

**LSPosed (API 102) Device Region & Environment Guard Module for Android**

[简体中文](README.md) · **English**

A modern Android device-environment spoofing and guard module built on `libxposed` API 102. Designed for region-sensitive Android applications such as Claude, it provides fine-grained overrides for Telephony/SIM, Locale & TimeZone, GPS/Fused Location (with micro-drift), Device Model (`Build.*`), deterministic `ANDROID_ID`, Wi-Fi sanitization & synthetic nearby APs, and unmetered/VPN masking — paired with a fail-closed Pre-Launch Guard, local IP & anti-ban audit, and a dual Miuix / Material 3 Expressive UI.

> Blending *Opus* (Latin for a musical work) with the Italian diminutive suffix *-etta* (as in *operetta*, echoing small-form pieces like a *sonatina*), **Opusetta** means *"a little opus"*—reflected in its two-tone `Opus` + `etta` wordmark and nimble, ~3 MB footprint.

![Android](https://img.shields.io/badge/Android-io.github.shintokosei.opusetta-DB7656?logo=android&logoColor=white)
![LSPosed](https://img.shields.io/badge/libxposed-API%20102-3482FF)
[![Translation status](https://l10n.8526.nl/widget/opusetta/svg-badge.svg)](https://l10n.8526.nl/engage/opusetta/)
![License](https://img.shields.io/badge/License-GPL--3.0-blue)

<br clear="right" />

---

## Screenshots

<p align="center">
  <img src="assets/screenshots/preview.jpg" alt="Opusetta Preview" width="100%" />
</p>

---

## Core Features

- **7 Fine-Grained Device Hook Groups (with Per-App Overrides)**: Overrides Telephony/SIM (ISO, MCC/MNC, carrier, cell info), Locale & TimeZone (`Locale`, `LocaleList`, `TimeZone`, `ZoneId`), GPS & GMS Fused Location (with periodic random micro-drift and `isMock` hiding), Device Model (`Build.*`), deterministic `ANDROID_ID`, Wi-Fi sanitization with city-matched synthetic nearby APs, and unmetered network / TUN-VPN masking.
- **Fail-Closed Pre-Launch Guard**: Evaluates raw system baseline signals, blocked-country rules, and proxy state before target app startup and Activity presentation, blocking risky launches before real environment metadata can leak.
- **Live Hot Reload & Scope Management**: Leverages `libxposed` API 102 services to push configuration updates into running target processes without restarting (restart is only required after changing `Build.*` model fields), with built-in app scanning and one-click scope requests for recommended target apps.
- **Local IP & Anti-Ban Audit + 4-Source Map Picker**: Runs parallel checks against target service edges, IPv4/IPv6 dual-stack, IPPure/IPInfo risk databases, and system DNS with optional exit-IP auto-region matching; includes a zero-API-key AMap / Baidu / Google / OpenStreetMap tile picker with automatic WGS-84 / GCJ-02 / BD-09 coordinate conversion.
- **Rich Presets & JSON Config Backup**: Ships with multi-region carrier presets, pinning, custom region/device editors, full JSON export/import, and optional diagnostic log export.
- **Dual UI Engines, Dynamic HCT Color & Predictive Back**: Live switching between **Miuix** (with Liquid Glass and real-time Gaussian blur) and **Material 3 Expressive**, powered by Monet HCT palettes (Spec 2021 / Spec 2025), 10 palette styles, and customizable predictive back transitions.

---

## Open-Core Architecture

To preserve long-term effectiveness against rapid client-side detection changes, this project separates the open-source shell from the private adversarial core:

- **Public Repository (GNU GPL-3.0 + Section 7 Exception)**: Full open-source manager UI (dual Miuix / Material 3 Expressive engines), config schema & codec, local IP/anti-ban audit, 4-source map picker, LSPosed service & scope monitor, and a compilable `XposedModule` stub (`app/src/publicHook`).
- **Private Core (`core-private`)**: Runtime adversarial hooks, network gating, and fail-closed launch guard are maintained privately by ShintoKosei; official releases are compiled, obfuscated/hardened, and signed in a private pipeline, distributing **signed Release APKs only**.

---

## Quickstart

1. **Download**: Grab the signed, hardened release APK (`Opusetta-v*-release.apk`) from [Releases](../../releases) or the official broadcast channel.
2. **Enable in LSPosed**: Install the APK, open an LSPosed Manager supporting `libxposed` API 102, enable **Opusetta**, and select your target apps (e.g. `com.anthropic.claude`).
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

### Build & Test Open-Source Shell (`io.github.shintokosei.opusetta`)
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain
```
> By default, the public repository builds with the open-source `app/src/publicHook` stub so anyone can audit or contribute to the UI and data layers. When the private `core-private/` overlay is present locally, Gradle automatically compiles the full module.

---

## Privacy, Security & Disclaimer

- **Local-Only Device-Side Scope**: Opusetta only modifies device-side APIs inside your selected hooked target processes. It operates with no proprietary backend servers and collects zero telemetry.
- **Explicit Network Requests Only**: The manager UI only performs read-only network requests when you explicitly trigger Exit IP / Local IP Audit checks, check for updates, or browse map tiles on the Location tab. All UI translations are statically bundled into the APK at build time—language switching is 100% offline and never fetches strings over the network (Weblate is only opened in your external browser if you manually tap "Help Translate"). Service availability still depends on your exit IP reputation.
- **Configuration & Supply-Chain Integrity**: Config import/export uses Android's local Storage Access Framework (SAF). Official release APKs are signed in a private build pipeline via encrypted secrets and published with `SHA256SUMS.txt` checksums.
- **Disclaimer**: This project is provided strictly for Android system research, privacy testing, and educational use. Do not use it in violation of applicable laws, regulations, or third-party rights. Modifying device environment signals may violate the terms of service of target applications; you assume full responsibility for any risk flags, service restrictions, account suspensions, or other direct or indirect consequences arising from using this software.

---

## Contribute Translation

Opusetta manages its UI copy via standard Android XML string resources hosted on Weblate. Contributions in any language are welcome:

[![Translation status](https://l10n.8526.nl/widget/opusetta/multi-auto.svg)](https://l10n.8526.nl/engage/opusetta/)

- Help translate Opusetta on [Weblate (l10n.8526.nl)](https://l10n.8526.nl/engage/opusetta/).

---

## License & Acknowledgments (GNU GPLv3 + Section 7)

> Summary: The public shell is licensed under **GNU GPL-3.0**, with a targeted **Section 7 additional permission** solely for linking/combining with the proprietary `core-private` core module maintained by **ShintoKosei**. Any third-party derivative distribution remains bound by GNU GPL-3.0 copyleft requirements.

```text
This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

Additional permission under GNU GPL version 3 section 7:
If you modify this Program, or any covered work, by linking or combining it
with the proprietary `core-private` module (and its native libraries) maintained
by ShintoKosei, containing parts covered by separate terms, the licensors of
this Program grant you additional permission to convey the resulting work.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program. If not, see <https://www.gnu.org/licenses/>.
```

See [LICENSE](LICENSE) for the full GPL-3.0 text, and please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

### Independent Font Assets & Third-Party Libraries

- **Independent Font Asset Notice**: The bundled emoji flag font (`twemoji_flags.ttf` / `TwemojiMozilla.ttf` derived from [mozilla/twemoji-colr](https://github.com/mozilla/twemoji-colr)) is retained as an independent asset under its original **CC-BY 4.0 / Apache-2.0** licenses and is **NOT relicensed under GPLv3**.
- [libxposed/api](https://github.com/libxposed/api) — Modern Xposed API 102 & Service (Apache-2.0)
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) — Miuix KMP UI / Blur / Glass / Nav library (Apache-2.0)
- [AndroidX Jetpack Compose & Material 3](https://developer.android.com/jetpack/compose) — Declarative Android UI toolkit (Apache-2.0)
- [jordond/MaterialKolor](https://github.com/jordond/MaterialKolor) — HCT dynamic palette engine (MIT)

---

## Trademark Disclaimer / 商标声明

> **Notice / 重要提示**
>
> **English**: Opusetta is an independent open-source project and is not affiliated with, endorsed by, sponsored by, or connected to Anthropic, Google, Xiaomi, or any third-party application vendor. All third-party trademarks, product names, and package identifiers referenced herein (such as *Claude*, `com.anthropic.claude`, *Android*, *Google*) remain the property of their respective owners and are used solely for compatibility identification.
>
> **中文**：本项目为独立开发的开源软件项目，与 Anthropic、Google、Xiaomi 或任何第三方应用开发商均无任何隶属、合作、授权或背书关系。文中及代码中可能提及的第三方品牌、产品名称、软件包名或商标（例如 *Claude*、`com.anthropic.claude`、*Android*、*Google* 等）仅用于兼容性说明与目标识别用途，其所有权均归各自商标持有人所有。
