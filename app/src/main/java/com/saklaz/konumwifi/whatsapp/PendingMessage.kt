package com.saklaz.konumwifi.whatsapp

import android.content.Context

/** Gönderilmeyi bekleyen tek WhatsApp mesajı (en yenisi eskisinin yerine geçer). */
object PendingMessage {
    private const val PREFS = "konum_wifi_pending"
    /** Bundan eski mesajlar artık anlamsız sayılır ve gönderilmez. */
    const val MAX_AGE_MS = 2 * 60 * 60 * 1000L

    data class Item(val phone: String, val text: String, val createdAt: Long)

    fun set(context: Context, phone: String, text: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("phone", phone)
            .putString("text", text)
            .putLong("createdAt", System.currentTimeMillis())
            .apply()
    }

    fun get(context: Context): Item? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val text = p.getString("text", null) ?: return null
        val phone = p.getString("phone", null) ?: return null
        val created = p.getLong("createdAt", 0L)
        if (System.currentTimeMillis() - created > MAX_AGE_MS) {
            clear(context)
            return null
        }
        return Item(phone, text, created)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
