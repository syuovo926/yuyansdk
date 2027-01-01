package com.yuyan.imemodule.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpParserTest {
    @Test fun extractsOnlyOneCodeWithVerificationContext() {
        listOf(
            "验证码：246810",
            "246810为您本次登录的验证码",
            "本次随机密码为246810，请勿泄露",
            "验证码246810，手机号13800138000",
            "验证码246810，订单号135790",
        ).forEach { assertEquals(it, "246810", OtpParser.extract(it)) }
        assertEquals("2468", OtpParser.extract("【淘宝】验证码：2468，15分钟内有效。"))
    }

    @Test fun rejectsUnrelatedOrAmbiguousNumbers() {
        listOf(
            "订单号：246810",
            "246810",
            "验证码：246810，验证码：135790",
            "验证码：123456789",
            "验证码已发送，订单号135790",
            "验证码已发送至尾号1234",
        ).forEach { assertNull(it, OtpParser.extract(it)) }
    }

    @Test fun requiresAnExplicitVerificationFieldForAutomaticFill() {
        assertTrue(OtpParser.isVerificationField("请输入短信验证码", null))
        assertTrue(OtpParser.isVerificationField(null, "login_sms_code"))
        assertTrue(OtpParser.isVerificationField("One time password", null))
        assertFalse(OtpParser.isVerificationField("请输入金额", "amount"))
        assertFalse(OtpParser.isVerificationField(null, null))
        assertFalse(OtpParser.isVerificationField("Postal code", "postal_code"))

        assertTrue(OtpParser.isVerificationPageContext("验证码已发送到当前手机号"))
        assertTrue(OtpParser.isVerificationPageContext("请输入短信验证码"))
        assertTrue(OtpParser.isVerificationPageContext("A verification code has been sent"))
        assertFalse(OtpParser.isVerificationPageContext("请输入手机号并获取短信验证码"))
        assertTrue(OtpParser.isClearlyDifferentField("请输入手机号"))
        assertFalse(OtpParser.isClearlyDifferentField("aliuser_login_sms_code_view"))
    }
}
