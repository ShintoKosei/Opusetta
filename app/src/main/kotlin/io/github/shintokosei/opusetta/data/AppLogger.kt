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

package io.github.shintokosei.opusetta.data

import android.content.Context
import android.os.Build
import io.github.shintokosei.opusetta.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLogger {
    private const val MAX_LOG_BYTES = 512 * 1024L
    private val lock = Any()

    fun logFile(context: Context): File = File(File(context.filesDir, "logs"), "opusetta.log")

    fun append(context: Context, enabled: Boolean, tag: String, message: String) {
        if (!enabled) return
        synchronized(lock) {
            runCatching {
                val file = logFile(context)
                file.parentFile?.mkdirs()
                if (file.exists() && file.length() > MAX_LOG_BYTES) {
                    file.writeText("--- Log rotated at ${timestamp()} ---\n")
                }
                if (!file.exists()) {
                    file.writeText(headerText())
                }
                file.appendText("${timestamp()} [$tag] $message\n")
            }
        }
    }

    fun exportContent(context: Context): String {
        val file = logFile(context)
        val body = if (file.exists()) runCatching { file.readText() }.getOrDefault("") else ""
        return if (body.isBlank()) headerText() + "(No runtime log lines recorded yet)\n" else body
    }

    private fun headerText(): String = buildString {
        appendLine("Opusetta ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Captured: ${timestamp()}")
        appendLine("--------------------------------------------------")
    }

    private fun timestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT).format(Date())
}
