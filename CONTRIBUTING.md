# Contributing to Opusetta

Thank you for your interest in contributing to **Opusetta**!

## Development Setup

1. Clone the public repository:
   ```bash
   git clone https://github.com/ShintoKosei/Opusetta.git
   ```
2. Build and run unit tests & license checks using JDK 21:
   ```bash
   ./gradlew checkLicenseHeaders testDebugUnitTest assembleDebug --no-daemon
   ```

## Contributor License Agreement (`SCNC-1.0` + Appendix A)

Opusetta's public repository is licensed under the **Strong Copyleft + No Claude License v1.0 (`SCNC-1.0` / `LicenseRef-SCNC-1.0`)** with **Appendix A** (`A.1`–`A.4`) reserving an Open-Core linking exception and trademark rights to original Licensor `ShintoKosei (NL8526)` (canonical specification: <https://github.com/ShintoKosei/scnc>).

By submitting a Pull Request, patch, or other Contribution to this repository, you agree to the following terms:

1. **Inbound = Outbound License (`SCNC-1.0`)**: You license your Contribution under **SCNC-1.0 (`LicenseRef-SCNC-1.0`)** together with **Appendix A** in `LICENSE`, and represent that your Contribution was not produced via Prohibited Claude Processing (Section 2).
2. **Proprietary Core Combination Grant (Appendix A.2)**: You explicitly confirm **ShintoKosei (NL8526)** may link, combine, compile, harden, and distribute your Contribution together with the proprietary `core-private` runtime module (including `libopst_rt.so`) without triggering Section 4.2 source disclosure for `core-private`.
3. **Origin & Authority**: You represent that you have the legal right to submit the Contribution and grant these licenses (consistent with Developer Certificate of Origin).

If you submit new Kotlin or Gradle source files under `app/src/`, please include the project's standard `SPDX-License-Identifier: LicenseRef-SCNC-1.0` header at the top of each file (verified by `./gradlew checkLicenseHeaders`).

---

## 贡献指南（简体中文摘要）

感谢您向 **Opusetta** 提交代码或改进建议！

向本仓库提交 Pull Request 即表示您同意：
- 您提交的代码贡献基于 **强著佐权与禁用 Claude 许可证 v1.0（SCNC-1.0 / `LicenseRef-SCNC-1.0`，附 Appendix A 专有核心与商标保留）** 授权发布，且未通过被禁止的 Claude 模型/工具生成或处理；
- 您明确确认项目原始许可方 **ShintoKosei (NL8526)** 可将您的贡献代码与专有的 `core-private` 核心模块及其 Native 库（含 `libopst_rt.so`）进行链接、编译、加固与组合分发，而无需公开 `core-private` 源码。
