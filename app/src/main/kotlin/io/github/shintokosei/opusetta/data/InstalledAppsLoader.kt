package io.github.shintokosei.opusetta.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import io.github.shintokosei.opusetta.model.ModuleConfig

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
)

object InstalledAppsLoader {
    fun load(context: Context, selfPackage: String = context.packageName): List<InstalledAppItem> {
        val pm = context.packageManager
        val apps = runCatching {
            pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
        }.getOrDefault(emptyList())

        return apps.asSequence()
            .filter { it.packageName != selfPackage }
            .map { info ->
                val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                val label = runCatching { pm.getApplicationLabel(info).toString() }
                    .getOrDefault(info.packageName)
                InstalledAppItem(
                    packageName = info.packageName,
                    label = label.ifBlank { info.packageName },
                    isSystem = isSys,
                )
            }
            .sortedWith(
                compareByDescending<InstalledAppItem> { it.packageName in ModuleConfig.RECOMMENDED_PACKAGES }
                    .thenBy { it.isSystem }
                    .thenBy { it.label.lowercase() },
            )
            .toList()
    }
}
