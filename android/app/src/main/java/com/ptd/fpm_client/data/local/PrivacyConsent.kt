package com.ptd.fpm_client.data.local

import android.content.Context

/**
 * Su dong y "tu ghi giao dich tu thong bao ngan hang".
 *
 * Quyen truy cap thong bao do he thong cap rieng; app CHI xu ly thong bao khi nguoi dung da dong y
 * dung phien ban noi dung cong bo hien tai (prominent disclosure). Neu noi dung cong bo thay doi
 * (vd. doc them loai du lieu), tang [CURRENT_VERSION] de hoi lai.
 *
 * Luu thoi diem + phien ban de chung minh duoc su dong y (Luat Bao ve du lieu ca nhan).
 */
object PrivacyConsent {
    /** Phien ban noi dung man cong bo (BankDisclosureScreen). */
    const val CURRENT_VERSION = 2

    private const val PREFS = "privacy_consent"
    private const val KEY_VERSION = "bank_notification_consent_version"
    private const val KEY_AT = "bank_notification_consent_at"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasBankNotificationConsent(context: Context): Boolean =
        prefs(context).getInt(KEY_VERSION, 0) >= CURRENT_VERSION

    fun grantBankNotificationConsent(context: Context) {
        prefs(context).edit()
            .putInt(KEY_VERSION, CURRENT_VERSION)
            .putLong(KEY_AT, System.currentTimeMillis())
            .apply()
    }

    /** Rut lai dong y: dung xu ly ngay, ke ca khi quyen he thong van con bat. */
    fun revokeBankNotificationConsent(context: Context) {
        prefs(context).edit().remove(KEY_VERSION).remove(KEY_AT).apply()
    }

    fun consentedAt(context: Context): Long? =
        prefs(context).getLong(KEY_AT, 0L).takeIf { it > 0L }
}
