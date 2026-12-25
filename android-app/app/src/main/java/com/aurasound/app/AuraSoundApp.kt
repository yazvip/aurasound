package com.aurasound.app

import android.app.Application
import auracore.Auracore
import com.aurasound.app.data.NewPipeEngine

class AuraSoundApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            Auracore.initStorage(filesDir.absolutePath)
            Auracore.startLocalProxy()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            NewPipeEngine.init()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
