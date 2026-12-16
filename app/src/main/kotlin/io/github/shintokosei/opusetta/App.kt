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

package io.github.shintokosei.opusetta

import android.app.Application
import android.content.Context
import android.util.Log
import io.github.shintokosei.opusetta.data.ConfigRepository
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.data.MapTileLoader
import io.github.shintokosei.opusetta.hook.ConfigSyncBridge

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        ConfigRepository.init(this)
        HookStatus.init(this)
        MapTileLoader.init(this)
        ConfigSyncBridge.migrateOnStartup(this)
        Log.i("Opusetta", "App initialized (pkg=$packageName)")
    }

    companion object {
        @Volatile
        var appContext: Context? = null
            private set
    }
}
