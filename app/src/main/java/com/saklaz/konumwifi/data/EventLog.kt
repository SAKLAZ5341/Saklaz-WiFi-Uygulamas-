package com.saklaz.konumwifi.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Son olayların kısa kaydı; uygulamada "Son olaylar" bölümünde görünür. */
object EventLog {
    private const val PREFS = "konum_wifi_log"
    private const val KEY = "log"
    private const val MAX_LINES = 60

    @Synchronized
    fun add(context: Context, message: String) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val time = SimpleDateFormat("dd.MM HH:mm:ss", Locale("tr")).format(Date())
        val lines = (listOf("$time  $message") + (p.getString(KEY, "") ?: "").lines())
            .filter { it.isNotBlank() }
            .take(MAX_LINES)
        p.edit().putString(KEY, lines.joinToString("\n")).apply()
    }

    fun read(context: Context): String =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""

    fun clear(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
}
