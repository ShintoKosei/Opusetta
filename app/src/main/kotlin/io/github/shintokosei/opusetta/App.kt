package io.github.shintokosei.opusetta

import android.app.Application
import android.util.Log
import io.github.shintokosei.opusetta.data.ConfigRepository
import io.github.shintokosei.opusetta.data.HookStatus
import io.github.shintokosei.opusetta.data.MapTileLoader

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        ConfigRepository.init(this)
        HookStatus.init(this)
        MapTileLoader.init(this)
        Log.i("Opusetta", "App initialized (pkg=$packageName)")
    }
}
