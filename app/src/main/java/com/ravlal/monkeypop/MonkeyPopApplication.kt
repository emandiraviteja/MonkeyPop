package com.ravlal.monkeypop

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk

class MonkeyPopApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (getString(R.string.game_services_project_id).isNotBlank()) {
            PlayGamesSdk.initialize(this)
        }
    }
}
