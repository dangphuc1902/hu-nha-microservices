package com.ptd.fpm_client.ui.ai

import com.ptd.fpm_client.data.remote.models.OcrResponse

private const val MAX_NOTE_LENGTH = 200

/** So tien dien san vao giao dich: so tong in tren hoa don, khong doc duoc thi cong tien cac mon. */
fun receiptAmount(result: OcrResponse): Double? {
    result.totalAmount?.takeIf { it > 0 }?.let { return it }
    return result.items.sumOf { it.amount }.takeIf { it > 0 }
}

/** Ghi chu giao dich liet ke cac mon da quet, vd "Ca phe sua da x2, Banh mi thit". */
fun receiptNote(result: OcrResponse): String {
    val note = result.items.joinToString(", ") { item ->
        if (item.quantity != null && item.quantity > 1) "${item.name} x${item.quantity}" else item.name
    }
    return if (note.length <= MAX_NOTE_LENGTH) note else note.take(MAX_NOTE_LENGTH - 1) + "…"
}
