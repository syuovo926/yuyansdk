package com.yuyan.imemodule.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationCodeOrderTest {
    @Test fun oldNotificationCannotReplaceTheLatestCode() {
        val order = VerificationCodeOrder()
        assertTrue(order.accept(2000))
        assertFalse(order.accept(1000))
        assertFalse(order.accept(2000))
        assertTrue(order.accept(3000))
    }

    @Test fun notificationReplayCannotReviveAnOlderCodeAfterTheLatestWasUsed() {
        val order = VerificationCodeOrder()
        assertTrue(order.accept(1000))
        assertTrue(order.accept(2000))
        assertFalse(order.accept(1000))
        assertFalse(order.accept(2000))
        assertTrue(order.accept(3000))
    }

    @Test fun reconnectHistoryNeverAutomaticallyFillsEvenWhenRecent() {
        assertFalse(VerificationCodeOrder.canAutoFill(1000, false, 2000))
        assertTrue(VerificationCodeOrder.canAutoFill(1000, true, 2000))
        assertTrue(VerificationCodeOrder.canAutoFill(1000, true, 31000))
        assertFalse(VerificationCodeOrder.canAutoFill(1000, true, 31001))
        assertFalse(VerificationCodeOrder.canAutoFill(3000, true, 2000))
    }
}
