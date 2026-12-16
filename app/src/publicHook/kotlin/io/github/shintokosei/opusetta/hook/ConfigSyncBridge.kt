package io.github.shintokosei.opusetta.hook

import android.content.Context
import android.util.Log
import io.github.libxposed.service.XposedService
import io.github.shintokosei.opusetta.model.ModuleConfig
import java.io.FileOutputStream

/**
 * Open-source shell config sync bridge.
 */
internal object ConfigSyncBridge {
    private const val TAG = "Opusetta"

    fun writeRemoteSync(context: Context, svc: XposedService, json: String): Boolean {
        var prefsOk = false
        var fileOk = false

        runCatching {
            val remote = svc.getRemotePreferences(ModuleConfig.PREFS_NAME)
            prefsOk = remote.edit()
                .putString(ModuleConfig.CONFIG_KEY, json)
                .putLong("updated_at", System.currentTimeMillis())
                .commit()
        }.onFailure {
            Log.e(TAG, "ConfigRepository: RemotePreferences push failed", it)
        }

        runCatching {
            svc.openRemoteFile(ModuleConfig.REMOTE_FILE_NAME).use { pfd ->
                FileOutputStream(pfd.fileDescriptor).use { fos ->
                    fos.channel.truncate(0L)
                    fos.channel.position(0L)
                    fos.write(json.toByteArray(Charsets.UTF_8))
                    fos.flush()
                    fos.fd.sync()
                }
            }
            fileOk = true
        }.onFailure {
            Log.w(TAG, "ConfigRepository: openRemoteFile write skipped: ${it.javaClass.simpleName}: ${it.message}")
        }

        Log.i(TAG, "ConfigRepository: synced (prefsOk=$prefsOk, fileOk=$fileOk, len=${json.length})")
        return prefsOk || fileOk
    }

    fun migrateOnStartup(context: Context) = Unit

    fun onManagerResume(context: Context) = Unit
}
