package com.ptd.fpm_client

/**
 * Bat/tat tinh nang theo pham vi MVP (chot 25/10): AI chat, OCR va dang nhap Google
 * an khoi ban dau, giu nguyen code. Bat lai = doi gia tri ve true.
 */
object FeatureFlags {
    /** Nut "Tiep tuc voi Google" — dang gui chuoi gia demo_google_token, chua lam that. */
    const val GOOGLE_LOGIN = false
    /** AI chat, AI tu dien, goi y thong minh (Gemini). */
    const val AI = false
    /** Quet hoa don: server doc bang Aspose.OCR khi co license, chua co thi Tesseract. */
    const val OCR = true
}
