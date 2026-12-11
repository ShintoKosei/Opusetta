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
