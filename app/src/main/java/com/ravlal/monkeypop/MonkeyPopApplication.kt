package com.ravlal.monkeypop

import android.app.Application
import android.os.StrictMode
import com.google.android.gms.games.PlayGamesSdk
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.diagnostics.CrashReporter

class MonkeyPopApplication : Application() {
    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build()
            )
        }
        super.onCreate()
        AnalyticsTracker.initialize(this)
        CrashReporter.initialize()
        if (getString(R.string.game_services_project_id).isNotBlank()) {
            PlayGamesSdk.initialize(this)
        }
    }
}
