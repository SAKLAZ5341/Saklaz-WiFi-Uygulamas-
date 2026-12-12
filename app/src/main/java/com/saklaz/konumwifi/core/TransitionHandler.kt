package com.saklaz.konumwifi.core

import android.content.Context
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.data.Settings
import com.saklaz.konumwifi.net.NetworkController
import com.saklaz.konumwifi.whatsapp.WhatsAppSender

/**
 * Bir yere giriş / çıkış olduğunda ne yapılacağına karar veren tek yer.
 * Yeni bir davranış (ör. sessize alma, Bluetooth) eklemek isterseniz buraya eklenir.
 */
object TransitionHandler {

    /** Aynı mesaj bu süre içinde ikinci kez gönderilmez (konum sıçramalarına karşı). */
    private const val MESSAGE_COOLDOWN_MS = 15 * 60 * 1000L

    fun handle(context: Context, placeId: String, entering: Boolean) {
        val settings = Settings(context)
        if (!settings.active) return
        val place = settings.place(placeId) ?: return

        val wasInside = settings.isInside(placeId)
        if (wasInside == entering) {
            // Zaten bu durumdayız (ör. takip ilk kurulduğunda gelen "giriş"). Sadece ağı doğrula.
            applyNetworkMode(context, settings, reason = null)
            return
        }
        settings.setInside(placeId, entering)
        EventLog.add(context, if (entering) "${place.name}: varıldı" else "${place.name}: çıkıldı")

        applyNetworkMode(context, settings, reason = place.name)

        val message = if (entering) place.arriveMessage else place.leaveMessage
        if (message.isNotBlank() && settings.weekdaysOnly && isWeekend()) {
            EventLog.add(context, "Hafta sonu olduğu için mesaj gönderilmedi")
        } else if (message.isNotBlank()) {
            val key = "${place.id}_${if (entering) "in" else "out"}"
            val now = System.currentTimeMillis()
            if (now - settings.lastMessageTime(key) > MESSAGE_COOLDOWN_MS) {
                settings.setLastMessageTime(key, now)
                WhatsAppSender.send(context, message)
            } else {
                EventLog.add(context, "Mesaj az önce gönderildiği için tekrar gönderilmedi")
            }
        }
    }

    private fun isWeekend(): Boolean {
        val day = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)
        return day == java.util.Calendar.SATURDAY || day == java.util.Calendar.SUNDAY
    }

    /** Herhangi bir Wi-Fi yerinin içindeysek Wi-Fi modu, değilsek mobil veri modu. */
    fun applyNetworkMode(context: Context, settings: Settings = Settings(context), reason: String?) {
        val wifiMode = settings.insideAny()
        val result = NetworkController.apply(context, wifiMode, settings)
        if (reason != null) {
            EventLog.add(context, (if (wifiMode) "Wi-Fi modu" else "Mobil veri modu") + " → $result")
        }
    }
}
