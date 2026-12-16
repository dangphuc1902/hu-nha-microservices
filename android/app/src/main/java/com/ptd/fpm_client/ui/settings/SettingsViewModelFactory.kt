package com.ptd.fpm_client.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ptd.fpm_client.data.local.SettingsManager
import com.ptd.fpm_client.data.repository.RemoteRepository

class SettingsViewModelFactory(
    private val settingsManager: SettingsManager,
    private val remoteRepository: RemoteRepository? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(settingsManager, remoteRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
