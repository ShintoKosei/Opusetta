package io.github.shintokosei.opusetta.hook

import android.app.Activity
import android.content.Context

internal object RemoteGate {
    fun isLocallyLocked(context: Context): Boolean = false

    fun isBlocked(): Boolean = false

    fun checkOnAppResume(
        activity: Activity,
        currentVersionCode: Int,
        onResult: (blocked: Boolean, forceUpdate: Boolean) -> Unit,
    ) {
        onResult(false, false)
    }

    fun runBackgroundHeartbeat(context: Context, currentVersionCode: Int): String = "noop"

    fun probeInTargetAsync(currentVersionCode: Int) = Unit
}
