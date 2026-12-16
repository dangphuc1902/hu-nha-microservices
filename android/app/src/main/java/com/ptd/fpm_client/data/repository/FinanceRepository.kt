package com.ptd.fpm_client.data.repository

import com.ptd.fpm_client.data.local.dao.BudgetDao
import com.ptd.fpm_client.data.local.dao.TransactionDao
import com.ptd.fpm_client.data.local.dao.WalletDao
import com.ptd.fpm_client.data.local.entities.Budget
import com.ptd.fpm_client.data.local.entities.Transaction
import com.ptd.fpm_client.data.local.entities.TransactionType
import com.ptd.fpm_client.data.local.entities.Wallet
import kotlinx.coroutines.flow.Flow
import java.util.*

class FinanceRepository(
    private val walletDao: WalletDao,
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao
) {
    // Wallets
    val allWallets: Flow<List<Wallet>> = walletDao.getAllWallets()

    suspend fun insertWallet(wallet: Wallet) = walletDao.insertWallet(wallet)
    suspend fun updateWallet(wallet: Wallet) = walletDao.updateWallet(wallet)
    suspend fun deleteWallet(wallet: Wallet) = walletDao.deleteWallet(wallet)
    suspend fun getWalletById(id: Long) = walletDao.getWalletById(id)
    suspend fun deleteWalletsNotIn(serverIds: List<Long>) = walletDao.deleteWalletsNotIn(serverIds)

    // Transactions
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()

    suspend fun insertTransaction(transaction: Transaction) {
        transactionDao.insertTransaction(transaction)
        updateWalletBalanceAfterInsert(transaction)
        
        if (transaction.type == TransactionType.EXPENSE) {
            updateBudgetAfterTransaction(transaction.category, transaction.date, transaction.amount)
        }
    }

    suspend fun deleteTransactionsNotIn(serverIds: List<Long>) = transactionDao.deleteTransactionsNotIn(serverIds)

    suspend fun insertTransactionFromSync(transaction: Transaction) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
        updateWalletBalanceAfterDelete(transaction)
        
        if (transaction.type == TransactionType.EXPENSE) {
            updateBudgetAfterTransaction(transaction.category, transaction.date, -transaction.amount)
        }
    }

    // Budgets
    fun getBudgetsForMonth(month: Int, year: Int): Flow<List<Budget>> = 
        budgetDao.getBudgetsForMonth(month, year)

    suspend fun insertBudget(budget: Budget) = budgetDao.insertBudget(budget)
    suspend fun deleteBudgetsNotIn(serverIds: List<Long>) = budgetDao.deleteBudgetsNotIn(serverIds)
    suspend fun updateBudget(budget: Budget) = budgetDao.updateBudget(budget)
    suspend fun deleteBudget(budget: Budget) = budgetDao.deleteBudget(budget)

    private suspend fun updateBudgetAfterTransaction(category: String, date: Long, amount: Double) {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = date
        val month = calendar.get(Calendar.MONTH) + 1
        val year = calendar.get(Calendar.YEAR)
        budgetDao.updateSpentAmount(category, month, year, amount)
    }

    private suspend fun updateWalletBalanceAfterInsert(transaction: Transaction) {
        val wallet = walletDao.getWalletById(transaction.walletId)
        wallet?.let {
            val newBalance = if (transaction.type == TransactionType.INCOME) {
                it.balance + transaction.amount
            } else {
                it.balance - transaction.amount
            }
            walletDao.updateWallet(it.copy(balance = newBalance))
        }
    }

    private suspend fun updateWalletBalanceAfterDelete(transaction: Transaction) {
        val wallet = walletDao.getWalletById(transaction.walletId)
        wallet?.let {
            val newBalance = if (transaction.type == TransactionType.INCOME) {
                it.balance - transaction.amount
            } else {
                it.balance + transaction.amount
            }
            walletDao.updateWallet(it.copy(balance = newBalance))
        }
    }
}
