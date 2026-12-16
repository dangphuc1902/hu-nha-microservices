package com.ptd.fpm_client.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ptd.fpm_client.data.local.SettingsManager
import com.ptd.fpm_client.data.repository.RemoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsManager: SettingsManager,
    private val remoteRepository: RemoteRepository? = null
) : ViewModel() {

    init {
        // Tự động kéo preferences từ server khi vào settings nếu có mạng
        syncPreferences()
    }

    private fun syncPreferences() {
        viewModelScope.launch {
            remoteRepository?.getPreferences()?.onSuccess { serverPrefs ->
                serverPrefs["currency"]?.let { settingsManager.saveCurrency(it) }
                serverPrefs["language"]?.let { settingsManager.saveLanguage(it) }
            }
        }
    }

    val currency: StateFlow<String> = settingsManager.currency
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "USD")

    val language: StateFlow<String> = settingsManager.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "en")

    fun setCurrency(currency: String) {
        viewModelScope.launch {
            settingsManager.saveCurrency(currency)
            remoteRepository?.updatePreferences(mapOf("currency" to currency))
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            settingsManager.saveLanguage(language)
            remoteRepository?.updatePreferences(mapOf("language" to language))
        }
    }
}
