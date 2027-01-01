package com.yuyan.imemodule.service

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.yuyan.imemodule.prefs.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object QuickSuggestions {
    enum class Kind { Code, Clipboard }

    data class Item(
        val id: Long,
        val kind: Kind,
        val text: String,
        val expiresAt: Long,
        val fromNotification: Boolean = false,
        val copiedAt: Long = 0L,
        val receivedAt: Long = 0L,
        val allowAutoFill: Boolean = false,
    )

    private val handler = Handler(Looper.getMainLooper())
    private val mutableItems = MutableStateFlow<List<Item>>(emptyList())
    val items = mutableItems.asStateFlow()
    private var code: Item? = null
    private var clipboard: Item? = null
    private var dismissedClipboard: Item? = null
    private var sequence = 0L
    private val consumedCodes = mutableMapOf<String, Long>()
    private val notificationOrder = VerificationCodeOrder()
    private val expire = Runnable { publish() }

    fun offerCode(text: String, postedAt: Long, fromNotification: Boolean = true, allowAutoFill: Boolean = fromNotification) {
        val age = System.currentTimeMillis() - postedAt
        if (age < -5000 || age >= 300000) return
        val now = SystemClock.elapsedRealtime()
        if (fromNotification && !notificationOrder.accept(postedAt)) return
        if (!fromNotification && code?.let { it.fromNotification && it.expiresAt > now } == true) return
        if ((consumedCodes[codeKey(text, postedAt, fromNotification)] ?: 0L) > now) return
        if (code?.let { it.text == text && it.receivedAt == postedAt && it.fromNotification == fromNotification && it.expiresAt > now } == true) return
        code = Item(++sequence, Kind.Code, text, now + 300000 - age.coerceAtLeast(0), fromNotification,
            receivedAt = postedAt, allowAutoFill = allowAutoFill)
        publish()
    }

    fun offerClipboard(text: String, copiedAt: Long = System.currentTimeMillis()) {
        val timeout = AppPrefs.getInstance().clipboard.clipboardItemTimeout.getValue() * 1000L
        val age = System.currentTimeMillis() - copiedAt
        if (text.isBlank() || age < -5000 || age >= timeout) return
        val dismissed = dismissedClipboard
        if (dismissed?.text == text && copiedAt <= dismissed.copiedAt && dismissed.expiresAt > SystemClock.elapsedRealtime()) return
        val expiry = SystemClock.elapsedRealtime() + timeout - age.coerceAtLeast(0)
        if (clipboard?.text != text || clipboard!!.copiedAt < copiedAt || clipboard!!.expiresAt <= SystemClock.elapsedRealtime()) {
            clipboard = Item(++sequence, Kind.Clipboard, text.take(20000), expiry, copiedAt = copiedAt)
        }
        OtpParser.extract(text)?.let { offerCode(it, copiedAt, fromNotification = false) }
        publish()
    }

    fun isCurrent(item: Item): Boolean = items.value.any { it.id == item.id } && item.expiresAt > SystemClock.elapsedRealtime()

    fun consume(item: Item) {
        if (!isCurrent(item)) return
        when (item.kind) {
            Kind.Code -> {
                consumedCodes[codeKey(item.text, item.receivedAt, item.fromNotification)] = item.expiresAt
                code = null
            }
            Kind.Clipboard -> {
                dismissedClipboard = item
                clipboard = null
                AppPrefs.getInstance().internal.clipboardUpdateTime.setValue(0L)
            }
        }
        publish()
    }

    fun dismiss() {
        code?.let { consumedCodes[codeKey(it.text, it.receivedAt, it.fromNotification)] = it.expiresAt }
        code = null
        dismissedClipboard = clipboard
        clipboard = null
        AppPrefs.getInstance().internal.clipboardUpdateTime.setValue(0L)
        publish()
    }

    private fun codeKey(text: String, receivedAt: Long, fromNotification: Boolean) = "$fromNotification:$receivedAt:$text"

    private fun publish() {
        val now = SystemClock.elapsedRealtime()
        code = code?.takeIf { it.expiresAt > now }
        clipboard = clipboard?.takeIf { it.expiresAt > now }
        dismissedClipboard = dismissedClipboard?.takeIf { it.expiresAt > now }
        consumedCodes.entries.removeAll { it.value <= now }
        mutableItems.value = listOfNotNull(code, clipboard)
        handler.removeCallbacks(expire)
        val next = (mutableItems.value.map { it.expiresAt } + consumedCodes.values + listOfNotNull(dismissedClipboard?.expiresAt)).minOrNull()
        if (next != null) handler.postDelayed(expire, (next - now).coerceAtLeast(1))
    }
}
