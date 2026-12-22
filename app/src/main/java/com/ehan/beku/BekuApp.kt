package com.ehan.beku

import android.app.Application
import com.ehan.beku.data.AutoFreezeScheduler
import com.ehan.beku.data.SettingsStore
import com.ehan.beku.data.ShizukuController

class BekuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Register Shizuku binder / permission listeners once per process.
        ShizukuController.init(this)
        // Keep the daily auto-freeze job in sync with the saved setting. The
        // scheduler is idempotent, so calling it on every process start is safe.
        AutoFreezeScheduler.sync(this, SettingsStore(this).load().autoFreezeEnabled)
    }
}
