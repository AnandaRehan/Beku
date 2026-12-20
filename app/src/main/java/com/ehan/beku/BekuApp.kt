package com.ehan.beku

import android.app.Application
import com.ehan.beku.data.ShizukuController

class BekuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Register Shizuku binder / permission listeners once per process.
        ShizukuController.init(this)
    }
}
