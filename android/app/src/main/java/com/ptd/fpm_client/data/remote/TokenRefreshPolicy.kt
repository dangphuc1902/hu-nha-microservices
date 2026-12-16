package com.ptd.fpm_client.data.remote

object TokenRefreshPolicy {
    /** Chi huy phien khi server tu choi refresh token; loi mang/500 thi giu phien de thu lai sau. */
    fun isSessionRejected(code: Int): Boolean = code == 401 || code == 403

    /** Token da doi so voi luc gui nghia la request khac vua refresh xong: dung lai, khong refresh nua. */
    fun tokenToRetryWith(sentToken: String?, storedToken: String?): String? =
        storedToken?.takeIf { it.isNotBlank() && it != sentToken }
}
