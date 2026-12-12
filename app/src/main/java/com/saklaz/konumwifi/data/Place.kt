package com.saklaz.konumwifi.data

import org.json.JSONObject

/**
 * Takip edilen bir yer (ev, iş, ileride başka yerler).
 * Yeni bir yer eklemek için [Settings.places] listesine yeni bir [Place] eklemek yeterli.
 */
data class Place(
    val id: String,              // "home", "work" ...
    val name: String,            // ekranda görünen ad
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radiusMeters: Float = 150f,
    val enabled: Boolean = true,
    /** Bu yerdeyken Wi-Fi açılsın, mobil veri kapansın mı? */
    val wifiMode: Boolean = true,
    /** Yere varınca gönderilecek WhatsApp mesajı (boşsa gönderilmez). */
    val arriveMessage: String = "",
    /** Yerden çıkınca gönderilecek WhatsApp mesajı (boşsa gönderilmez). */
    val leaveMessage: String = "",
) {
    val isSet: Boolean get() = latitude != 0.0 || longitude != 0.0

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("lat", latitude)
        .put("lng", longitude)
        .put("radius", radiusMeters.toDouble())
        .put("enabled", enabled)
        .put("wifiMode", wifiMode)
        .put("arriveMessage", arriveMessage)
        .put("leaveMessage", leaveMessage)

    companion object {
        fun fromJson(o: JSONObject) = Place(
            id = o.getString("id"),
            name = o.optString("name", o.getString("id")),
            latitude = o.optDouble("lat", 0.0),
            longitude = o.optDouble("lng", 0.0),
            radiusMeters = o.optDouble("radius", 150.0).toFloat(),
            enabled = o.optBoolean("enabled", true),
            wifiMode = o.optBoolean("wifiMode", true),
            arriveMessage = o.optString("arriveMessage", ""),
            leaveMessage = o.optString("leaveMessage", ""),
        )
    }
}
