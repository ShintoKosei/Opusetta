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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.shintokosei.opusetta.model.ModuleConfig

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val versionName: String = "",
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
                val verName = if (info.packageName in ModuleConfig.ADAPTED_TARGET_VERSIONS) {
                    runCatching { pm.getPackageInfo(info.packageName, 0).versionName.orEmpty().trim() }
                        .getOrDefault("")
                } else {
                    ""
                }
                InstalledAppItem(
                    packageName = info.packageName,
                    label = label.ifBlank { info.packageName },
                    isSystem = isSys,
                    versionName = verName,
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

object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(160)

    fun get(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String, sizePx: Int): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(packageName)?.let { return@withContext it }
            val image = runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                renderDrawable(drawable, sizePx).asImageBitmap()
            }.getOrNull()
            if (image != null) cache.put(packageName, image)
            image
        }
    }

    private fun renderDrawable(drawable: Drawable, sizePx: Int): Bitmap {
        val size = sizePx.coerceIn(64, 192)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val oldBounds = drawable.copyBounds()
        val iw = drawable.intrinsicWidth
        val ih = drawable.intrinsicHeight
        if (iw > 0 && ih > 0 && iw != ih) {
            val scale = minOf(size.toFloat() / iw, size.toFloat() / ih)
            val w = (iw * scale).toInt().coerceAtLeast(1)
            val h = (ih * scale).toInt().coerceAtLeast(1)
            val left = (size - w) / 2
            val top = (size - h) / 2
            drawable.setBounds(left, top, left + w, top + h)
        } else {
            drawable.setBounds(0, 0, size, size)
        }
        drawable.draw(canvas)
        drawable.bounds = oldBounds
        return bitmap
    }
}
