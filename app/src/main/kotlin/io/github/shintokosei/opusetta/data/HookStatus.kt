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
import android.os.Bundle
import android.util.Log
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.HotReloadResult
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import io.github.shintokosei.opusetta.BuildConfig
import io.github.shintokosei.opusetta.model.ModuleConfig
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

data class RunningTargetInfo(
    val target: HookedTarget,
    val processName: String,
    val pid: Int,
    val state: HookedTarget.State,
    val loadedVersionCode: Long,
) {
    val packageName: String get() = processName.substringBefore(':')
    val isStale: Boolean
        get() = state == HookedTarget.State.STALE ||
            (loadedVersionCode > 0L && loadedVersionCode != BuildConfig.VERSION_CODE.toLong())
}

data class HookState(
    val serviceBound: Boolean = false,
    val settled: Boolean = false,
    val frameworkName: String = "-",
    val frameworkVersion: String = "-",
    val frameworkVersionCode: Long = 0L,
    val apiVersion: Int = 0,
    val scope: Set<String> = emptySet(),
    val runningTargets: List<RunningTargetInfo> = emptyList(),
    val reloadingPids: Set<Int> = emptySet(),
    val lastUpdatedAt: Long = 0L,
) {
    val isActive: Boolean get() = serviceBound
    val claudeInScope: Boolean get() = ModuleConfig.RECOMMENDED_PACKAGE in scope
    val duetInScope: Boolean get() = ModuleConfig.RECOMMENDED_DUET_PACKAGE in scope
    val runningPackages: Set<String>
        get() = runningTargets.map { it.packageName }.toSet()
    val staleTargets: List<RunningTargetInfo>
        get() = runningTargets.filter { it.isStale }
    val hasStaleTargets: Boolean get() = staleTargets.isNotEmpty()

    fun targetsFor(packageName: String): List<RunningTargetInfo> =
        runningTargets.filter { it.packageName == packageName }

    val frameworkDisplay: String
        get() {
            val brand = frameworkName.takeIf { it.isNotBlank() && it != "-" } ?: HookStatus.detectedFrameworkBrand
            val rawVer = frameworkVersion.trim()
            if (rawVer.isBlank() || rawVer == "-") {
                return if (frameworkVersionCode > 0L) "$brand build $frameworkVersionCode" else "-"
            }
            // Strip leading 'v'/'V' and any trailing commit hash after "(code)" (e.g. Vector "2.2 (3120) abc1234")
            val noPrefix = rawVer.trimStart('v', 'V').trim()
            val cleaned = Regex("^([^\\s]+(?:\\s+\\(\\d+\\))?)").find(noPrefix)?.groupValues?.get(1)?.trim() ?: noPrefix
            val codeToken = "($frameworkVersionCode)"
            return when {
                frameworkVersionCode > 0L && cleaned.contains(codeToken) -> "$brand v$cleaned"
                frameworkVersionCode > 0L -> "$brand v$cleaned ($frameworkVersionCode)"
                else -> "$brand v$cleaned"
            }
        }
}

object HookStatus {
    private const val TAG = "Opusetta"
    private const val LIVE_POLL_MS = 1000L

    @Volatile private var retainedService: XposedService? = null
    @Volatile private var lastKnownFrameworkName: String? = null
    @Volatile private var registered = false
    @Volatile private var appContext: Context? = null
    @Volatile private var foregroundActive = false

    val detectedFrameworkBrand: String
        get() {
            lastKnownFrameworkName?.takeIf { it.isNotBlank() && it != "-" }?.let { return it }
            val ctx = appContext ?: return "LSPosed"
            val pm = ctx.packageManager
            val hasVector = runCatching { pm.getPackageInfo("org.matrix.vector.manager", 0) }.isSuccess
            if (hasVector) {
                lastKnownFrameworkName = "Vector"
                return "Vector"
            }
            val hasLsp = runCatching { pm.getPackageInfo("org.lsposed.manager", 0) }.isSuccess
            if (hasLsp) {
                lastKnownFrameworkName = "LSPosed"
                return "LSPosed"
            }
            return "LSPosed"
        }

    private val scheduler = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "Opusetta-lsp-monitor").apply { isDaemon = true }
    }
    @Volatile private var pollFuture: ScheduledFuture<*>? = null

    private val _state = MutableStateFlow(HookState())
    val state: StateFlow<HookState> = _state.asStateFlow()

    fun currentService(): XposedService? = retainedService

    @Synchronized
    fun init(context: Context) {
        appContext = context.applicationContext
        if (registered) return
        registered = true
        try {
            XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
                override fun onServiceBind(svc: XposedService) {
                    handleBind(svc)
                }

                override fun onServiceDied(svc: XposedService) {
                    if (retainedService === svc) retainedService = null
                    _state.value = HookState(
                        serviceBound = false,
                        settled = true,
                        frameworkName = detectedFrameworkBrand,
                        lastUpdatedAt = System.currentTimeMillis(),
                    )
                    Log.w(TAG, "XposedService died, marked inactive")
                }
            })
            Log.i(TAG, "XposedServiceHelper listener registered")
        } catch (t: Throwable) {
            _state.value = _state.value.copy(settled = true)
            Log.e(TAG, "registerListener failed", t)
        }
    }

    @Synchronized
    fun setForegroundActive(active: Boolean) {
        foregroundActive = active
        if (active) {
            if (pollFuture == null || pollFuture?.isCancelled == true) {
                pollFuture = scheduler.scheduleWithFixedDelay(
                    { pollOnceSafe() },
                    0L,
                    LIVE_POLL_MS,
                    TimeUnit.MILLISECONDS,
                )
            }
        } else {
            pollFuture?.cancel(false)
            pollFuture = null
        }
    }

    private fun handleBind(svc: XposedService) {
        retainedService = svc
        val scopeList = runCatching { svc.scope.toSet() }.getOrDefault(emptySet())
        val targets = readRunningTargets(svc)
        val now = System.currentTimeMillis()
        _state.value = _state.value.copy(
            serviceBound = true,
            settled = true,
            scope = scopeList,
            runningTargets = targets,
            lastUpdatedAt = now,
        )
        Log.i(TAG, "XposedService bound: scope=$scopeList running=${targets.size}")

        scheduler.execute {
            val name = runCatching { svc.frameworkName }.getOrNull()?.takeIf { it.isNotBlank() } ?: detectedFrameworkBrand
            lastKnownFrameworkName = name
            val ver = runCatching { svc.frameworkVersion }.getOrDefault("-")
            val code = runCatching { svc.frameworkVersionCode }.getOrDefault(0L)
            val api = runCatching { svc.apiVersion }.getOrDefault(XposedService.API_102)
            _state.value = _state.value.copy(
                frameworkName = name,
                frameworkVersion = ver,
                frameworkVersionCode = code,
                apiVersion = api,
                lastUpdatedAt = System.currentTimeMillis(),
            )
            appContext?.let { ConfigRepository.syncToXposed(it) }
        }
    }

    fun refreshScopeAndTargets() {
        scheduler.execute { pollOnceSafe() }
    }

    private fun pollOnceSafe() {
        val svc = retainedService ?: return
        try {
            val scopeSet = svc.scope.toSet()
            val targets = readRunningTargets(svc)
            val name = runCatching { svc.frameworkName }.getOrNull()?.takeIf { it.isNotBlank() } ?: detectedFrameworkBrand
            lastKnownFrameworkName = name
            val ver = runCatching { svc.frameworkVersion }.getOrDefault(_state.value.frameworkVersion)
            val code = runCatching { svc.frameworkVersionCode }.getOrDefault(_state.value.frameworkVersionCode)
            val api = runCatching { svc.apiVersion }.getOrDefault(_state.value.apiVersion)
            val cur = _state.value
            val changed = !cur.serviceBound ||
                cur.scope != scopeSet ||
                cur.frameworkName != name ||
                cur.frameworkVersion != ver ||
                cur.frameworkVersionCode != code ||
                !sameTargets(cur.runningTargets, targets)
            if (changed) {
                _state.value = cur.copy(
                    serviceBound = true,
                    settled = true,
                    frameworkName = name,
                    frameworkVersion = ver,
                    frameworkVersionCode = code,
                    apiVersion = api,
                    scope = scopeSet,
                    runningTargets = targets,
                    lastUpdatedAt = System.currentTimeMillis(),
                )
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Live monitor poll failed: ${t.javaClass.simpleName}: ${t.message}")
            // Retain `retainedService` so re-enabling the module in LSPosed/Vector recovers in <1s without restart.
            // Only `onServiceDied` clears `retainedService`.
            if (_state.value.serviceBound || !_state.value.settled) {
                _state.value = _state.value.copy(
                    serviceBound = false,
                    settled = true,
                    frameworkName = detectedFrameworkBrand,
                    lastUpdatedAt = System.currentTimeMillis(),
                )
            }
        }
    }

    private fun sameTargets(a: List<RunningTargetInfo>, b: List<RunningTargetInfo>): Boolean {
        if (a.size != b.size) return false
        for (i in a.indices) {
            val x = a[i]
            val y = b[i]
            if (x.pid != y.pid || x.processName != y.processName || x.state != y.state || x.loadedVersionCode != y.loadedVersionCode) {
                return false
            }
        }
        return true
    }

    fun hotReloadTarget(
        info: RunningTargetInfo,
        onResult: (HotReloadResult.Status, String?) -> Unit,
    ) {
        val svc = retainedService
        if (svc == null) {
            onResult(HotReloadResult.Status.FAILED, "Xposed service not connected")
            return
        }
        _state.value = _state.value.copy(reloadingPids = _state.value.reloadingPids + info.pid)
        scheduler.execute {
            appContext?.let { ConfigRepository.syncToXposed(it) }
            try {
                svc.hotReloadModule(
                    info.target,
                    Bundle(),
                    XposedService.HotReloadCallback { _, result ->
                        _state.value = _state.value.copy(reloadingPids = _state.value.reloadingPids - info.pid)
                        refreshScopeAndTargets()
                        onResult(result.status(), result.message())
                    },
                )
            } catch (t: Throwable) {
                _state.value = _state.value.copy(reloadingPids = _state.value.reloadingPids - info.pid)
                onResult(HotReloadResult.Status.FAILED, t.message ?: t.javaClass.simpleName)
            }
        }
    }

    fun hotReloadAllTargets(
        onComplete: (succeeded: Int, failed: Int, lastMessage: String?) -> Unit,
    ) {
        val targets = _state.value.runningTargets
        if (targets.isEmpty()) {
            onComplete(0, 0, null)
            return
        }
        var remaining = targets.size
        var okCount = 0
        var failCount = 0
        var lastMsg: String? = null
        val lock = Any()
        targets.forEach { info ->
            hotReloadTarget(info) { status, msg ->
                var doneNow = false
                var okSnap = 0
                var failSnap = 0
                var msgSnap: String? = null
                synchronized(lock) {
                    if (status == HotReloadResult.Status.SUCCEEDED) {
                        okCount++
                    } else {
                        failCount++
                        lastMsg = msg ?: status.name
                    }
                    remaining--
                    if (remaining == 0) {
                        doneNow = true
                        okSnap = okCount
                        failSnap = failCount
                        msgSnap = lastMsg
                    }
                }
                if (doneNow) onComplete(okSnap, failSnap, msgSnap)
            }
        }
    }

    fun requestScope(packageName: String, onResult: (Boolean, String?) -> Unit) =
        requestScopeList(listOf(packageName), onResult)

    fun requestScopeList(packageNames: List<String>, onResult: (Boolean, String?) -> Unit) {
        val svc = retainedService
        if (svc == null) {
            onResult(false, "Xposed service not connected")
            return
        }
        val targets = packageNames.filter { it.isNotBlank() }.distinct()
        if (targets.isEmpty()) {
            onResult(true, null)
            return
        }
        try {
            svc.requestScope(
                targets,
                object : XposedService.OnScopeEventListener {
                    override fun onScopeRequestApproved(approved: MutableList<String>) {
                        refreshScopeAndTargets()
                        onResult(true, null)
                    }

                    override fun onScopeRequestFailed(message: String) {
                        onResult(false, message)
                    }
                },
            )
        } catch (t: Throwable) {
            onResult(false, t.message ?: t.javaClass.simpleName)
        }
    }

    fun removeScope(packageName: String, onResult: (Boolean, String?) -> Unit) {
        val svc = retainedService
        if (svc == null) {
            onResult(false, "Xposed service not connected")
            return
        }
        scheduler.execute {
            try {
                svc.removeScope(listOf(packageName))
                refreshScopeAndTargets()
                onResult(true, null)
            } catch (t: Throwable) {
                onResult(false, t.message ?: t.javaClass.simpleName)
            }
        }
    }

    private fun readRunningTargets(svc: XposedService): List<RunningTargetInfo> = runCatching {
        svc.runningTargets
            .map { target ->
                RunningTargetInfo(
                    target = target,
                    processName = target.processName,
                    pid = target.pid,
                    state = target.state,
                    loadedVersionCode = target.loadedVersionCode,
                )
            }
            .sortedWith(
                compareByDescending<RunningTargetInfo> { it.isStale }
                    .thenBy { it.processName },
            )
    }.getOrDefault(emptyList())
}
