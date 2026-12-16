package com.ptd.fpm_client.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ptd.fpm_client.data.local.entities.PendingBankTx

@Dao
interface PendingBankTxDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: PendingBankTx)

    @Query("SELECT * FROM pending_bank_tx ORDER BY createdAt LIMIT 50")
    suspend fun oldest(): List<PendingBankTx>

    @Query("DELETE FROM pending_bank_tx WHERE checksum = :checksum")
    suspend fun delete(checksum: String)

    @Query("UPDATE pending_bank_tx SET attempts = attempts + 1 WHERE checksum = :checksum")
    suspend fun bumpAttempts(checksum: String)
}
