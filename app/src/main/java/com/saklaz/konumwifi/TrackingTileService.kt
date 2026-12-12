package com.saklaz.konumwifi

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.data.Settings
import com.saklaz.konumwifi.geo.GeofenceHelper

/**
 * Bildirim panelindeki "Konum Wi-Fi" hızlı ayar kutucuğu.
 * Dokununca takip açılır ya da kapanır (ör. tatildeyken mesaj gitmesin).
 */
class TrackingTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val settings = Settings(this)
        settings.active = !settings.active
        EventLog.add(this, if (settings.active) "Takip hızlı ayardan açıldı" else "Takip hızlı ayardan kapatıldı")
        GeofenceHelper.registerAll(this)
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        val active = Settings(this).active
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Konum Wi-Fi"
        if (android.os.Build.VERSION.SDK_INT >= 29) tile.subtitle = if (active) "Takip açık" else "Takip kapalı"
        tile.updateTile()
    }
}
