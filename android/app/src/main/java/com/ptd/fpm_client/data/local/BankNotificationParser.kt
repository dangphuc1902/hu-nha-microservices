package com.ptd.fpm_client.data.local

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest

/**
 * Boc tach thong bao bien dong so du NGAY TREN DIEN THOAI.
 *
 * Noi dung thong bao goc (so du, so tai khoan day du, ten nguoi gui...) KHONG BAO GIO roi khoi may:
 * app chi gui len server cac truong da boc tach o [ParsedBankTransaction]. Day la dieu kien de
 * cong bo "Chung toi doc gi / khong doc gi" la that, va giam du lieu ca nhan phai xu ly theo
 * Luat Bao ve du lieu ca nhan.
 *
 * Port 1-1 tu BankNotificationParser.java (backend) — cung bo test (BankNotificationParserTest).
 */
object BankNotificationParser {

    data class ParsedBankTransaction(
        val bankName: String,
        val amount: BigDecimal,
        val type: String,               // INCOME | EXPENSE
        val accountLast4: String?,      // chi 4 ky tu cuoi, khong gui so TK day du
        val transactionRef: String?,
        val note: String?,
        val transactionTime: String?,
        /** SHA-256 cua noi dung goc: chi de chong ghi trung, khong the dung lai noi dung. */
        val checksum: String
    )

    /** Ket qua noi bo (giong ParseResult o backend) — giu ca so du de test doi chieu, nhung khong gui di. */
    internal data class Result(
        val bankName: String,
        val amount: BigDecimal? = null,
        val type: String? = null,
        val account: String? = null,
        val balance: String? = null,
        val transactionRef: String? = null,
        val note: String? = null,
        val transactionTime: String? = null,
        val parsed: Boolean = false
    )

    private val CI = setOf(RegexOption.IGNORE_CASE)
    private val CI_DOTALL = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    private fun rx(p: String, o: Set<RegexOption> = CI) = Regex(p, o)

    /** Diem vao duy nhat cho NotificationListenerService. Tra null neu khong phai bien dong so du. */
    fun parseNotification(packageName: String, rawContent: String): ParsedBankTransaction? {
        val bank = detectBank(packageName, rawContent)
        val r = parse(bank, rawContent)
        if (!r.parsed || r.amount == null || r.type == null) return null
        return ParsedBankTransaction(
            bankName = r.bankName,
            amount = r.amount,
            type = r.type,
            accountLast4 = r.account?.filter { it.isLetterOrDigit() }?.takeLast(4),
            transactionRef = r.transactionRef,
            note = r.note?.take(255),
            transactionTime = r.transactionTime,
            checksum = sha256(rawContent)
        )
    }

    fun detectBank(packageName: String?, rawContent: String?): String {
        if (packageName != null) {
            val pkg = packageName.lowercase()
            when {
                "hdbank" in pkg -> return "HDBank"
                "mbbank" in pkg || "mb.bank" in pkg || "com.mbmobile" in pkg -> return "MBBank"
                "vietcombank" in pkg || "vcb" in pkg -> return "VCB"
                "momo" in pkg || "com.mservice" in pkg -> return "MoMo"
                "techcombank" in pkg || "tcb" in pkg -> return "Techcombank"
                "vpbank" in pkg || "com.vpb" in pkg -> return "VPBank"
                "vietinbank" in pkg -> return "VietinBank"
                "agribank" in pkg -> return "Agribank"
                "bidv" in pkg -> return "BIDV"
                "tpbank" in pkg || "com.tpb" in pkg -> return "TPBank"
                "sacombank" in pkg -> return "Sacombank"
            }
        }
        if (rawContent != null) {
            val u = BankMessageFilter.normalize(rawContent).uppercase()
            when {
                "HDBANK" in u -> return "HDBank"
                "MBBANK" in u || "MB BANK" in u || "NGAN HANG QUAN DOI" in u -> return "MBBank"
                "VIETCOMBANK" in u || "VCB" in u -> return "VCB"
                "MOMO" in u || "MSERVICE" in u -> return "MoMo"
                "TECHCOMBANK" in u || "TCB" in u -> return "Techcombank"
                "VPBANK" in u -> return "VPBank"
                "VIETINBANK" in u || "CTG" in u -> return "VietinBank"
                "AGRIBANK" in u -> return "Agribank"
                "BIDV" in u -> return "BIDV"
                "TPBANK" in u -> return "TPBank"
                "SACOMBANK" in u -> return "Sacombank"
            }
        }
        return "Unknown"
    }

    internal fun parse(bankName: String, rawContent: String?): Result {
        if (rawContent.isNullOrBlank()) return Result(bankName)
        val content = BankMessageFilter.normalize(rawContent)
        // Cong chan tin rac (khuyen mai, bao tri, OTP, that bai, quy nhom) truoc moi parser
        if (!BankMessageFilter.looksLikeBalanceChange(content)) return Result(bankName)
        return try {
            when (bankName) {
                "HDBank" -> parseHDBank(content)
                "MBBank" -> parseMBBank(content)
                "VCB" -> parseVCB(content)
                "MoMo" -> parseMoMo(content)
                "Techcombank" -> parseTechcombank(content)
                else -> parseGenericEnhanced(bankName, content)
            }
        } catch (e: Exception) {
            Result(bankName)
        }
    }

    // ── MB Bank ─────────────────────────────────────────────────────────────
    private fun parseMBBank(c: String): Result {
        var amount: BigDecimal? = null
        var type = "EXPENSE"
        rx("(?:GD|Giao dich)\\s*:\\s*([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = determineType(it.groupValues[1], c)
        }
        if (amount == null) rx("(?:TK|So du TK)\\s+[\\dxX*]+\\s+([+-])([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = if (it.groupValues[1] == "+") "INCOME" else "EXPENSE"
        }
        if (amount == null) rx("(?:duoc\\s+)?ghi\\s+(no|co)\\s+([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = if (it.groupValues[1].equals("co", true)) "INCOME" else "EXPENSE"
        }
        if (amount == null) rx("([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = determineType(it.groupValues[1], c)
        }
        val account = rx("(?:TK|STK|Tai khoan|So du TK)\\s*:?\\s*([\\dxX*]{4,})").find(c)?.groupValues?.get(1)
        val balance = rx("(?:SD|So du|SD hien tai|So du kha dung)\\s*:?\\s*([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.groupValues?.get(1)
        val ref = rx("(?:Ma GD|Ma giao dich|Ref)\\s*:?\\s*([A-Za-z0-9]+)").find(c)?.groupValues?.get(1)
        val note = rx("(?:ND|Noi dung|Mo ta)\\s*:?\\s*(.+?)(?:\\.\\s*(?:Ma|SD|$)|$)", CI_DOTALL).find(c)?.groupValues?.get(1)?.trim()
        val time = rx("(?:luc|vao luc|vao)\\s+(\\d{1,2}:\\d{2}\\s*(?:ngay\\s*)?\\d{1,2}/\\d{1,2}/\\d{2,4})").find(c)?.groupValues?.get(1)?.trim()
        return Result("MBBank", amount, type, account, balance, ref, note, time, amount != null)
    }

    // ── Vietcombank ─────────────────────────────────────────────────────────
    private fun parseVCB(c: String): Result {
        var amount: BigDecimal? = null
        var type = "EXPENSE"
        rx("GD\\s*:\\s*([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = if (it.groupValues[1] == "+") "INCOME" else "EXPENSE"
        }
        if (amount == null) rx("(?:so du|SD TK)\\s*(?:[\\dxX*]+\\s+)?([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = if (it.groupValues[1] == "+") "INCOME" else "EXPENSE"
        }
        if (amount == null) {
            val dec = rx("(?:giam|tru|trich)\\s+([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)
            if (dec != null) { amount = parseAmount(dec.groupValues[1]); type = "EXPENSE" }
            else rx("(?:tang|cong|nhan duoc)\\s+([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
                amount = parseAmount(it.groupValues[1]); type = "INCOME"
            }
        }
        if (amount == null) rx("([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = determineType(it.groupValues[1], c)
        }
        val account = rx("(?:TK|STK|SD TK)\\s*:?\\s*([\\dxX*]{6,})").find(c)?.groupValues?.get(1)
        val balance = rx("(?:SD|So du|SD hien tai)\\s*:?\\s*([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.groupValues?.get(1)
        val ref = rx("(?:Ref|Ma GD)\\s*:?\\s*([A-Za-z0-9.]+)").find(c)?.groupValues?.get(1)
        val note = rx("(?:ND|Noi dung|GD)\\s*:\\s*(.+?)(?:\\.\\s*$|\\.\\s*(?:Ref|Ma|SD)|$)", CI_DOTALL).find(c)?.groupValues?.get(1)?.trim()
        val time = rx("luc\\s+(\\d{1,2}:\\d{2}(?::\\d{2})?\\s*\\d{1,2}/\\d{1,2}/\\d{2,4})").find(c)?.groupValues?.get(1)?.trim()
        return Result("VCB", amount, type, account, balance, ref, note, time, amount != null)
    }

    // ── MoMo (mau that 10/2026: tieu de + noi dung da ghep) ─────────────────
    private fun parseMoMo(c: String): Result {
        if (rx("\\b(?:nap thanh cong|nap tien thanh cong|rut tien thanh cong|rut tien ve)\\b").containsMatchIn(c)) {
            return Result("MoMo") // nap/rut giua ngan hang va vi = chuyen giua 2 hu, chua ho tro o MVP
        }
        val amount = rx("(\\d{1,3}(?:[.,]\\d{3})+|\\d+)\\s*(?:VND|d)\\b").find(c)?.let { parseAmount(it.groupValues[1]) }
        var type: String? = null
        var note: String? = null
        when {
            rx("\\b(?:nhan tien tu|ve vi momo|vua nhan|da nhan|nhan duoc|hoan tien)\\b").containsMatchIn(c) -> {
                type = "INCOME"
                rx("nhan tien tu\\s+([^\\n.]+)").find(c)?.let { note = "Nhận từ: " + it.groupValues[1].trim() }
            }
            rx("\\b(?:da chuyen thanh cong|chuyen tien thanh cong)\\b").containsMatchIn(c) -> {
                type = "EXPENSE"
                rx("\\bden\\s+(.+?)\\s*(?:\\(|,|\\.|$)", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).find(c)
                    ?.let { note = "Chuyển đến: " + it.groupValues[1].trim() }
            }
            rx("\\bthanh toan thanh cong\\b").containsMatchIn(c) -> {
                type = "EXPENSE"
                rx("thanh toan thanh cong cho\\s+(.+?)\\s+voi so tien").find(c)?.let { note = it.groupValues[1].trim() }
            }
        }
        return Result("MoMo", amount, type, "MoMo Wallet", null, null, note, null, amount != null && type != null)
    }

    // ── Techcombank ─────────────────────────────────────────────────────────
    private fun parseTechcombank(c: String): Result {
        var amount: BigDecimal? = null
        var type = "EXPENSE"
        rx("(?:DEBIT|tru|ghi no|trich)\\s+([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let { amount = parseAmount(it.groupValues[1]); type = "EXPENSE" }
        if (amount == null) rx("(?:CREDIT|cong|ghi co|nhan)\\s+([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[1]); type = "INCOME"
        }
        if (amount == null) rx("([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = determineType(it.groupValues[1], c)
        }
        val account = rx("(?:Acct|TK|STK)\\s*:?\\s*([\\dxX*]+)").find(c)?.groupValues?.get(1)
        val note = rx("(?:Ref|Desc|Details?|ND|Noi dung)\\s*:?\\s*([^\\n.]+)").find(c)?.groupValues?.get(1)?.trim()
        val balance = rx("(?:Bal|SD|So du)\\s*:?\\s*([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.groupValues?.get(1)
        return Result("Techcombank", amount, type, account, balance, null, note, null, amount != null)
    }

    // ── VPBank, VietinBank, BIDV va ngan hang chua co parser rieng ──────────
    private fun parseGenericEnhanced(bankName: String, c: String): Result {
        var amount: BigDecimal? = null
        var type = "EXPENSE"
        rx("([+-]?)([\\d,.]+)\\s*(?:VND|VNĐ|USD|đ|d)").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = determineType(it.groupValues[1], c)
        }
        val account = rx("(?:TK|STK|Tai khoan|Acct)\\s*:?\\s*([\\dxX*]{4,})").find(c)?.groupValues?.get(1)
        val balance = rx("(?:SD|So du|Bal|SD hien tai)\\s*:?\\s*([\\d,.]+)\\s*(?:VND|VNĐ)").find(c)?.groupValues?.get(1)
        val note = rx("(?:ND|Noi dung|Mo ta|Desc|Ref)\\s*:?\\s*(.+?)(?:\\.|$)", CI_DOTALL).find(c)?.groupValues?.get(1)?.trim()
            ?: if (c.length <= 150) c else null
        val ref = rx("(?:Ma GD|Ma giao dich|Ref No)\\s*:?\\s*([A-Za-z0-9]+)").find(c)?.groupValues?.get(1)
        return Result(bankName, amount, type, account, balance, ref, note, null, amount != null)
    }

    // ── HDBank (mau that 10/2026): so tien co dau +/- dung rieng, khong kem VND ─
    private fun parseHDBank(c: String): Result {
        val account = Regex("\\bTK\\s*:?\\s*([\\dxX*]{4,})", RegexOption.IGNORE_CASE).find(c)?.groupValues?.get(1)
        var amount: BigDecimal? = null
        var type = "EXPENSE"
        Regex("(?<![\\w.,])([+-])\\s?(\\d{1,3}(?:[.,]\\d{3})+|\\d+)(?![\\d.,])").find(c)?.let {
            amount = parseAmount(it.groupValues[2]); type = if (it.groupValues[1] == "+") "INCOME" else "EXPENSE"
        }
        val balance = rx("\\bSD\\s+(?!KHA)([\\d.,]+)").find(c)?.groupValues?.get(1)
        val time = Regex("(\\d{2}/\\d{2}/\\d{4}\\s+\\d{2}:\\d{2}:\\d{2})").find(c)?.groupValues?.get(1)
        val note = rx("SD KHA DUNG\\s+[\\d.,]+\\s*(.+)", CI_DOTALL).find(c)?.groupValues?.get(1)
            ?.trim()?.split(Regex("\\R"))?.first()?.trim()
        return Result("HDBank", amount, type, account, balance, null, note, time, amount != null && account != null)
    }

    internal fun parseAmount(raw: String?): BigDecimal? {
        if (raw.isNullOrBlank()) return null
        return try {
            var s = raw.trim()
            val dots = s.count { it == '.' }
            val commas = s.count { it == ',' }
            s = when {
                dots >= 2 -> s.replace(".", "")
                commas >= 2 -> s.replace(",", "")
                dots == 1 && commas == 0 -> if (s.length - s.indexOf('.') - 1 == 3) s.replace(".", "") else s
                commas == 1 && dots == 0 -> if (s.length - s.indexOf(',') - 1 == 3) s.replace(",", "") else s.replace(",", ".")
                commas >= 1 && dots >= 1 ->
                    if (s.lastIndexOf(',') > s.lastIndexOf('.')) s.replace(".", "").replace(",", ".") else s.replace(",", "")
                else -> s
            }
            var r = BigDecimal(s)
            if (r.scale() > 0 && r > BigDecimal(1000)) r = r.setScale(0, RoundingMode.HALF_UP)
            if (r > BigDecimal.ZERO) r else null
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun determineType(sign: String, content: String): String {
        if (sign == "+") return "INCOME"
        if (sign == "-") return "EXPENSE"
        val u = content.uppercase()
        val incomeKeywords = listOf(
            "NHAN TIEN", "NHAN DUOC", "CHUYEN KHOAN DEN", "CONG TIEN", "GHI CO", "CREDIT",
            "TANG", "NAP TIEN", "HOAN TIEN", "NHAN LUONG", "LUONG THANG"
        )
        return if (incomeKeywords.any { it in u }) "INCOME" else "EXPENSE"
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
