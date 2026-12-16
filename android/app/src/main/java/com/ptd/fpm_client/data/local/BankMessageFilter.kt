package com.ptd.fpm_client.data.local

import java.text.Normalizer

/**
 * Bo loc tin ngan hang chay TREN DIEN THOAI: chi tin bien dong so du moi duoc gui len server.
 * Khuyen mai, bao tri, OTP bi loai ngay tai may. Cung luat voi BankNotificationParser o backend.
 *
 * Luat: co so tien VA it nhat 2 trong 3 dau hieu (so tai khoan, so du sau GD, chieu tien +/- hoac ghi no/co).
 * Vi dien tu (MoMo, ZaloPay): so tien kem "d/VND" + dong tu da xay ra ("vua nhan", "thanh toan thanh cong"...).
 */
object BankMessageFilter {

    /** Package app ngan hang/vi. HDBank: chua xac nhan package that -> nhan moi package chua "hdbank". */
    private val bankPackages = setOf(
        "com.mbmobile", "com.VCB", "com.mservice.momo", "vn.com.techcombank.bb.app", "com.tpb.mb.android",
        "com.vng.zalopay", "com.vietinbank.vipay", "com.vpb.psm.dev", "vn.com.bidv.smartbanking"
    )

    private val OTP = Regex("\\b(?:otp|ma xac thuc|ma xac nhan)\\b", RegexOption.IGNORE_CASE)
    private val ACCOUNT = Regex("\\b(?:TK|STK|Tai khoan)\\s*:?\\s*[\\dxX*]{4,}", RegexOption.IGNORE_CASE)
    private val BALANCE = Regex("\\b(?:SD|So du)\\b[^\\n\\d]{0,25}\\d", RegexOption.IGNORE_CASE)
    private val SIGNED_AMOUNT = Regex(
        "(?<![\\w.,])[+-]\\s?\\d{1,3}(?:[.,]\\d{3})+(?!\\d)|(?<![\\w.,])[+-]\\s?\\d+\\s*(?:VND|d)\\b",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_AMOUNT = Regex("\\d[\\d.,]*\\s*(?:VND|d)\\b", RegexOption.IGNORE_CASE)
    private val DEBIT_CREDIT = Regex("\\bghi\\s+(?:no|co)\\b", RegexOption.IGNORE_CASE)
    private val EWALLET_VERB = Regex(
        "\\b(?:vua nhan|da nhan|nhan duoc|nhan tien tu|ve vi momo|da chuyen thanh cong|chuyen tien thanh cong|thanh toan thanh cong)\\b",
        RegexOption.IGNORE_CASE
    )
    private val FAILED = Regex("\\b(?:khong thanh cong|that bai|bi tu choi|da huy|khong the thuc hien)\\b", RegexOption.IGNORE_CASE)
    private val GROUP_FUND = Regex("\\b(?:rut quy|bang quy|bang tien quy|quy nhom)\\b", RegexOption.IGNORE_CASE)

    fun isBankPackage(packageName: String): Boolean =
        packageName in bankPackages || packageName.contains("hdbank", ignoreCase = true)

    /** Bo dau tieng Viet, doi d/D, gop khoang trang (giu xuong dong). */
    fun normalize(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .replace('đ', 'd').replace('Đ', 'D')
            .replace(Regex("[ \\t\\u00A0]+"), " ")
            .trim()

    fun looksLikeBalanceChange(raw: String): Boolean {
        if (raw.isBlank()) return false
        val content = normalize(raw)
        if (OTP.containsMatchIn(content)) return false
        if (FAILED.containsMatchIn(content)) return false      // giao dich that bai
        if (GROUP_FUND.containsMatchIn(content)) return false  // quy nhom MoMo (MVP bo qua)

        val signed = SIGNED_AMOUNT.containsMatchIn(content)
        val currencyAmount = CURRENCY_AMOUNT.containsMatchIn(content)
        if (!signed && !currencyAmount) return false

        var signals = 0
        if (ACCOUNT.containsMatchIn(content)) signals++
        if (BALANCE.containsMatchIn(content)) signals++
        if (signed || DEBIT_CREDIT.containsMatchIn(content)) signals++
        if (signals >= 2) return true

        return currencyAmount && EWALLET_VERB.containsMatchIn(content)
    }
}
