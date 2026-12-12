package com.saklaz.konumwifi.geo

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.data.Settings

/** Kayıtlı yerler için Google Play Hizmetleri coğrafi sınırlarını (geofence) kurar. */
object GeofenceHelper {

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GeofenceReceiver::class.java)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags = flags or PendingIntent.FLAG_MUTABLE
        return PendingIntent.getBroadcast(context, 1001, intent, flags)
    }

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasBackgroundPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Tüm sınırları silip ayarlara göre yeniden kurar. */
    @SuppressLint("MissingPermission")
    fun registerAll(context: Context, onDone: ((Boolean, String) -> Unit)? = null) {
        val app = context.applicationContext
        val settings = Settings(app)
        val client = LocationServices.getGeofencingClient(app)
        val pi = pendingIntent(app)

        client.removeGeofences(pi).addOnCompleteListener {
            if (!settings.active) {
                EventLog.add(app, "Takip kapalı, sınırlar kaldırıldı")
                onDone?.invoke(true, "Takip kapalı")
                return@addOnCompleteListener
            }
            if (!hasLocationPermission(app)) {
                EventLog.add(app, "Konum izni yok, sınırlar kurulamadı")
                onDone?.invoke(false, "Konum izni yok")
                return@addOnCompleteListener
            }
            val fences = settings.places.filter { it.enabled && it.isSet }.map { p ->
                Geofence.Builder()
                    .setRequestId(p.id)
                    .setCircularRegion(p.latitude, p.longitude, p.radiusMeters)
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                    .setNotificationResponsiveness(30_000)
                    .build()
            }
            if (fences.isEmpty()) {
                onDone?.invoke(true, "Kayıtlı yer yok")
                return@addOnCompleteListener
            }
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(fences)
                .build()
            client.addGeofences(request, pi)
                .addOnSuccessListener {
                    EventLog.add(app, "Takip başladı: " + fences.joinToString { f -> settings.place(f.requestId)?.name ?: f.requestId })
                    onDone?.invoke(true, "Takip başladı")
                }
                .addOnFailureListener { e ->
                    EventLog.add(app, "Sınır kurulamadı: ${e.message}")
                    onDone?.invoke(false, "Sınır kurulamadı: ${e.message}")
                }
        }
    }
}
