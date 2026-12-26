package com.ravlal.monkeypop

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker

class MonkeyPopApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AnalyticsTracker.initialize(this)
        if (getString(R.string.game_services_project_id).isNotBlank()) {
            PlayGamesSdk.initialize(this)
        }
    }
}
