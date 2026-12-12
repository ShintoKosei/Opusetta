# Contributing to Opusetta

Thank you for your interest in contributing to **Opusetta**!

## Development Setup

1. Clone the public repository:
   ```bash
   git clone https://github.com/ShintoKosei/Opusetta.git
   ```
2. Build and run open-source unit tests using JDK 21:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug --no-daemon
   ```

## Contributor License Agreement (GPL-3.0 + Section 7 Grant)

Opusetta's public repository is licensed under the **GNU General Public License v3.0 (GPL-3.0)** with an **Additional Permission under Section 7** allowing the maintainer (`ShintoKosei`) to combine this public program with the proprietary `core-private` module.

By submitting a Pull Request, patch, or other Contribution to this repository, you agree to the following terms:

1. **Inbound = Outbound License**: You license your Contribution under the **GNU General Public License, version 3 or (at your option) any later version**, together with the **Section 7 Additional Permission** included in this project's source headers and `README.md`.
2. **Proprietary Core Combination Grant**: You explicitly grant **ShintoKosei** permission to link, combine, compile, obfuscate, and distribute your Contribution together with the proprietary `core-private` module (and its native libraries) without requiring `core-private` to be released under GPL-3.0.
3. **Origin & Authority**: You represent that you have the legal right to submit the Contribution and grant these licenses (consistent with Developer Certificate of Origin).

If you submit new Kotlin source files under `app/src/`, please include the project's standard GPL-3.0 + Section 7 file header at the top of each new file.

---

## 贡献指南（简体中文摘要）

感谢您向 **Opusetta** 提交代码或改进建议！

向本仓库提交 Pull Request 即表示您同意：
- 您提交的代码贡献默认基于 **GNU GPL v3.0（含第 7 条附加许可）** 授权发布；
- 您明确授权项目维护者 **ShintoKosei** 将您的贡献代码与闭源专有的 `core-private` 核心模块及其 Native 库进行链接、编译、混淆加固与组合分发，而无需将 `core-private` 开源。
