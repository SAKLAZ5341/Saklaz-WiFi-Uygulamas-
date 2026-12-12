package com.saklaz.konumwifi.whatsapp

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.data.Settings
import com.saklaz.konumwifi.notify.Notifier

/**
 * Yalnızca WhatsApp ekranlarını dinler. Bekleyen mesaj varsa ve sohbet kutusundaki yazı
 * tam olarak bizim mesajımızsa Gönder'e basar. Başka bir sohbette yazdığınız bir şeye asla dokunmaz.
 */
class SendAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var autoOpenedAt = 0L

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT && PendingMessage.get(this@SendAccessibilityService) != null) {
                handler.postDelayed({ openPending() }, 1200)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT))
        EventLog.add(this, "Otomatik gönderme hizmeti hazır")
    }

    override fun onDestroy() {
        instance = null
        try { unregisterReceiver(unlockReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onInterrupt() {}

    /** Bekleyen mesajın sohbetini açar. */
    fun openPending(): Boolean {
        val item = PendingMessage.get(this) ?: return false
        if (!WhatsAppSender.isUnlockedAndOn(this)) return false
        return try {
            autoOpenedAt = System.currentTimeMillis()
            startActivity(WhatsAppSender.chatIntent(this, item.phone, item.text))
            true
        } catch (e: Exception) {
            EventLog.add(this, "WhatsApp açılamadı: ${e.message}")
            false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val item = PendingMessage.get(this) ?: return
        val pkg = event?.packageName?.toString() ?: return
        if (!pkg.startsWith("com.whatsapp")) return
        val root = rootInActiveWindow ?: return

        val entry = root.findAccessibilityNodeInfosByViewId("$pkg:id/entry").firstOrNull()
        val entryText = entry?.text?.toString()?.trim() ?: return
        if (entryText != item.text.trim()) return   // başka bir yazı varsa dokunma

        val sendButton = findSendButton(root, pkg) ?: return
        if (sendButton.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            PendingMessage.clear(this)
            Notifier.cancelMessage(this)
            val who = Settings(this).contactName.ifBlank { "Kişi" }
            EventLog.add(this, "$who'ya gönderildi: \"${item.text}\"")
            Notifier.showInfo(this, "WhatsApp mesajı gönderildi", "$who: ${item.text}")
            // Biz açtıysak, önceki ekrana geri dön
            if (System.currentTimeMillis() - autoOpenedAt < 60_000) {
                handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, 900)
                autoOpenedAt = 0L
            }
        }
    }

    private fun findSendButton(root: AccessibilityNodeInfo, pkg: String): AccessibilityNodeInfo? {
        root.findAccessibilityNodeInfosByViewId("$pkg:id/send").firstOrNull()?.let { return it }
        for (label in listOf("Gönder", "Send")) {
            root.findAccessibilityNodeInfosByText(label)
                .firstOrNull { it.isClickable && it.contentDescription?.toString() == label }
                ?.let { return it }
        }
        return null
    }

    companion object {
        @Volatile
        private var instance: SendAccessibilityService? = null

        fun openPendingNow(context: Context): Boolean {
            val s = instance ?: return false
            if (Looper.myLooper() == Looper.getMainLooper()) return s.openPending()
            var result = false
            val latch = java.util.concurrent.CountDownLatch(1)
            Handler(Looper.getMainLooper()).post {
                result = s.openPending()
                latch.countDown()
            }
            latch.await(3, java.util.concurrent.TimeUnit.SECONDS)
            return result
        }
    }
}
