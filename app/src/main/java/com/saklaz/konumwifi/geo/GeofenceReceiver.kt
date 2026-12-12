package com.saklaz.konumwifi.geo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import com.saklaz.konumwifi.core.TransitionHandler
import com.saklaz.konumwifi.data.EventLog

/** Google Play Hizmetleri bir sınıra girildiğinde veya çıkıldığında burayı çağırır. */
class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            EventLog.add(context, "Konum hatası: " + GeofenceStatusCodes.getStatusCodeString(event.errorCode))
            return
        }
        val entering = when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> true
            Geofence.GEOFENCE_TRANSITION_EXIT -> false
            else -> return
        }
        val ids = event.triggeringGeofences?.map { it.requestId } ?: return
        val pending = goAsync()
        Thread {
            try {
                ids.forEach { TransitionHandler.handle(context.applicationContext, it, entering) }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
