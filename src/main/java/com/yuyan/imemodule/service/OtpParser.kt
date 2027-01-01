package com.yuyan.imemodule.service

object OtpParser {
    private val context = Regex("验证码|动态(?:随机)?码|随机码|动态密码|随机密码|短信密码|一次性密码|校验码|认证码|动态口令|otp|verification\\s*code", RegexOption.IGNORE_CASE)
    private val digits = Regex("(?<![0-9A-Za-z])[0-9]{4,8}(?![0-9A-Za-z])")
    private val excludedNumberPrefix = Regex("(?:订单号?|编号|尾号|手机号?|电话|帐?号|账户|卡号|金额|余额|有效期?|有效时间|倒计时|剩余)[^0-9]{0,4}$", RegexOption.IGNORE_CASE)
    private val durationSuffix = Regex("^\\s*(?:分钟|秒|小时|天|日|内|有效|过期)", RegexOption.IGNORE_CASE)
    private val fieldContext = Regex("验证码|动态码|随机码|动态密码|随机密码|校验码|短信密码|otp|verification|sms[_ -]?(?:code|password)|one[_ -]?time|auth[_ -]?code|passcode", RegexOption.IGNORE_CASE)
    private val verificationPageContext = Regex("验证码(?:已|已经)?(?:发送|发到)|已发送.*验证码|请输入(?:短信)?验证码|输入(?:短信)?验证码|填写(?:短信)?验证码|verification code (?:has been |was )?sent|enter (?:the )?(?:sms )?verification code|code (?:has been |was )?sent", RegexOption.IGNORE_CASE)
    private val nonVerificationField = Regex("手机号|手机号码|电话|邮箱|密码|账号|用户名|搜索|phone|mobile|email|password|username|account|search", RegexOption.IGNORE_CASE)

    fun extract(text: String): String? {
        if (text.length > 20000 || !context.containsMatchIn(text)) return null
        val candidates = digits.findAll(text).filter { match ->
            val prefix = text.substring(maxOf(0, match.range.first - 12), match.range.first)
            val suffix = text.substring(match.range.last + 1, minOf(text.length, match.range.last + 1 + 12))
            !excludedNumberPrefix.containsMatchIn(prefix) &&
                !durationSuffix.containsMatchIn(suffix) &&
                (context.containsMatchIn(prefix) || context.containsMatchIn(suffix))
        }.map { it.value }.distinct().toList()
        return candidates.singleOrNull()
    }

    fun isVerificationField(hint: CharSequence?, fieldName: String?): Boolean =
        fieldContext.containsMatchIn("${hint?.toString().orEmpty()} ${fieldName.orEmpty()}")

    fun isVerificationPageContext(text: String): Boolean =
        verificationPageContext.containsMatchIn(text)

    fun isClearlyDifferentField(text: String): Boolean =
        nonVerificationField.containsMatchIn(text)
}
