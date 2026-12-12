package com.saklaz.konumwifi.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.saklaz.konumwifi.data.EventLog
import com.saklaz.konumwifi.whatsapp.PendingMessage

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CANCEL) {
            PendingMessage.clear(context)
            Notifier.cancelMessage(context)
            EventLog.add(context, "Bekleyen mesaj iptal edildi")
        }
    }

    companion object {
        const val ACTION_CANCEL = "com.saklaz.konumwifi.CANCEL_MESSAGE"
    }
}
