package com.talhaates.droprush

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk
import com.talhaates.droprush.services.GameReminders

class DropRushApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        GameReminders.ensureChannel(this)
        val configured = try {
            resources.getBoolean(R.bool.play_games_configured)
        } catch (_: Exception) {
            false
        }
        val appId = try {
            getString(R.string.play_games_app_id)
        } catch (_: Exception) {
            ""
        }
        if (configured && appId.isNotBlank() && appId != "000000000000") {
            try {
                PlayGamesSdk.initialize(this)
            } catch (_: Exception) {
                // Keep app launch safe even if Play Services is unavailable on device
            }
        }
    }
}
