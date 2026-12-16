package com.ptd.fpm_client.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ptd.fpm_client.data.remote.models.NotificationDto
import com.ptd.fpm_client.data.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val remoteRepository: RemoteRepository,
    private val userId: Long
) : ViewModel() {

    private val _notifications = MutableStateFlow<List<NotificationDto>>(emptyList())
    val notifications: StateFlow<List<NotificationDto>> = _notifications

    private val _unreadCount = MutableStateFlow(0L)
    val unreadCount: StateFlow<Long> = _unreadCount

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMsg = MutableStateFlow<String?>(null)
    val errorMsg: StateFlow<String?> = _errorMsg

    init { loadHistory() }

    fun loadHistory(page: Int = 0) {
        viewModelScope.launch {
            _isLoading.value = true
            remoteRepository.getNotificationHistory(userId, page)
                .onSuccess {
                    _notifications.value = it.content
                    _unreadCount.value = it.unreadCount
                }
                .onFailure { _errorMsg.value = it.message }
            _isLoading.value = false
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            remoteRepository.markAllNotificationsRead(userId)
                .onSuccess {
                    _unreadCount.value = 0
                    _notifications.value = _notifications.value.map { it.copy(isRead = true) }
                }
        }
    }

    fun markAsRead(notifId: Long) {
        viewModelScope.launch {
            remoteRepository.markNotificationRead(userId, notifId)
                .onSuccess {
                    _notifications.value = _notifications.value.map {
                        if (it.id == notifId) it.copy(isRead = true) else it
                    }
                    _unreadCount.value = (_unreadCount.value - 1).coerceAtLeast(0)
                }
        }
    }
}
