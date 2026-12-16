/*
 * Opusetta - An Xposed/LSPosed module for Android region & device integrity.
 * Copyright (C) 2026 ShintoKosei
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.shintokosei.opusetta.model

import android.os.Process

/**
 * Guards module initialization against Android isolated sandbox processes
 * (`android:isolatedProcess="true"`, e.g. WebView / Chromium / PDF renderers).
 */
object ProcessGuard {
    private const val PER_USER_RANGE = 100_000
    private const val FIRST_ISOLATED_APP_ID = 90_000
    private const val LAST_ISOLATED_APP_ID = 99_999

    fun isIsolatedUid(uid: Int): Boolean {
        if (uid < 0) return false
        val appId = uid % PER_USER_RANGE
        return appId in FIRST_ISOLATED_APP_ID..LAST_ISOLATED_APP_ID
    }

    fun isIsolatedProcess(
        platformIsolated: () -> Boolean = { Process.isIsolated() },
        uidProvider: () -> Int = { Process.myUid() },
    ): Boolean {
        val byApi = try {
            platformIsolated()
        } catch (_: Throwable) {
            false
        }
        if (byApi) return true
        val uid = try {
            uidProvider()
        } catch (_: Throwable) {
            return false
        }
        return isIsolatedUid(uid)
    }
}
