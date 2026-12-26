/*
 * SPDX-License-Identifier: LicenseRef-SCNC-1.0
 *
 * Copyright (c) 2026 ShintoKosei (NL8526)
 *
 * Licensed under the Strong Copyleft + No Claude License, Version 1.0 (SCNC-1.0).
 * Derivatives must disclose Corresponding Source under SCNC-1.0.
 * Zero rights granted to Anthropic, PBC or Claude models/tools (Sections 2.1-2.6;
 * no personal-tool/IDE exception, and verbal author waivers are void; see LICENSE).
 */

package io.github.shintokosei.opusetta.ui

import android.content.Context
import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.shintokosei.opusetta.App
import io.github.shintokosei.opusetta.R
import io.github.shintokosei.opusetta.data.MapProvider
import io.github.shintokosei.opusetta.model.ModuleConfig
import io.github.shintokosei.opusetta.model.UiLanguage
import java.util.Locale

class Strings private constructor(
    val isEn: Boolean,
    val locale: Locale,
    private val res: Resources?,
) {
    /** Compatibility helper for non-localized overlays and JVM tests without Android Resources. */
    fun t(zh: String, en: String): String = if (isEn) en else zh

    private fun str(@StringRes id: Int, vararg args: Any): String {
        val r = res ?: return ""
        val raw = if (args.isEmpty()) r.getString(id) else r.getString(id, *args)
        val brand = io.github.shintokosei.opusetta.data.HookStatus.detectedFrameworkBrand
        return if (brand != "LSPosed" && raw.contains("LSPosed")) raw.replace("LSPosed", brand) else raw
    }

    val appName get() = res?.getString(R.string.app_name) ?: "Opusetta"
    val appSubtitle get() = str(R.string.app_subtitle)
    val listSeparator get() = str(R.string.list_separator)

    // Tabs
    val tabOverview get() = str(R.string.tab_overview)
    val tabLocation get() = str(R.string.tab_location)
    val tabTargets get() = str(R.string.tab_targets)
    val tabSettings get() = str(R.string.tab_settings)

    // Status
    val statusRunning get() = str(R.string.status_running)
    val statusInactive get() = str(R.string.status_inactive)
    val statusPaused get() = str(R.string.status_paused)
    val statusModuleActive get() = str(R.string.status_module_active)
    val statusModuleInactive get() = str(R.string.status_module_inactive)
    val statusHintEnable get() = str(R.string.status_hint_enable)
    fun lspApiLine(api: Int): String = str(R.string.lsp_api_line, if (api > 0) api else 102)
    fun lspScopedLine(names: List<String>, total: Int): String = when {
        total == 0 -> str(R.string.lsp_scoped_none)
        names.isEmpty() -> str(R.string.lsp_scoped_count, total)
        total <= names.size -> str(R.string.lsp_scoped_names, names.joinToString(listSeparator))
        else -> str(R.string.lsp_scoped_names_more, names.joinToString(listSeparator), total)
    }
    val statusScopeCount: (Int, Int) -> String = { scoped, running ->
        str(R.string.status_scope_count, scoped, running)
    }
    val statScopedTitle get() = str(R.string.stat_scoped_title)
    val statFeaturesTitle get() = str(R.string.stat_features_title)
    fun lspScopedCountLine(total: Int): String = str(R.string.lsp_scoped_count_line, total)
    val disableMasterTitle get() = str(R.string.disable_master_title)
    val disableMasterMessage get() = str(R.string.disable_master_message)
    val disableMasterConfirm get() = str(R.string.disable_master_confirm)
    val liveMonitoringBadge get() = str(R.string.live_monitoring_badge)
    val hotReloadAction get() = str(R.string.hot_reload_action)
    val hotReloadAllAction get() = str(R.string.hot_reload_all_action)
    val hotReloadingBadge get() = str(R.string.hot_reload_ing_badge)
    val staleBadge get() = str(R.string.stale_badge)
    val launchAppAction get() = str(R.string.launch_app_action)
    val hotReloadSuccessMsg get() = str(R.string.hot_reload_success_msg)
    fun hotReloadSummaryMsg(ok: Int, fail: Int): String =
        if (fail == 0) str(R.string.hot_reload_summary_ok, ok) else str(R.string.hot_reload_summary_partial, ok, fail)
    fun hotReloadFailMsg(detail: String?): String =
        if (detail.isNullOrBlank()) str(R.string.hot_reload_fail) else str(R.string.hot_reload_fail_detail, detail)
    val launchAppFailedMsg get() = str(R.string.launch_app_failed_msg)

    // IP Geo & Audit
    val exitIp get() = str(R.string.exit_ip)
    val exitIpMaskToggleDesc get() = str(R.string.exit_ip_mask_toggle_desc)
    val checking get() = str(R.string.checking)
    val checkFailedRetry get() = str(R.string.check_failed_retry)
    val tapToCheck get() = str(R.string.tap_to_check)
    val refresh get() = str(R.string.refresh)
    val applyMatchedRegion get() = str(R.string.apply_matched_region)
    val ipAuditAction get() = str(R.string.ip_audit_action)
    fun ipRiskScoreLabel(score: Int): String = str(R.string.ip_risk_score_label, score)
    val ipAuditTitle get() = str(R.string.ip_audit_title)
    val ipAuditRunning get() = str(R.string.ip_audit_running)
    val ipAuditReRun get() = str(R.string.ip_audit_re_run)
    val ipAuditPassBanner get() = str(R.string.ip_audit_pass_banner)
    val ipAuditWarnBanner get() = str(R.string.ip_audit_warn_banner)
    val ipAuditFailBanner get() = str(R.string.ip_audit_fail_banner)
    val ipAuditLevelPass get() = str(R.string.ip_audit_level_pass)
    val ipAuditLevelWarn get() = str(R.string.ip_audit_level_warn)
    val ipAuditLevelFail get() = str(R.string.ip_audit_level_fail)
    val ipAuditExternalSection get() = str(R.string.ip_audit_external_section)
    val ipAuditOpenBrowserFail get() = str(R.string.ip_audit_open_browser_fail)
    val ipDatacenterWarn get() = str(R.string.ip_datacenter_warn)
    val ipProxyWarn get() = str(R.string.ip_proxy_warn)
    fun ipMismatchWarn(ipCountry: String, spoofCountry: String): String =
        str(R.string.ip_mismatch_warn, ipCountry, spoofCountry)
    val disclaimer get() = str(R.string.disclaimer)

    // Regions
    val sectionRegions get() = str(R.string.section_regions)
    val addCustomRegion get() = str(R.string.add_custom_region)
    val browseAllRegions get() = str(R.string.browse_all_regions)
    val longPressToEdit get() = str(R.string.long_press_to_edit)
    val regionPickerTitle get() = str(R.string.region_picker_title)
    val regionSearchHint get() = str(R.string.region_search_hint)
    val regionPickerHint get() = str(R.string.region_picker_hint)
    val pinnedRegionsSection get() = str(R.string.pinned_regions_section)
    val pinnedHomeEmptyTitle get() = str(R.string.pinned_home_empty_title)
    val pinnedHomeEmptySummary get() = str(R.string.pinned_home_empty_summary)
    val allSafeRegionsSection get() = str(R.string.all_safe_regions_section)
    val areaAll get() = str(R.string.area_all)
    val areaEurope get() = str(R.string.area_europe)
    val areaAmericas get() = str(R.string.area_americas)
    val areaApac get() = str(R.string.area_apac)
    val areaMeaLatam get() = str(R.string.area_mea_latam)
    val areaGuarded get() = str(R.string.area_guarded)
    val claudeGuardedBadge get() = str(R.string.claude_guarded_badge)
    val pinRegionAction get() = str(R.string.pin_region_action)
    val unpinRegionAction get() = str(R.string.unpin_region_action)
    val modifiedTag get() = str(R.string.modified_tag)
    val restorePresetDefault get() = str(R.string.restore_preset_default)
    val restoredPresetMsg get() = str(R.string.restored_preset_msg)
    val builtInTag get() = str(R.string.built_in_tag)
    val customTag get() = str(R.string.custom_tag)
    val sectionEnvPreview get() = str(R.string.section_env_preview)
    val envCountryCarrier get() = str(R.string.env_country_carrier)
    val envMccMnc get() = str(R.string.env_mcc_mnc)
    val envLocaleTz get() = str(R.string.env_locale_tz)
    val envLocation get() = str(R.string.env_location)
    val envAndroidId get() = str(R.string.env_android_id)
    val envDeviceModel get() = str(R.string.env_device_model)
    val envSignals get() = str(R.string.env_signals)
    val envGuard get() = str(R.string.env_guard)
    val envNearbyWifi get() = str(R.string.env_nearby_wifi)
    val tapToRegenerate get() = str(R.string.tap_to_regenerate)
    val tapToViewWifi get() = str(R.string.tap_to_view_wifi)
    val tapToPickLocation get() = str(R.string.tap_to_pick_location)
    val wifiPreviewTitle get() = str(R.string.wifi_preview_title)
    val wifiPreviewSummary get() = str(R.string.wifi_preview_summary)
    val wifiViewRowTitle get() = str(R.string.wifi_view_row_title)
    val wifiRegenerateBatch get() = str(R.string.wifi_regenerate_batch)
    val close get() = str(R.string.close)
    fun wifiRegeneratedMsg(ssid: String): String = str(R.string.wifi_regenerated_msg, ssid)
    val disabledLabel get() = str(R.string.disabled_label)
    val enabledLabel get() = str(R.string.enabled_label)
    fun driftOnFormat(seconds: Int, meters: Int): String = str(R.string.drift_on_format, meters, seconds)

    // Dialogs
    val dialogRegionAddTitle get() = str(R.string.dialog_region_add_title)
    val dialogRegionInspectTitle get() = str(R.string.dialog_region_inspect_title)
    val dialogRegionEditTitle get() = str(R.string.dialog_region_edit_title)
    val dialogRegionModifiedSummary get() = str(R.string.dialog_region_modified_summary)
    val dialogRegionBuiltinSummary get() = str(R.string.dialog_region_builtin_summary)
    val dialogRegionCustomSummary get() = str(R.string.dialog_region_custom_summary)
    val dialogRegionFieldLabel get() = str(R.string.dialog_region_field_label)
    val dialogRegionFieldIso get() = str(R.string.dialog_region_field_iso)
    val dialogRegionFieldTimezone get() = str(R.string.dialog_region_field_timezone)
    val dialogRegionFieldCarrier get() = str(R.string.dialog_region_field_carrier)
    val dialogRegionFieldCity get() = str(R.string.dialog_region_field_city)
    val dialogRegionFieldLat get() = str(R.string.dialog_region_field_lat)
    val dialogRegionFieldLon get() = str(R.string.dialog_region_field_lon)
    val dialogDeviceFieldName get() = str(R.string.dialog_device_field_name)
    val dialogDeviceSavedHeader get() = str(R.string.dialog_device_saved_header)
    val dialogSeedSummary get() = str(R.string.dialog_seed_summary)
    val dialogSeedField get() = str(R.string.dialog_seed_field)
    val dialogSeedGenerateRandom get() = str(R.string.dialog_seed_generate_random)

    // Targets tab
    val searchAppsHint get() = str(R.string.search_apps_hint)
    val showSystemApps get() = str(R.string.show_system_apps)
    val sectionScopedApps get() = str(R.string.section_scoped_apps)
    val sectionInstalledApps get() = str(R.string.section_installed_apps)
    val scopedBadge get() = str(R.string.scoped_badge)
    val runningBadge get() = str(R.string.running_badge)
    val overrideBadge get() = str(R.string.override_badge)
    val pausedBadge get() = str(R.string.paused_badge)
    val inheritGlobalSummary get() = str(R.string.inherit_global_summary)
    val addToScope get() = str(R.string.add_to_scope)
    val removeFromScope get() = str(R.string.remove_from_scope)
    val configureRule get() = str(R.string.configure_rule)
    val appConfigScopeTitle get() = str(R.string.app_config_scope_title)
    val appConfigScopeSummary get() = str(R.string.app_config_scope_summary)
    val appConfigEnableSpoofingTitle get() = str(R.string.app_config_enable_spoofing_title)
    val appConfigInheritGlobalTitle get() = str(R.string.app_config_inherit_global_title)
    val appConfigInheritGlobalSummary get() = str(R.string.app_config_inherit_global_summary)
    val appConfigNotRunningHint get() = str(R.string.app_config_not_running_hint)
    val appConfigResetOverride get() = str(R.string.app_config_reset_override)
    val appConfigApplyCountries get() = str(R.string.app_config_apply_countries)
    val scopeRequiresLsp get() = str(R.string.scope_requires_lsp)

    // Settings tab
    val sectionMaster get() = str(R.string.section_master)
    val masterSwitchTitle get() = str(R.string.master_switch_title)
    val masterSwitchSummary get() = str(R.string.master_switch_summary)
    val ipLinkTitle get() = str(R.string.ip_link_title)
    val ipLinkSummary get() = str(R.string.ip_link_summary)

    // Pre-Launch Guard
    val sectionPreLaunchGuard get() = str(R.string.section_pre_launch_guard)
    val guardEnabledTitle get() = str(R.string.guard_enabled_title)
    val guardEnabledSummary get() = str(R.string.guard_enabled_summary)
    val guardSystemTitle get() = str(R.string.guard_system_title)
    val guardSystemSummary get() = str(R.string.guard_system_summary)
    val guardStrictRawTitle get() = str(R.string.guard_strict_raw_title)
    val guardStrictRawSummary get() = str(R.string.guard_strict_raw_summary)
    val guardExitIpTitle get() = str(R.string.guard_exit_ip_title)
    val guardExitIpSummary get() = str(R.string.guard_exit_ip_summary)
    val guardRiskyIpTitle get() = str(R.string.guard_risky_ip_title)
    val guardRiskyIpSummary get() = str(R.string.guard_risky_ip_summary)
    val guardMismatchIpTitle get() = str(R.string.guard_mismatch_ip_title)
    val guardMismatchIpSummary get() = str(R.string.guard_mismatch_ip_summary)
    val guardNonTunProxyTitle get() = str(R.string.guard_non_tun_proxy_title)
    val guardNonTunProxySummary get() = str(R.string.guard_non_tun_proxy_summary)
    val guardCountriesTitle get() = str(R.string.guard_countries_title)
    val guardCountriesHint get() = str(R.string.guard_countries_hint)
    val guardPresetCn3 get() = str(R.string.guard_preset_cn3)
    val guardPresetStrict get() = str(R.string.guard_preset_strict)
    val guardPresetUsJp get() = str(R.string.guard_preset_us_jp)
    val guardPresetClear get() = str(R.string.guard_preset_clear)
    val claudeGuardFixedNote get() = str(R.string.claude_guard_fixed_note)

    // Hook groups
    val sectionHookGroups get() = str(R.string.section_hook_groups)
    val hookTelephonyTitle get() = str(R.string.hook_telephony_title)
    val hookTelephonySummary get() = str(R.string.hook_telephony_summary)
    val hookTimezoneTitle get() = str(R.string.hook_timezone_title)
    val hookTimezoneSummary get() = str(R.string.hook_timezone_summary)
    val hookLocaleTitle get() = str(R.string.hook_locale_title)
    val hookLocaleSummary get() = str(R.string.hook_locale_summary)
    val hookLocationTitle get() = str(R.string.hook_location_title)
    val hookLocationSummary get() = str(R.string.hook_location_summary)
    val hookDriftTitle get() = str(R.string.hook_drift_title)
    val hookDriftSummary get() = str(R.string.hook_drift_summary)
    val hookDriftIntervalTitle get() = str(R.string.hook_drift_interval_title)
    val hookDriftRadiusTitle get() = str(R.string.hook_drift_radius_title)
    val hookBuildTitle get() = str(R.string.hook_build_title)
    val hookBuildSummary get() = str(R.string.hook_build_summary)
    val hookAndroidIdTitle get() = str(R.string.hook_android_id_title)
    val hookAndroidIdSummary get() = str(R.string.hook_android_id_summary)
    val hookWifiTitle get() = str(R.string.hook_wifi_title)
    val hookWifiSummary get() = str(R.string.hook_wifi_summary)
    val hookFakeWifiTitle get() = str(R.string.hook_fake_wifi_title)
    val hookFakeWifiSummary get() = str(R.string.hook_fake_wifi_summary)
    val nearbyWifiCountTitle get() = str(R.string.nearby_wifi_count_title)
    val hookUnmeteredTitle get() = str(R.string.hook_unmetered_title)
    val hookUnmeteredSummary get() = str(R.string.hook_unmetered_summary)

    // Device identity
    val sectionIdentity get() = str(R.string.section_identity)
    val deviceModelTitle get() = str(R.string.device_model_title)
    val deviceAutoMatch get() = str(R.string.device_auto_match)
    val devicePreviewTitle get() = str(R.string.device_preview_title)
    val customDeviceAdd get() = str(R.string.custom_device_add)
    val androidIdSeedTitle get() = str(R.string.android_id_seed_title)
    val androidIdSeedAuto get() = str(R.string.android_id_seed_auto)

    // Appearance
    val sectionAppearance get() = str(R.string.section_appearance)
    val uiEngineTitle get() = str(R.string.ui_engine_title)
    val uiEngineMiuix get() = "Miuix"
    val uiEngineOpuix get() = "Opuix"
    val liquidGlassTitle get() = str(R.string.liquid_glass_title)
    val liquidGlassSummary get() = str(R.string.liquid_glass_summary)
    val glassBlurTitle get() = str(R.string.glass_blur_title)
    val glassBlurSummary get() = str(R.string.glass_blur_summary)
    val themeModeTitle get() = str(R.string.theme_mode_title)
    val themeSettingsTitle get() = str(R.string.theme_settings_title)
    val themeSettingsSummary get() = str(R.string.theme_settings_summary)
    val showNavBadgeTitle get() = str(R.string.show_nav_badge_title)
    val showNavBadgeSummary get() = str(R.string.show_nav_badge_summary)
    val paletteStyleTitle get() = str(R.string.palette_style_title)
    val colorSpecTitle get() = str(R.string.color_spec_title)
    val colorSpecSummary get() = str(R.string.color_spec_summary)
    val predictiveBackTitle get() = str(R.string.predictive_back_title)
    val predictiveBackSummary get() = str(R.string.predictive_back_summary)
    val pbNames get() = listOf(
        str(R.string.pb_none),
        str(R.string.pb_aosp),
        str(R.string.pb_miuix),
        str(R.string.pb_scale),
        str(R.string.pb_classic),
    )
    val paletteStyleNames get() = listOf(
        "TonalSpot", "Neutral", "Vibrant", "Expressive", "Rainbow",
        "FruitSalad", "Monochrome", "Fidelity", "Content", "Cmf",
    )
    val settingsRulesSummary get() = str(R.string.settings_rules_summary)
    val settingsHooksSummary get() = str(R.string.settings_hooks_summary)
    val settingsIdentitySummary get() = str(R.string.settings_identity_summary)
    val sectionOther get() = str(R.string.section_other)

    // About & Updates
    val aboutShortTitle get() = str(R.string.about_short_title)
    val aboutTitle get() = str(R.string.about_title)
    val aboutHeaderSection get() = str(R.string.about_header_section)
    val aboutSourceTitle get() = str(R.string.about_source_title)
    val aboutSourceSummary get() = str(R.string.about_source_summary)
    val aboutTranslateTitle get() = str(R.string.about_translate_title)
    val aboutTranslateSummary get() = str(R.string.about_translate_summary)
    val aboutLicensesTitle get() = str(R.string.about_licenses_title)
    val aboutLicensesSummary get() = str(R.string.about_licenses_summary)
    val aboutReleasesTitle get() = str(R.string.about_releases_title)
    val aboutReleasesSummary get() = str(R.string.about_releases_summary)
    val autoCheckUpdatesTitle get() = str(R.string.auto_check_updates_title)
    val autoCheckUpdatesSummary get() = str(R.string.auto_check_updates_summary)
    val usageDiagnosticsTitle get() = str(R.string.usage_diagnostics_title)
    val usageDiagnosticsSummary get() = str(R.string.usage_diagnostics_summary)
    val updateChecking get() = str(R.string.update_checking)
    fun updateUpToDate(tag: String): String = str(R.string.update_up_to_date, tag)
    fun updateAvailableSummary(tag: String): String = str(R.string.update_available_summary, tag)
    fun updateFailed(err: String): String = str(R.string.update_failed, err)
    val updateRecheck get() = str(R.string.update_recheck)
    val updateDownloadShort get() = str(R.string.update_download_short)
    val updateDownloadAction get() = str(R.string.update_download_action)
    val updateDownloadApk get() = str(R.string.update_download_apk)
    val updateInstallApk get() = str(R.string.update_install_apk)
    val updateLater get() = str(R.string.update_later)
    val updateNow get() = str(R.string.update_now)
    val updateMirrorsTitle get() = str(R.string.update_mirrors_title)
    val updateMirrorAuto get() = str(R.string.update_mirror_auto)
    val updateMirrorGithub get() = str(R.string.update_mirror_github)
    val updateMirrorRetest get() = str(R.string.update_mirror_retest)
    val updateMirrorTesting get() = str(R.string.update_mirror_testing)
    val updateMirrorFailed get() = str(R.string.update_mirror_failed)
    val updateDownloading get() = str(R.string.update_downloading)
    val updateVerifyingSha get() = str(R.string.update_verifying_sha)
    val updateReadyInstall get() = str(R.string.update_ready_install)
    val updateReadyInstallVerified get() = str(R.string.update_ready_install_verified)
    val updateShaMismatch get() = str(R.string.update_sha_mismatch)
    val updateGrantInstallPerm get() = str(R.string.update_grant_install_perm)
    val updateOpenInstallerFail get() = str(R.string.update_open_installer_fail)
    val updateForceTitle get() = str(R.string.update_force_title)
    val updateForceBanner get() = str(R.string.update_force_banner)
    val updateExitApp get() = str(R.string.update_exit_app)

    // Debug & Logs
    val sectionDebug get() = str(R.string.section_debug)
    val saveLogsTitle get() = str(R.string.save_logs_title)
    val saveLogsSummary get() = str(R.string.save_logs_summary)
    val exportLogsTitle get() = str(R.string.export_logs_title)
    val exportLogsSummary get() = str(R.string.export_logs_summary)
    val exportedLogsMsg get() = str(R.string.exported_logs_msg)
    val visitHomepage get() = str(R.string.visit_homepage)
    val licenseLabel get() = str(R.string.license_label)

    // Theme & Language
    val themeSystem get() = str(R.string.theme_system)
    val themeLight get() = str(R.string.theme_light)
    val themeDark get() = str(R.string.theme_dark)
    val monetTitle get() = str(R.string.monet_title)
    val monetSummary get() = str(R.string.monet_summary)
    val seedColorTitle get() = str(R.string.seed_color_title)
    val languageTitle get() = str(R.string.language_title)
    val languageFollowSystem get() = str(R.string.language_follow_system)
    val hideLauncherTitle get() = str(R.string.hide_launcher_title)
    val hideLauncherSummary get() = str(R.string.hide_launcher_summary)
    val hideLauncherEnabledMsg get() = str(R.string.hide_launcher_enabled_msg)
    val hideLauncherDisabledMsg get() = str(R.string.hide_launcher_disabled_msg)

    // Location Map Picker
    val mapProviderAmap get() = str(R.string.map_provider_amap)
    val mapProviderBaidu get() = str(R.string.map_provider_baidu)
    val mapProviderGoogle get() = str(R.string.map_provider_google)
    val mapProviderOsm get() = str(R.string.map_provider_osm)
    fun mapProviderLabel(provider: MapProvider): String = when (provider) {
        MapProvider.AMAP -> mapProviderAmap
        MapProvider.BAIDU -> mapProviderBaidu
        MapProvider.GOOGLE -> mapProviderGoogle
        MapProvider.OSM -> mapProviderOsm
    }
    val mapSwitchProvider get() = str(R.string.map_switch_provider)
    val mapAutoPreferTitle get() = str(R.string.map_auto_prefer_title)
    val mapAutoPreferBadge get() = str(R.string.map_auto_prefer_badge)
    val mapPingTesting get() = str(R.string.map_ping_testing)
    val mapPingTimeout get() = str(R.string.map_ping_timeout)
    fun mapAutoPreferSelectedMsg(label: String, ms: Long): String =
        str(R.string.map_auto_prefer_selected_msg, label, ms)
    val mapAutoPreferFailedMsg get() = str(R.string.map_auto_prefer_failed_msg)
    val searchAction get() = str(R.string.search_action)
    val moreOptions get() = str(R.string.more_options)
    val autoScopeClaudeMsg get() = str(R.string.auto_scope_claude_msg)
    val mapSearchHint get() = str(R.string.map_search_hint)
    val mapApplyAction get() = str(R.string.map_apply_action)
    val mapManualShortAction get() = str(R.string.map_manual_short_action)
    val mapManualInputAction get() = str(R.string.map_manual_input_action)
    val mapManualInputSummary get() = str(R.string.map_manual_input_summary)
    val mapManualInputFieldHint get() = str(R.string.map_manual_input_field_hint)
    val mapManualInputFieldShort get() = str(R.string.map_manual_input_field_short)
    fun mapCoordsReadout(gcj: String, bd: String): String = str(R.string.map_coords_readout, gcj, bd)
    val mapJumpActiveAction get() = str(R.string.map_jump_active_action)
    fun mapAppliedMsg(lat: Double, lon: Double): String = str(R.string.map_applied_msg, lat, lon)
    val mapSearchNotFound get() = str(R.string.map_search_not_found)
    val mapNoApiNote get() = str(R.string.map_no_api_note)

    // Backup & Actions
    val sectionBackup get() = str(R.string.section_backup)
    val exportJsonTitle get() = str(R.string.export_json_title)
    val exportJsonSummary get() = str(R.string.export_json_summary)
    val importJsonTitle get() = str(R.string.import_json_title)
    val importJsonSummary get() = str(R.string.import_json_summary)
    val resetConfigTitle get() = str(R.string.reset_config_title)
    val resetConfigSummary get() = str(R.string.reset_config_summary)
    val save get() = str(R.string.save)
    val cancel get() = str(R.string.cancel)
    val delete get() = str(R.string.delete)
    val edit get() = str(R.string.edit)
    val confirm get() = str(R.string.confirm)
    val syncedMsg get() = str(R.string.synced_msg)
    val exportedMsg get() = str(R.string.exported_msg)
    val exportFailedMsg get() = str(R.string.export_failed_msg)
    val importedMsg get() = str(R.string.imported_msg)
    val importFailedMsg get() = str(R.string.import_failed_msg)
    val resetDoneMsg get() = str(R.string.reset_done_msg)
    val scopeApprovedMsg get() = str(R.string.scope_approved_msg)

    val seedNames get() = listOf(
        str(R.string.seed_wallpaper),
        str(R.string.seed_terracotta),
        str(R.string.seed_ocean),
        str(R.string.seed_forest),
        str(R.string.seed_violet),
        str(R.string.seed_amber),
        str(R.string.seed_rose),
    )

    // GMS Risk Guard & Companion Domain Routing
    val gmsNotRecommendedBadge get() = str(R.string.gms_not_recommended_badge)
    val gmsRiskWarningBanner get() = str(R.string.gms_risk_warning_banner)
    val scopeVersionTooNewBadge get() = str(R.string.scope_version_too_new_badge)
    fun scopeLocalVersionLine(localVer: String): String = str(R.string.scope_local_version_line, localVer)
    fun scopeAdaptedVersionLine(installed: String, adapted: String): String = str(R.string.scope_adapted_version_line, installed, adapted)
    val scopeUnadaptedCardTitle get() = str(R.string.scope_unadapted_card_title)
    val scopeUnadaptedCardNote get() = str(R.string.scope_unadapted_card_note)
    fun scopeVersionTooNewBannerSingle(appName: String, installed: String, adapted: String): String = str(R.string.scope_version_too_new_banner_single, appName, installed, adapted)
    fun scopeVersionTooNewBannerMulti(details: String): String = str(R.string.scope_version_too_new_banner_multi, details)
    val companionRoutingSection get() = str(R.string.companion_routing_section)
    val companionRoutingDesc get() = str(R.string.companion_routing_desc)
    val companionRoutingCopy get() = str(R.string.companion_routing_copy)
    val companionRoutingCopyOnly get() = str(R.string.companion_routing_copy_only)
    fun companionRoutingCopyAndOpen(client: String): String = str(R.string.companion_routing_copy_and_open, client)
    val companionRoutingCopiedGeneric get() = str(R.string.companion_routing_copied_generic)
    val companionRoutingCopiedV2ray get() = str(R.string.companion_routing_copied_v2ray)
    val companionRoutingPreviewToggle get() = str(R.string.companion_routing_preview_toggle)
    val companionRoutingPreviewHide get() = str(R.string.companion_routing_preview_hide)
    val fingerprintCopiedMsg get() = str(R.string.fingerprint_copied_msg)
    val tapToCopyHint get() = str(R.string.tap_to_copy_hint)
    val tapToViewDevice get() = str(R.string.tap_to_view_device)
    val envWirelessNetwork get() = str(R.string.env_wireless_network)
    val envInstallerMedia get() = str(R.string.env_installer_media)
    val envWifi6WapiOff get() = str(R.string.env_wifi6_wapi_off)
    val envProxyHiddenIpv6 get() = str(R.string.env_proxy_hidden_ipv6)
    val envPlayStore get() = str(R.string.env_play_store)
    val envWidevineDrm get() = str(R.string.env_widevine_drm)
    val envPassthrough get() = str(R.string.env_passthrough)

    companion object {
        fun of(context: Context, config: ModuleConfig): Strings =
            of(context, config.languageTag, config.language)

        fun of(context: Context, languageTag: String, fallback: UiLanguage): Strings {
            val (localizedRes, loc) = AppLocales.localizedResources(context, languageTag, fallback)
            val isEn = !loc.language.equals("zh", ignoreCase = true)
            return Strings(isEn = isEn, locale = loc, res = localizedRes)
        }

        fun of(lang: UiLanguage, languageTag: String = ""): Strings {
            val ctx = App.appContext
            if (ctx != null) return of(ctx, languageTag, lang)
            val loc = AppLocales.resolveLocale(languageTag, lang)
            val isEn = !loc.language.equals("zh", ignoreCase = true)
            return Strings(isEn = isEn, locale = loc, res = null)
        }
    }
}
