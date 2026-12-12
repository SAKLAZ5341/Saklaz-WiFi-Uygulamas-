package com.saklaz.konumwifi.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.saklaz.konumwifi.MainActivity
import com.saklaz.konumwifi.R

object Notifier {
    private const val CH_MESSAGE = "message"
    private const val CH_INFO = "info"
    const val ID_MESSAGE = 10
    private const val ID_INFO = 11

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_MESSAGE, "WhatsApp mesajları", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Gönderilmeyi bekleyen çıktım / vardım mesajları"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_INFO, "Bilgi", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Gönderilen mesajlar ve durum bilgileri"
            }
        )
    }

    private fun immutable(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)

    fun showMessagePending(context: Context, who: String, text: String, chatIntent: Intent, queued: Boolean) {
        val open = PendingIntent.getActivity(context, 20, chatIntent, immutable())
        val cancel = PendingIntent.getBroadcast(
            context, 21,
            Intent(context, NotificationActionReceiver::class.java).setAction(NotificationActionReceiver.ACTION_CANCEL),
            immutable()
        )
        val body = if (queued) "\"$text\" kilidi açınca kendiliğinden gidecek. Şimdi göndermek için dokunun."
        else "\"$text\" göndermek için dokunun."
        val n = NotificationCompat.Builder(context, CH_MESSAGE)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle("$who'ya mesaj")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Gönderme", cancel)
            .build()
        notify(context, ID_MESSAGE, n)
    }

    fun showInfo(context: Context, title: String, text: String) {
        val open = PendingIntent.getActivity(
            context, 22, Intent(context, MainActivity::class.java), immutable()
        )
        val n = NotificationCompat.Builder(context, CH_INFO)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        notify(context, ID_INFO, n)
    }

    fun cancelMessage(context: Context) = NotificationManagerCompat.from(context).cancel(ID_MESSAGE)

    private fun notify(context: Context, id: Int, n: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
            // Bildirim izni yok
        }
    }
}
