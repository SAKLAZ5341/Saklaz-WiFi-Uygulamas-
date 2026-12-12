package com.saklaz.konumwifi.whatsapp

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.data.Settings
import com.saklaz.konumwifi.notify.Notifier
import java.net.URLEncoder

/**
 * WhatsApp mesajı gönderir.
 * - Erişilebilirlik hizmeti açıksa ve ekran kilidi açıksa: sohbeti açar, Gönder'e kendisi basar.
 * - Ekran kilitliyse: mesajı bekletir, kilit açılınca kendisi gönderir; ayrıca bildirim gösterir.
 * - Hizmet kapalıysa: tek dokunuşla gönderilecek bir bildirim gösterir.
 */
object WhatsAppSender {

    private val PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun installedPackage(context: Context): String? = PACKAGES.firstOrNull {
        try {
            context.packageManager.getPackageInfo(it, 0); true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun chatIntent(context: Context, phone: String, text: String): Intent {
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$phone&text=" + URLEncoder.encode(text, "UTF-8"))
        return Intent(Intent.ACTION_VIEW, uri).apply {
            installedPackage(context)?.let { setPackage(it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, SendAccessibilityService::class.java).flattenToString()
        val enabled = AndroidSettings.Secure.getString(
            context.contentResolver, AndroidSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun isUnlockedAndOn(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return pm.isInteractive && !km.isKeyguardLocked
    }

    fun send(context: Context, text: String) {
        val settings = Settings(context)
        val phone = settings.contactPhone
        val who = settings.contactName.ifBlank { "Kişi" }
        if (phone.isBlank()) {
            EventLog.add(context, "Mesaj gönderilemedi: telefon numarası girilmemiş")
            Notifier.showInfo(context, "WhatsApp mesajı gönderilemedi", "Uygulamada mesajın gideceği numarayı girin.")
            return
        }
        if (installedPackage(context) == null) {
            EventLog.add(context, "Mesaj gönderilemedi: WhatsApp yüklü değil")
            return
        }

        val auto = settings.autoSend && isAccessibilityEnabled(context)
        if (auto) {
            PendingMessage.set(context, phone, text)
            if (isUnlockedAndOn(context) && SendAccessibilityService.openPendingNow(context)) {
                EventLog.add(context, "$who'ya \"$text\" otomatik gönderiliyor")
                return
            }
            EventLog.add(context, "Ekran kilitli: \"$text\" kilit açılınca gönderilecek")
            Notifier.showMessagePending(context, who, text, chatIntent(context, phone, text), queued = true)
        } else {
            EventLog.add(context, "\"$text\" için gönder bildirimi gösterildi")
            Notifier.showMessagePending(context, who, text, chatIntent(context, phone, text), queued = false)
        }
    }
}
