package com.ptd.fpm_client.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ptd.fpm_client.data.repository.RemoteRepository

class NotificationViewModelFactory(
    private val remoteRepository: RemoteRepository,
    private val userId: Long
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotificationViewModel::class.java)) {
            return NotificationViewModel(remoteRepository, userId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
