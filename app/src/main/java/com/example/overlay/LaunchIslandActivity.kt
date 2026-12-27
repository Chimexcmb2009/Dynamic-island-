package com.example.overlay

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import com.example.MainActivity
import com.example.data.IslandPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Translucent exported Activity designed specifically for Activity Launcher tools
 * and home-screen shortcuts. Launches Aura Island immediately so it sticks to
 * the front camera cutout area.
 */
class LaunchIslandActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
            finish()
            return
        }

        val repo = IslandPreferencesRepository(applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            repo.update { it.copy(isOverlayEnabled = true) }
        }

        IslandOverlayService.start(applicationContext)
        IslandOverlayService.triggerFaceId(applicationContext)
        finish()
    }
}
