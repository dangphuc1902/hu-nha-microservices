package com.ptd.fpm_client.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ptd.fpm_client.data.repository.FinanceRepository
import com.ptd.fpm_client.data.repository.RemoteRepository

class FinanceViewModelFactory(
    private val repository: FinanceRepository,
    private val remoteRepository: RemoteRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            return FinanceViewModel(repository, remoteRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
