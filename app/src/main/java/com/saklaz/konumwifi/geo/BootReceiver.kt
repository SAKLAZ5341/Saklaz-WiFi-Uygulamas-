package com.saklaz.konumwifi.geo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.saklaz.konumwifi.data.EventLog

/** Telefon yeniden başlayınca veya uygulama güncellenince sınırlar silinir; yeniden kurar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            EventLog.add(context, "Yeniden başlatma sonrası takip kuruluyor")
            GeofenceHelper.registerAll(context)
        }
    }
}
