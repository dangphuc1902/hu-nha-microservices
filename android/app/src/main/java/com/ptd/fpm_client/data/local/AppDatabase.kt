package com.ptd.fpm_client.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.ptd.fpm_client.data.local.dao.BudgetDao
import com.ptd.fpm_client.data.local.dao.PendingBankTxDao
import com.ptd.fpm_client.data.local.dao.TransactionDao
import com.ptd.fpm_client.data.local.dao.WalletDao
import com.ptd.fpm_client.data.local.entities.Budget
import com.ptd.fpm_client.data.local.entities.PendingBankTx
import com.ptd.fpm_client.data.local.entities.Transaction
import com.ptd.fpm_client.data.local.entities.Wallet

@Database(entities = [Wallet::class, Transaction::class, Budget::class, PendingBankTx::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun pendingBankTxDao(): PendingBankTxDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fpm_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
