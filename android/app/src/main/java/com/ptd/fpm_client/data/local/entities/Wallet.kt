package com.ptd.fpm_client.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WalletType {
    CASH, CARD, BANK, SHARED, FAMILY
}

@Entity(tableName = "wallets")
data class Wallet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long = 0,
    val name: String,
    val type: WalletType,
    val balance: Double = 0.0,
    val isActive: Boolean = true,
    val familyId: Long? = null
)
