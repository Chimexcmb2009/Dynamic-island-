package com.example.overlay

import android.app.Activity
import android.os.Bundle
import com.example.data.IslandPreferencesRepository
import kotlinx.coroutines.runBlocking

/**
 * Translucent exported Activity allowing Activity Launcher or automation shortcuts
 * to stop the persistent Dynamic Island cleanly without opening the Settings UI.
 */
class StopIslandActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runBlocking {
            IslandPreferencesRepository(applicationContext).update {
                it.copy(isOverlayEnabled = false)
            }
        }
        if (IslandStateBridge.isServiceRunning.value) {
            IslandOverlayService.stop(applicationContext)
        }
        finish()
    }
}
