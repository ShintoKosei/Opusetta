/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Additional permission under GNU GPL version 3 section 7:
 * If you modify this Program, or any covered work, by linking or combining it
 * with the proprietary \core-private\ module (and its native libraries) maintained
 * by ShintoKosei, containing parts covered by separate terms, the licensors of
 * this Program grant you additional permission to convey the resulting work.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.shintokosei.opusetta.ui

import io.github.shintokosei.opusetta.model.UiLanguage

class Strings(val isEn: Boolean) {
    fun t(zh: String, en: String): String = if (isEn) en else zh

    val appName = "Opusetta"
    val appSubtitle get() = t("设备环境伪装 · API 102", "Device Region Guard · API 102")

    // Tabs
    val tabOverview get() = t("主页", "Home")
    val tabLocation get() = t("定位", "Location")
    val tabTargets get() = t("作用域", "Scope")
    val tabSettings get() = t("设置", "Settings")

    // Status
    val statusRunning get() = t("运行中", "Active")
    val statusInactive get() = t("未激活", "Inactive")
    val statusPaused get() = t("已暂停", "Paused")
    val statusModuleActive get() = t("模块已激活", "Module Active")
    val statusModuleInactive get() = t("模块未激活", "Module Inactive")
    val statusHintEnable get() = t("请在 LSPosed 中启用本模块并勾选目标应用后重启目标应用", "Enable this module in LSPosed, select target apps, then restart them")
    fun lspApiLine(api: Int): String = "LSP API ${if (api > 0) api else 102}"
    fun lspScopedLine(names: List<String>, total: Int): String = when {
        total == 0 -> t("尚未勾选目标应用", "No target apps scoped")
        names.isEmpty() -> t("已勾选 $total 个应用", "Scoped: $total app(s)")
        total <= names.size -> t("已勾选 ${names.joinToString("、")}", "Scoped: ${names.joinToString(", ")}")
        else -> t("已勾选 ${names.joinToString("、")} 等 $total 个应用", "Scoped: ${names.joinToString(", ")} +${total - names.size}")
    }
    val statusScopeCount: (Int, Int) -> String = { scoped, running ->
        if (isEn) "$scoped scoped · $running active process(es)" else "已勾选 $scoped 个应用 · $running 个运行中"
    }
    val statScopedTitle get() = t("作用域", "Scoped")
    val statFeaturesTitle get() = t("伪装信息", "Spoofed")
    fun lspScopedCountLine(total: Int): String = t("已勾选 $total 个应用", "Scoped: $total")
    val disableMasterTitle get() = t("关闭全局伪装总开关？", "Disable Master Spoofing?")
    val disableMasterMessage get() = t(
        "关闭后，所有默认继承全局配置的应用将立即透传真实系统 API（SIM、地区、时区、定位与设备标识）。若未开启启动前熔断守卫，将直接暴露本机真实环境！",
        "All inheriting apps will immediately pass through real device, SIM, locale, and location APIs. Only Pre-Launch Guard can block restricted leaks when enabled.",
    )
    val disableMasterConfirm get() = t("确认关闭", "Disable")
    val liveMonitoringBadge get() = t("实时监测", "Live")
    val hotReloadAction get() = t("热重载", "Hot Reload")
    val hotReloadAllAction get() = t("全部热重载", "Hot Reload All")
    val hotReloadingBadge get() = t("重载中…", "Reloading…")
    val staleBadge get() = t("待热重载", "Stale")
    val launchAppAction get() = t("打开", "Launch")
    val hotReloadSuccessMsg get() = t("热重载成功，无需重启目标应用", "Hot reload succeeded (no app restart needed)")
    fun hotReloadSummaryMsg(ok: Int, fail: Int): String = if (isEn) {
        if (fail == 0) "Hot reloaded $ok process(es)" else "Hot reload: $ok ok, $fail failed"
    } else {
        if (fail == 0) "已热重载 $ok 个进程" else "热重载完成：成功 $ok，失败 $fail"
    }
    fun hotReloadFailMsg(detail: String?): String = if (isEn) {
        "Hot reload failed${detail?.let { ": $it" } ?: ""}"
    } else {
        "热重载失败${detail?.let { "：$it" } ?: ""}"
    }
    val launchAppFailedMsg get() = t("无法启动该应用", "Unable to launch app")

    // IP Geo
    val exitIp get() = t("出口 IP", "Exit IP")
    val exitIpMaskToggleDesc get() = t("切换隐藏/显示完整 IP", "Toggle masked IP visibility")
    val checking get() = t("检测中…", "Checking…")
    val checkFailedRetry get() = t("检测失败 · 点击重试", "Check failed · Tap to retry")
    val tapToCheck get() = t("点击检测", "Tap to check")
    val refresh get() = t("刷新", "Refresh")
    val applyMatchedRegion get() = t("同步地区", "Sync")
    val ipAuditAction get() = t("本机IP体检", "Local IP Check")
    fun ipRiskScoreLabel(score: Int): String = t("风险评分 $score", "Risk $score")
    val ipAuditTitle get() = t("本机 IP 与防封体检", "Local IP & Anti-Ban Audit")
    val ipAuditRunning get() = t("正在并行检测目标服务出口、IPv4/IPv6 双栈、IPPure/IPInfo 多库与系统 DNS…", "Running parallel checks: target edges, IPv4/IPv6, IPPure/IPInfo & system DNS…")
    val ipAuditReRun get() = t("重新体检", "Re-run Audit")
    val ipAuditPassBanner get() = t("体检通过 · 出口与基础防封状态良好", "All Clear · Clean exit & guard configuration")
    val ipAuditWarnBanner get() = t("存在风控提醒 · 建议按下方详情优化", "Warnings Found · Review items below before heavy use")
    val ipAuditFailBanner get() = t("检测到高危泄露 · 请修复后再打开目标应用", "High-Risk Leak Detected · Fix issues before launching target apps")
    val ipAuditExternalSection get() = t("在线专业体检（跳转浏览器）", "External Online Checkers (Browser)")
    val ipAuditOpenBrowserFail get() = t("无法打开浏览器", "Unable to open browser")
    val ipDatacenterWarn get() = t(
        "当前为机房 / 数据中心 IP。服务端风控会单独识别机房段，设备伪装无法改变 IP 信誉，建议更换住宅出口。",
        "Datacenter / hosting IP detected. Server-side IP reputation is independent of device spoofing; consider a residential exit.",
    )
    val ipProxyWarn get() = t(
        "当前 IP 被标记为代理 / VPN 段，风控较为敏感，建议换用干净的住宅出口。",
        "Proxy / VPN IP range detected. Risk checks may flag known proxy ranges.",
    )
    fun ipMismatchWarn(ipCountry: String, spoofCountry: String): String = if (isEn) {
        "Exit IP is in $ipCountry, while device spoofing is set to $spoofCountry — mismatch may look anomalous."
    } else {
        "出口 IP 位于 $ipCountry，而当前设备伪装为 $spoofCountry，地区不一致可能触发风控异常。"
    }
    val disclaimer get() = t(
        "模块仅改写本机目标进程内的设备侧信号，是否可用仍取决于出口 IP 信誉。修改 Build 机型后需重启目标应用生效。",
        "This module only overrides device-side signals inside hooked app processes. Restart target apps after changing Build model.",
    )

    // Regions
    val sectionRegions get() = t("伪装地区", "Spoof Region")
    val addCustomRegion get() = t("自定义", "Custom")
    val browseAllRegions get() = t("浏览全部地区", "Browse all regions")
    val regionPickerTitle get() = t("选择伪装地区", "Choose Spoof Region")
    val regionSearchHint get() = t("搜索地区、国家码、城市或运营商", "Search region, ISO, city, or carrier")
    val regionPickerHint get() = t("点击切换 · 星标置顶收藏 · 长按查看并自定义/恢复预设", "Tap to select · Star to pin · Long-press to inspect, edit, or restore")
    val pinnedRegionsSection get() = t("已置顶收藏", "Pinned & Favorites")
    val pinnedHomeEmptyTitle get() = t("暂无收藏的预设地区", "No Pinned Regions Yet")
    val pinnedHomeEmptySummary get() = t("点击打开地区库，点亮星标即可把常用地区固定在主页", "Open the region library and star presets to pin them here")
    val allSafeRegionsSection get() = t("按国家分类", "By Country")
    val areaAll get() = t("全部", "All")
    val areaEurope get() = t("欧洲", "Europe")
    val areaAmericas get() = t("北美", "N. America")
    val areaApac get() = t("亚太", "Asia-Pac")
    val areaMeaLatam get() = t("拉美/中东", "LatAm/MEA")
    val areaGuarded get() = t("熔断地区", "Guarded")
    val claudeGuardedBadge get() = t("熔断保护区", "Blocked Region")
    val pinRegionAction get() = t("置顶收藏", "Pin")
    val unpinRegionAction get() = t("取消置顶", "Unpin")
    val modifiedTag get() = t("已修改", "Modified")
    val restorePresetDefault get() = t("恢复预设默认", "Restore Default")
    val restoredPresetMsg get() = t("已恢复该预设默认值", "Preset restored to built-in default")
    val builtInTag get() = t("内置", "Built-in")
    val customTag get() = t("自定义", "Custom")
    val sectionEnvPreview get() = t("目标应用将读到的环境", "Effective Environment Preview")
    val envCountryCarrier get() = t("国家 / 运营商", "Country / Carrier")
    val envMccMnc get() = t("MCC / MNC", "MCC / MNC")
    val envLocaleTz get() = t("语言 / 时区", "Locale / TimeZone")
    val envLocation get() = t("定位坐标", "Location")
    val envAndroidId get() = t("ANDROID_ID", "ANDROID_ID")
    val envDeviceModel get() = t("设备型号", "Device Model")
    val envSignals get() = t("信号状态", "Active Signals")
    val envGuard get() = t("启动前熔断守卫", "Pre-Launch Guard")
    val envNearbyWifi get() = t("附近 Wi-Fi 模拟", "Nearby Wi-Fi Spoof")
    val tapToRegenerate get() = t("点击换新", "Tap to roll")
    val tapToViewWifi get() = t("查看热点", "View APs")
    val tapToPickLocation get() = t("地图选点", "Pick on map")
    val wifiPreviewTitle get() = t("已生成的附近 Wi-Fi 列表", "Generated Nearby Wi-Fi APs")
    val wifiPreviewSummary get() = t("以下为目标应用读取 WifiManager.getScanResults() 时将看到的合成热点", "Synthetic access points returned to hooked apps via WifiManager.getScanResults()")
    val wifiViewRowTitle get() = t("查看随机附近 Wi-Fi 内容", "Inspect Generated Wi-Fi APs")
    val wifiRegenerateBatch get() = t("换一批", "Regenerate")
    val close get() = t("关闭", "Close")
    fun wifiRegeneratedMsg(ssid: String): String = t("已随机生成附近 Wi-Fi（主热点：$ssid）", "Generated nearby Wi-Fi (primary: $ssid)")
    val disabledLabel get() = t("已关闭", "Disabled")
    val enabledLabel get() = t("已开启", "Enabled")
    fun driftOnFormat(seconds: Int, meters: Int): String =
        t(" (±${meters}m / ${seconds}s 漂移)", " (±${meters}m / ${seconds}s drift)")

    // Targets tab
    val searchAppsHint get() = t("搜索应用…", "Search apps…")
    val showSystemApps get() = t("显示系统应用", "Show system apps")
    val sectionScopedApps get() = t("LSPosed 作用域与独立规则", "Scoped Apps & Overrides")
    val sectionInstalledApps get() = t("全部已安装应用", "Installed Applications")
    val scopedBadge get() = t("已启用", "Scoped")
    val runningBadge get() = t("运行中", "Running")
    val overrideBadge get() = t("独立规则", "Custom")
    val pausedBadge get() = t("已暂停", "Paused")
    val inheritGlobalSummary get() = t("继承全局配置", "Inherits global config")
    val addToScope get() = t("加入", "Scope")
    val removeFromScope get() = t("移出", "Remove")
    val configureRule get() = t("规则", "Rule")
    val appConfigScopeTitle get() = t("加入 LSPosed 作用域", "Include in LSPosed Scope")
    val appConfigScopeSummary get() = t("开启后模块将对此应用生效（需 LSPosed 授权）", "Apply module hooks to this app (requires LSPosed approval)")
    val appConfigNotRunningHint get() = t("应用未在运行", "App not running")
    val appConfigResetOverride get() = t("恢复继承全局配置", "Reset to Global Profile")
    val appConfigApplyCountries get() = t("应用国家码", "Apply Countries")
    val scopeRequiresLsp get() = t("未连接到 LSPosed 服务，无法自动修改作用域", "Not bound to LSPosed service")

    // Settings tab
    val sectionMaster get() = t("核心开关", "Core Controls")
    val masterSwitchTitle get() = t("全局伪装总开关", "Master Spoofing Switch")
    val masterSwitchSummary get() = t("关闭后所有默认继承的应用将透传真实系统 API", "When off, all inheriting apps pass through original system APIs")
    val ipLinkTitle get() = t("IP 国家自动联动", "Auto-Link Region to Exit IP")
    val ipLinkSummary get() = t("刷新出口 IP 后自动切换为对应国家预设并同步", "Automatically switch preset to match detected exit IP country")

    // Pre-Launch Guard
    val sectionPreLaunchGuard get() = t("启动前防泄漏熔断", "Pre-Launch Leak Guard")
    val guardEnabledTitle get() = t("启动前防泄漏守卫", "Pre-Launch Fail-Closed Guard")
    val guardEnabledSummary get() = t("检测到受限地区系统信息或出口 IP 时阻止打开、断网并弹出仅含退出的警报", "Block launch & network with an exit-only alert on restricted system signals or IP")
    val guardSystemTitle get() = t("拦截中国/受限系统信息泄漏", "Block Restricted System Signal Leaks")
    val guardSystemSummary get() = t("当伪装关闭或部分信号未覆盖时，检测到 CN/HK/MO SIM、MCC 460、时区或语言立即熔断", "Block if unmasked SIM ISO, MCC 460/454/455, timezone, locale, or ROM region leaks")
    val guardStrictRawTitle get() = t("严格检测底层真实系统信息", "Strict Raw Device Check")
    val guardStrictRawSummary get() = t("即使已开启伪装，只要本机真实 SIM/时区/语言/ROM 区域命中拦截列表也直接阻止启动", "Block whenever underlying real hardware/OS signals match restricted countries even if spoofed")
    val guardExitIpTitle get() = t("启动前强制校验出口 IP", "Verify Exit IP Before Launch")
    val guardExitIpSummary get() = t("校验完成前暂停目标应用联网；命中拦截地区或无法验证出口 IP 时自动断网熔断", "Pause app network until verified; fail-closed if exit IP is restricted or unreachable")
    val guardRiskyIpTitle get() = t("同时拦截高风险 IP", "Also Block Risky IPs")
    val guardRiskyIpSummary get() = t("出口 IP 被识别为机房 / 数据中心或代理 / VPN 时阻止启动", "Block startup if exit IP is flagged as datacenter/hosting or proxy/VPN")
    val guardMismatchIpTitle get() = t("拦截出口 IP 与伪装地区不一致", "Block IP / Region Mismatch")
    val guardMismatchIpSummary get() = t("出口 IP 所在国家与当前伪装国家码不一致时阻止启动", "Block startup when exit IP country differs from spoofed region ISO")
    val guardNonTunProxyTitle get() = t("拦截未开 TUN 的系统 HTTP 代理", "Block Non-TUN System HTTP Proxy")
    val guardNonTunProxySummary get() = t("仅配系统 HTTP 代理而未开 TUN 时阻止启动；已开 TUN 时会自动隐藏代理与虚拟网卡痕迹", "Block launch if HTTP proxy is set without TUN; when TUN is active, proxy & tun0 traces are masked")
    val guardCountriesTitle get() = t("受限拦截国家码", "Blocked Countries")
    val guardCountriesHint get() = t("输入 2 位 ISO 国家码（逗号分隔），系统自动匹配国家名称并显示", "Enter comma-separated 2-letter ISO codes; localized country names are shown automatically")
    val guardPresetCn3 get() = t("中国三地", "CN / HK / MO")
    val guardPresetStrict get() = t("高风险全集", "Full Restricted")
    val guardPresetUsJp get() = t("美/日/英", "US / JP / GB")
    val guardPresetClear get() = t("清空", "Clear")
    val claudeGuardFixedNote get() = t(
        "提示：预设重点目标应用启用熔断守卫时，始终强制包含中国大陆 (CN)、中国香港 (HK)、中国澳门 (MO)。",
        "Note: Default protected target apps always enforce China (CN), Hong Kong (HK), and Macau (MO) when guard is enabled.",
    )

    val sectionHookGroups get() = t("Hook 信号分组", "Hook Signal Groups")
    val hookTelephonyTitle get() = t("电信 / SIM / 基站", "Telephony, SIM & Cell")
    val hookTelephonySummary get() = t("TelephonyManager(含多卡重载)、SystemProperties gsm.*、SubscriptionInfo、置空基站信息", "TelephonyManager (incl. slotIndex), gsm.*, SubscriptionInfo, empty cell info")
    val hookLocaleTitle get() = t("语言 / 时区 / Configuration", "Locale, TimeZone & Configuration")
    val hookLocaleSummary get() = t("Locale、LocaleList、TimeZone、ZoneId.systemDefault 及 Configuration.locale", "Locale, LocaleList, TimeZone, ZoneId.systemDefault, Configuration.locale")
    val hookLocationTitle get() = t("GPS 与融合定位", "GPS & Fused Location")
    val hookLocationSummary get() = t("LocationManager、GMS FusedLocation、LocationResult 及隐藏 isMock/mock_location", "LocationManager, GMS FusedLocation, LocationResult, hide isMock/mock_location")
    val hookDriftTitle get() = t("GPS 微小随机漂移", "GPS Micro-Drift")
    val hookDriftSummary get() = t("定时在选定坐标周围随机微调偏移，避免完全静止的假坐标", "Periodically wander around target coordinates to avoid static GPS")
    val hookDriftIntervalTitle get() = t("漂移周期（秒）", "Drift Interval (sec)")
    val hookDriftRadiusTitle get() = t("最大随机半径（米）", "Max Drift Radius (m)")
    val hookBuildTitle get() = t("设备型号 (Build.*)", "Device Model (Build.*)")
    val hookBuildSummary get() = t("进程启动时覆写 BRAND / MANUFACTURER / MODEL / DEVICE / PRODUCT", "Patch BRAND, MANUFACTURER, MODEL, DEVICE, PRODUCT on app startup")
    val hookAndroidIdTitle get() = t("伪装 ANDROID_ID", "Spoof ANDROID_ID")
    val hookAndroidIdSummary get() = t("拦截 Settings.Secure.android_id 并返回确定性 16 位十六进制 ID", "Intercept Settings.Secure.android_id with deterministic 16-hex ID")
    val hookWifiTitle get() = t("Wi-Fi 信息净化", "Wi-Fi Sanitization")
    val hookWifiSummary get() = t("隐藏真实 SSID/BSSID/MAC 与真实扫描结果；关闭后随机生成附近 Wi-Fi 也会停用", "Mask real SSID/BSSID/MAC and scans; required before synthetic nearby Wi-Fi")
    val hookFakeWifiTitle get() = t("随机生成附近 Wi-Fi 信息", "Synthetic Nearby Wi-Fi Scan")
    val hookFakeWifiSummary get() = t("在开启 Wi-Fi 信息净化的前提下，按伪装城市合成逼真的附近热点列表替代空列表", "When Wi-Fi sanitization is on, generate region-matched nearby APs instead of empty scans")
    val nearbyWifiCountTitle get() = t("附近 Wi-Fi 生成数量", "Nearby Wi-Fi AP Count")
    val hookUnmeteredTitle get() = t("非计费网络与代理/VPN 隐身", "Unmetered & Proxy/VPN Masking")
    val hookUnmeteredSummary get() = t("伪装非计费连接，并在 TUN/无代理模式下隐藏 VPN 传输标记、tun0 网卡与 getDefaultProxy 代理痕迹", "Mask metered/VPN flags, tun0 interfaces, and getDefaultProxy in TUN mode")

    val sectionIdentity get() = t("设备指纹与标识", "Device Identity")
    val deviceModelTitle get() = t("全局目标机型", "Global Device Model")
    val deviceAutoMatch get() = t("随地区自动匹配", "Auto-match by region")
    val devicePreviewTitle get() = t("当前机型参数实时预览", "Live Device Parameters")
    val customDeviceAdd get() = t("新增自定义机型", "Add Custom Device")
    val androidIdSeedTitle get() = t("自定义 ANDROID_ID 种子", "Custom ANDROID_ID Seed")
    val androidIdSeedAuto get() = t("默认按 国家_语言 自动派生", "Default: derived from iso_locale")

    val sectionAppearance get() = t("外观与界面", "Appearance")
    val uiEngineTitle get() = t("UI 引擎", "UI Engine")
    val uiEngineMiuix get() = "Miuix"
    val uiEngineM3e get() = "Material 3 Expressive"
    val liquidGlassTitle get() = t("液态玻璃", "Liquid Glass")
    val liquidGlassSummary get() = t("为悬浮底栏、顶栏控件与弹出菜单启用液态边缘折射与高光", "Enable edge refraction & specular liquid glass on floating bars & popups")
    val glassBlurTitle get() = t("高斯模糊", "Gaussian Blur")
    val glassBlurSummary get() = t("为顶栏渐进遮罩、悬浮栏与弹窗启用实时背景高斯模糊", "Enable live background Gaussian blur on bars, sheets & menus")
    val themeModeTitle get() = t("主题模式", "Theme Mode")
    val themeSettingsTitle get() = t("主题设置", "Theme Settings")
    val themeSettingsSummary get() = t("界面语言、UI 引擎、液态玻璃、调色板与返回动效", "Language, UI engine, liquid glass, palette & predictive back")
    val showNavBadgeTitle get() = t("显示导航栏角标", "Show Navigation Badge")
    val showNavBadgeSummary get() = t("在底部「作用域」图标右上角显示已勾选应用数量", "Show scoped app count badge on Scope tab icon")
    val paletteStyleTitle get() = t("调色板样式", "Palette Style")
    val colorSpecTitle get() = t("颜色规格", "Color Spec")
    val colorSpecSummary get() = t("Spec 2025 拥有更柔和丰富的现代化层级色彩", "Spec 2025 uses richer modern tonal contrast")
    val predictiveBackTitle get() = t("预测性返回动画", "Predictive Back Animation")
    val predictiveBackSummary get() = t("自定义二级界面侧滑返回的过渡动画风格", "Transition style when swiping back from subpages")
    val pbNames get() = if (isEn) {
        listOf("None", "AOSP", "Miuix", "Scale", "Classic")
    } else {
        listOf("关闭实时缩放", "AOSP 原生", "Miuix 默认", "缩放 (Scale)", "经典 (Classic)")
    }
    val paletteStyleNames get() = listOf(
        "TonalSpot", "Neutral", "Vibrant", "Expressive", "Rainbow",
        "FruitSalad", "Monochrome", "Fidelity", "Content", "Cmf",
    )
    val settingsRulesSummary get() = t("启动前断网熔断、中国三地/受限国家列表与代理守卫", "Fail-closed pre-launch guard, blocked countries & proxy guard")
    val settingsHooksSummary get() = t("电信、语言时区、GPS 漂移、Wi-Fi 净化与非计费伪装", "Telephony, locale, GPS drift, Wi-Fi & VPN masking")
    val settingsIdentitySummary get() = t("设备型号 (Build.*)、全局机型与 ANDROID_ID 种子", "Device Build.* model spoofing & ANDROID_ID seed")
    val sectionOther get() = t("其他", "Other")
    val aboutShortTitle get() = t("关于", "About")
    val aboutTitle get() = t("关于 Opusetta", "About Opusetta")
    val aboutHeaderSection get() = t("关于", "About")
    val aboutSourceTitle get() = t("查看源代码", "View Source Code")
    val aboutSourceSummary get() = t("在 GitHub 上查看源代码", "View source on GitHub")
    val aboutLicensesTitle get() = t("开放源代码许可", "Open Source Licenses")
    val aboutLicensesSummary get() = t("查看本应用所使用的第三方开源库及其许可证信息", "View third-party libraries and license notices")
    val aboutReleasesTitle get() = t("检测与获取更新", "Check & Get Updates")
    val aboutReleasesSummary get() = t("检查 GitHub 最新版本并查看发布渠道", "Check latest GitHub release and download channels")
    val autoCheckUpdatesTitle get() = t("自动检查更新", "Auto Check Updates")
    val autoCheckUpdatesSummary get() = t("启动时自动检查 GitHub 新版本并提示更新", "Silently check for new GitHub releases on app launch")
    val usageDiagnosticsTitle get() = t("使用情况与诊断", "Usage & diagnostics")
    val usageDiagnosticsSummary get() = t("自动发送系统环境与 Hook 兼容性统计", "Send OS environment and hook compatibility stats")
    val updateChecking get() = t("正在检查 GitHub 最新版本…", "Checking latest GitHub release…")
    fun updateUpToDate(tag: String): String = t("已是最新版本（$tag）", "Up to date ($tag)")
    fun updateAvailableSummary(tag: String): String = t("发现新版本 $tag", "Update available: $tag")
    fun updateFailed(err: String): String = t("检查更新失败：$err", "Update check failed: $err")
    val updateRecheck get() = t("重新检查", "Check Again")
    val updateDownloadShort get() = t("下载", "Download")
    val updateDownloadAction get() = t("下载更新", "Download Update")
    val updateDownloadApk get() = t("下载并安装更新", "Download & Install Update")
    val updateInstallApk get() = t("调起系统安装器", "Install Downloaded APK")
    val updateMirrorsTitle get() = t("下载源优选", "Download Mirror")
    val updateMirrorAuto get() = t("自动优选", "Auto (Fastest)")
    val updateMirrorGithub get() = t("GitHub 直连", "GitHub Direct")
    val updateMirrorRetest get() = t("测速", "Ping")
    val updateMirrorTesting get() = t("测速中…", "Testing…")
    val updateMirrorFailed get() = t("超时", "Timeout")
    val updateDownloading get() = t("正在下载更新包…", "Downloading update APK…")
    val updateVerifyingSha get() = t("正在校验 SHA-256…", "Verifying SHA-256…")
    val updateReadyInstall get() = t("更新包已就绪，请确认安装", "Update APK ready to install")
    val updateReadyInstallVerified get() = t("SHA-256 校验通过，更新包已就绪", "SHA-256 verified, update ready")
    val updateShaMismatch get() = t("安装包 SHA-256 校验失败，请切换下载源重试", "SHA-256 verification failed; try another mirror")
    val updateGrantInstallPerm get() = t("请先允许“安装未知应用”权限，完成后再次点击安装", "Allow installing unknown apps, then tap install again")
    val updateOpenInstallerFail get() = t("无法调起系统包管理器安装更新", "Unable to launch system package installer")
    val updateForceTitle get() = t("发现强制更新", "Required Update")
    val updateForceBanner get() = t("当前版本已停用或包含必须升级的更新，请下载并安装最新版本后继续使用。", "This version requires an update before continuing. Please download and install the latest release.")
    val updateExitApp get() = t("退出应用", "Exit App")
    val sectionDebug get() = t("调试", "Debug")
    val saveLogsTitle get() = t("保存日志文件", "Save Log File")
    val saveLogsSummary get() = t("将模块运行日志写入应用私有目录以便排查问题", "Write diagnostic events to private app storage")
    val exportLogsTitle get() = t("导出日志", "Export Logs")
    val exportLogsSummary get() = t("导出已记录的诊断日志文件", "Export recorded log file")
    val exportedLogsMsg get() = t("日志已导出", "Logs exported")
    val visitHomepage get() = t("访问主页", "Visit Homepage")
    val licenseLabel get() = t("许可证：", "License: ")
    val themeSystem get() = t("跟随系统", "System")
    val themeLight get() = t("浅色", "Light")
    val themeDark get() = t("深色", "Dark")
    val monetTitle get() = t("莫奈动态取色", "Monet Dynamic Color")
    val monetSummary get() = t("基于壁纸或所选种子色实时生成完整 HCT 色板", "Generate full HCT tonal palette from wallpaper or chosen seed")
    val seedColorTitle get() = t("主题种子色", "Accent Seed Color")
    val languageTitle get() = t("界面语言", "Language")
    val hideLauncherTitle get() = t("隐藏桌面图标", "Hide Launcher Icon")
    val hideLauncherSummary get() = t("隐藏后仍可在 LSPosed 管理器中点击本模块打开设置页", "App remains accessible from LSPosed Manager when hidden")
    val hideLauncherEnabledMsg get() = t("已隐藏桌面图标（可在 LSPosed 中打开本模块）", "Launcher icon hidden (open via LSPosed Manager)")
    val hideLauncherDisabledMsg get() = t("已恢复桌面图标显示", "Launcher icon restored")

    // Location Map Picker
    val mapProviderAmap get() = t("高德地图", "AMap")
    val mapProviderBaidu get() = t("百度地图", "Baidu Maps")
    val mapProviderGoogle get() = t("谷歌地图", "Google Maps")
    val mapProviderOsm get() = t("OpenStreetMap", "OpenStreetMap")
    fun mapProviderLabel(provider: io.github.shintokosei.opusetta.data.MapProvider): String = when (provider) {
        io.github.shintokosei.opusetta.data.MapProvider.AMAP -> mapProviderAmap
        io.github.shintokosei.opusetta.data.MapProvider.BAIDU -> mapProviderBaidu
        io.github.shintokosei.opusetta.data.MapProvider.GOOGLE -> mapProviderGoogle
        io.github.shintokosei.opusetta.data.MapProvider.OSM -> mapProviderOsm
    }
    val mapSwitchProvider get() = t("切换地图图源", "Switch Map Provider")
    val mapAutoPreferTitle get() = t("API 优选（自动选最快）", "Auto Fastest API")
    val mapAutoPreferBadge get() = t("自动", "Auto")
    val mapPingTesting get() = t("测速中", "Pinging")
    val mapPingTimeout get() = t("超时", "Timeout")
    fun mapAutoPreferSelectedMsg(label: String, ms: Long): String =
        t("已优选最快图源：$label (${ms}ms)", "Selected fastest map API: $label (${ms}ms)")
    val mapAutoPreferFailedMsg get() = t("所有地图图源测速均超时，请检查网络连接", "All map APIs timed out; check network")
    val searchAction get() = t("搜索", "Search")
    val moreOptions get() = t("更多选项", "More Options")
    val autoScopeClaudeMsg get() = t("已自动向 LSPosed 申请勾选推荐目标应用作用域", "Requested LSPosed scope for recommended target app(s)")
    val mapSearchHint get() = t("搜索城市或地点", "Search city or place")
    val mapApplyAction get() = t("应用选点到当前地区", "Apply Picked Coordinates")
    val mapManualShortAction get() = t("手动坐标", "Coords")
    val mapManualInputAction get() = t("手动输入坐标", "Manual Coords")
    val mapJumpActiveAction get() = t("回到当前预设", "Active Preset")
    fun mapAppliedMsg(lat: Double, lon: Double): String = if (isEn) {
        String.format(java.util.Locale.ROOT, "Applied GPS: %.5f, %.5f", lat, lon)
    } else {
        String.format(java.util.Locale.ROOT, "已应用定位坐标：%.5f, %.5f", lat, lon)
    }
    val mapSearchNotFound get() = t("未找到匹配地点，请换个关键词或直接拖动地图选点", "No matching place found; drag the map directly")
    val mapNoApiNote get() = t("高德 / 百度 / 谷歌 / OpenStreetMap 四源免 API Key 瓦片，自动完成 WGS-84 / GCJ-02 / BD-09 坐标纠偏", "Zero-API-key AMap / Baidu / Google / OSM tiles with automatic WGS-84 / GCJ-02 / BD-09 conversion")

    val sectionBackup get() = t("配置管理", "Configuration")
    val exportJsonTitle get() = t("导出 JSON 配置", "Export JSON Config")
    val exportJsonSummary get() = t("备份全部预设、自定义地区、机型与按应用规则", "Backup presets, custom regions, devices, and per-app rules")
    val importJsonTitle get() = t("导入 JSON 配置", "Import JSON Config")
    val importJsonSummary get() = t("从 JSON 文件恢复配置并立即同步到 LSPosed", "Restore from JSON and push immediately to LSPosed")
    val resetConfigTitle get() = t("重置为默认配置", "Reset to Defaults")
    val resetConfigSummary get() = t("清除自定义地区、机型与按应用覆写（保留外观设置）", "Clear custom regions, devices, and per-app overrides")

    // Dialogs & actions
    val save get() = t("保存", "Save")
    val cancel get() = t("取消", "Cancel")
    val delete get() = t("删除", "Delete")
    val edit get() = t("编辑", "Edit")
    val confirm get() = t("确认", "Confirm")
    val syncedMsg get() = t("配置已保存并同步", "Config saved & synced")
    val exportedMsg get() = t("配置已导出", "Configuration exported")
    val importedMsg get() = t("配置已导入并同步", "Configuration imported & synced")
    val importFailedMsg get() = t("导入失败：JSON 格式无效", "Import failed: invalid JSON")
    val resetDoneMsg get() = t("已恢复默认配置", "Reset to defaults")
    val scopeApprovedMsg get() = t("作用域已更新，请重启目标应用生效", "Scope updated; restart target app to apply")
    val seedNames get() = if (isEn) {
        listOf("System Wallpaper", "Warm Terracotta", "Ocean Blue", "Forest Green", "Royal Violet", "Amber Gold", "Rose Pink")
    } else {
        listOf("系统壁纸取色", "陶土橙", "海蓝", "森绿", "紫韵", "琥珀金", "玫瑰粉")
    }

    companion object {
        fun of(lang: UiLanguage): Strings = Strings(lang == UiLanguage.EN)
    }
}
