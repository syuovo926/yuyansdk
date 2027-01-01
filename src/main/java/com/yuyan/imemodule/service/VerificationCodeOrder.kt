package com.yuyan.imemodule.service

class VerificationCodeOrder {
    private var newestReceivedAt = Long.MIN_VALUE

    fun accept(receivedAt: Long): Boolean {
        if (receivedAt <= newestReceivedAt) return false
        newestReceivedAt = receivedAt
        return true
    }

    companion object {
        fun canAutoFill(receivedAt: Long, liveNotification: Boolean, now: Long): Boolean =
            liveNotification && now - receivedAt in 0L..30000L
    }
}
