package com.saklaz.konumwifi

import android.app.Application
import com.saklaz.konumwifi.notify.Notifier

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
    }
}
