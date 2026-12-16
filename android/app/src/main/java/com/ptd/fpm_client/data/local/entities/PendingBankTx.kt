package com.ptd.fpm_client.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Muc 3: giao dich da boc tach tu thong bao ngan hang nhung chua gui duoc len may chu (mat mang, may chu tat).
 * Chi luu cac truong da boc tach, giong noi dung gui di; khong luu noi dung thong bao goc.
 * checksum la khoa: cung mot thong bao khong vao hang doi hai lan, may chu cung chong ghi trung theo checksum.
 */
@Entity(tableName = "pending_bank_tx")
data class PendingBankTx(
    @PrimaryKey val checksum: String,
    val bankName: String,
    val amount: String,
    val type: String,
    val accountLast4: String?,
    val transactionRef: String?,
    val note: String?,
    val transactionTime: String?,
    val attempts: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
