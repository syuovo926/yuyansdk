package com.yuyan.imemodule.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.yuyan.imemodule.prefs.AppPrefs

class VerificationNotificationService : NotificationListenerService() {
    companion object {
        fun requestConnection(context: Context) {
            if (context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)) {
                try {
                    requestRebind(ComponentName(context, VerificationNotificationService::class.java))
                } catch (_: SecurityException) {
                }
            }
        }
    }
    override fun onListenerConnected() {
        activeNotifications?.mapNotNull(::readCode)?.maxByOrNull { it.receivedAt }?.let {
            QuickSuggestions.offerCode(it.text, it.receivedAt, allowAutoFill = false)
        }
    }

    override fun onNotificationPosted(event: StatusBarNotification) {
        readCode(event)?.let { QuickSuggestions.offerCode(it.text, it.receivedAt) }
    }

    private data class ReceivedCode(val text: String, val receivedAt: Long)

    private fun readCode(event: StatusBarNotification): ReceivedCode? {
        if (!AppPrefs.getInstance().clipboard.notificationSuggestions.getValue()) return null
        if (event.packageName !in setOf("com.android.mms", "com.android.mms.service", "com.google.android.apps.messaging", "com.samsung.android.messaging")) return null
        val notification = event.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val latestMessage = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
            ?.messages?.maxByOrNull { it.timestamp }
        val receivedAt = latestMessage?.timestamp?.takeIf { it > 0 }
            ?: notification.`when`.takeIf { it > 0 }
            ?: event.postTime
        val age = System.currentTimeMillis() - receivedAt
        if (age < -5000 || age >= 300000) return null
        val extras = notification.extras ?: return null
        val message = latestMessage?.text
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
            ?: return null
        return OtpParser.extract(message.toString())?.let { ReceivedCode(it, receivedAt) }
    }
}
