package com.saklaz.konumwifi.net

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Shizuku, normal bir uygulamanın yapamadığı mobil veri açma/kapama işini
 * "svc data enable/disable" komutuyla yapabilmemizi sağlar. Kurulumu isteğe bağlıdır.
 */
object ShizukuHelper {
    const val REQUEST_CODE = 4242

    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (e: Throwable) {
        false
    }

    fun hasPermission(): Boolean = try {
        isRunning() && !Shizuku.isPreV11() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (e: Throwable) {
        false
    }

    fun requestPermission() {
        try {
            if (isRunning() && !Shizuku.isPreV11()) Shizuku.requestPermission(REQUEST_CODE)
        } catch (_: Throwable) {
        }
    }

    /** Komutu Shizuku üzerinden (adb kabuğu yetkisiyle) çalıştırır. Başarılıysa true. */
    fun run(vararg command: String): Boolean {
        if (!hasPermission()) return false
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            )
            method.isAccessible = true
            val process = method.invoke(null, arrayOf(*command), null, null) as Process
            process.waitFor() == 0
        } catch (e: Throwable) {
            false
        }
    }
}
