package com.saklaz.konumwifi.net

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import com.saklaz.konumwifi.data.Settings

/** Wi-Fi ve mobil veriyi değiştirir. Arka plan iş parçacığından çağrılmalı (bekleme yapar). */
object NetworkController {

    /** Wi-Fi'ye bağlanmayı bu kadar bekleriz; bağlanmazsa mobil veriyi kapatmayız (internetsiz kalmamak için). */
    private const val WIFI_CONNECT_TIMEOUT_MS = 45_000L

    fun apply(context: Context, wifiMode: Boolean, settings: Settings = Settings(context)): String {
        val notes = mutableListOf<String>()
        if (wifiMode) {
            if (settings.controlWifi) notes += if (setWifi(context, true)) "Wi-Fi açıldı" else "Wi-Fi açılamadı"
            if (settings.controlMobileData) {
                if (!ShizukuHelper.hasPermission()) {
                    notes += "mobil veri olduğu gibi (Shizuku yok, Wi-Fi zaten öncelikli)"
                } else if (waitForWifi(context)) {
                    notes += if (ShizukuHelper.run("svc", "data", "disable")) "mobil veri kapandı" else "mobil veri kapatılamadı"
                } else {
                    notes += "Wi-Fi'ye bağlanılamadı, mobil veri açık bırakıldı"
                }
            }
        } else {
            if (settings.controlMobileData && ShizukuHelper.hasPermission()) {
                notes += if (ShizukuHelper.run("svc", "data", "enable")) "mobil veri açıldı" else "mobil veri açılamadı"
            }
            if (settings.controlWifi) notes += if (setWifi(context, false)) "Wi-Fi kapandı" else "Wi-Fi kapatılamadı"
        }
        return notes.joinToString(", ").ifEmpty { "değişiklik yok" }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun setWifi(context: Context, enable: Boolean): Boolean {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        if (wm.isWifiEnabled == enable) return true
        // targetSdk 28 olduğu için Android 10+ da bu çağrı çalışır
        val ok = try { wm.setWifiEnabled(enable) } catch (e: Exception) { false }
        if (ok) return true
        // Yedek yol: Shizuku varsa kabuk komutuyla
        return ShizukuHelper.run("svc", "wifi", if (enable) "enable" else "disable")
    }

    fun isWifiEnabled(context: Context): Boolean =
        (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled

    @SuppressLint("MissingPermission")
    fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.allNetworks.any { n ->
            cm.getNetworkCapabilities(n)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    private fun waitForWifi(context: Context): Boolean {
        val end = System.currentTimeMillis() + WIFI_CONNECT_TIMEOUT_MS
        while (System.currentTimeMillis() < end) {
            if (isWifiConnected(context)) return true
            Thread.sleep(1500)
        }
        return isWifiConnected(context)
    }
}
