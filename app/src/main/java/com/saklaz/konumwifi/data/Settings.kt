package com.saklaz.konumwifi.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

/** Tüm ayarlar tek yerde, SharedPreferences içinde JSON olarak tutulur. */
class Settings(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("konum_wifi", Context.MODE_PRIVATE)

    var places: List<Place>
        get() {
            val raw = prefs.getString(KEY_PLACES, null) ?: return defaultPlaces()
            return try {
                val arr = JSONArray(raw)
                val list = (0 until arr.length()).map { Place.fromJson(arr.getJSONObject(it)) }
                // Varsayılan yerlerden eksik olan varsa ekle (eski sürümden yükseltme)
                list + defaultPlaces().filter { d -> list.none { it.id == d.id } }
            } catch (e: Exception) {
                defaultPlaces()
            }
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { arr.put(it.toJson()) }
            prefs.edit().putString(KEY_PLACES, arr.toString()).apply()
        }

    fun place(id: String): Place? = places.firstOrNull { it.id == id }

    fun updatePlace(place: Place) {
        places = places.map { if (it.id == place.id) place else it }
    }

    /** Mesajın gideceği kişinin telefon numarası, ülke koduyla, sadece rakam (ör. 905xxxxxxxxx). */
    var contactPhone: String
        get() = prefs.getString(KEY_PHONE, "") ?: ""
        set(v) = prefs.edit().putString(KEY_PHONE, v.filter { it.isDigit() }).apply()

    var contactName: String
        get() = prefs.getString(KEY_CONTACT_NAME, "") ?: ""
        set(v) = prefs.edit().putString(KEY_CONTACT_NAME, v).apply()

    /** Erişilebilirlik hizmeti açıksa Gönder'e kendisi bassın mı? */
    var autoSend: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SEND, true)
        set(v) = prefs.edit().putBoolean(KEY_AUTO_SEND, v).apply()

    /** Varış / çıkış mesajları yalnızca hafta içi (Pazartesi-Cuma) gönderilsin mi? */
    var weekdaysOnly: Boolean
        get() = prefs.getBoolean(KEY_WEEKDAYS_ONLY, false)
        set(v) = prefs.edit().putBoolean(KEY_WEEKDAYS_ONLY, v).apply()

    /** Uygulama genel olarak açık mı? */
    var active: Boolean
        get() = prefs.getBoolean(KEY_ACTIVE, true)
        set(v) = prefs.edit().putBoolean(KEY_ACTIVE, v).apply()

    /** Wi-Fi'yi değiştir */
    var controlWifi: Boolean
        get() = prefs.getBoolean(KEY_CONTROL_WIFI, true)
        set(v) = prefs.edit().putBoolean(KEY_CONTROL_WIFI, v).apply()

    /** Mobil veriyi değiştir (Shizuku gerekir) */
    var controlMobileData: Boolean
        get() = prefs.getBoolean(KEY_CONTROL_DATA, true)
        set(v) = prefs.edit().putBoolean(KEY_CONTROL_DATA, v).apply()

    // --- Anlık durum: hangi yerin içindeyiz (tekrar eden giriş/çıkışları elemek için) ---
    fun isInside(placeId: String): Boolean = prefs.getBoolean("inside_$placeId", false)
    fun setInside(placeId: String, inside: Boolean) =
        prefs.edit().putBoolean("inside_$placeId", inside).apply()

    fun insideAny(): Boolean = places.any { it.enabled && it.isSet && it.wifiMode && isInside(it.id) }

    // --- Aynı mesajın kısa sürede iki kez gitmesini önlemek için ---
    fun lastMessageTime(key: String): Long = prefs.getLong("lastmsg_$key", 0L)
    fun setLastMessageTime(key: String, t: Long) = prefs.edit().putLong("lastmsg_$key", t).apply()

    companion object {
        private const val KEY_PLACES = "places"
        private const val KEY_PHONE = "contact_phone"
        private const val KEY_CONTACT_NAME = "contact_name"
        private const val KEY_AUTO_SEND = "auto_send"
        private const val KEY_ACTIVE = "active"
        private const val KEY_WEEKDAYS_ONLY = "weekdays_only"
        private const val KEY_CONTROL_WIFI = "control_wifi"
        private const val KEY_CONTROL_DATA = "control_data"

        const val HOME = "home"
        const val WORK = "work"

        fun defaultPlaces() = listOf(
            Place(id = HOME, name = "Ev"),
            Place(id = WORK, name = "İş", arriveMessage = "İşe vardım", leaveMessage = "İşten çıktım"),
        )
    }
}
