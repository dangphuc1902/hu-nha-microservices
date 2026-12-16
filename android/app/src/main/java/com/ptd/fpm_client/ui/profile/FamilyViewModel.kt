package com.ptd.fpm_client.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ptd.fpm_client.data.remote.models.CreateFamilyRequest
import com.ptd.fpm_client.data.remote.models.FamilyDto
import com.ptd.fpm_client.data.remote.models.FamilyInvitationDto
import com.ptd.fpm_client.data.remote.models.FamilyMemberDto
import com.ptd.fpm_client.data.remote.models.InviteMemberRequest
import com.ptd.fpm_client.data.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class FamilyState {
    object Idle : FamilyState()
    object Loading : FamilyState()
    data class Success(val message: String) : FamilyState()
    data class Error(val error: String) : FamilyState()
}

class FamilyViewModel(private val remoteRepository: RemoteRepository) : ViewModel() {

    private val _families = MutableStateFlow<List<FamilyDto>>(emptyList())
    val families: StateFlow<List<FamilyDto>> = _families.asStateFlow()

    private val _members = MutableStateFlow<List<FamilyMemberDto>>(emptyList())
    val members: StateFlow<List<FamilyMemberDto>> = _members.asStateFlow()

    private val _invitations = MutableStateFlow<List<FamilyInvitationDto>>(emptyList())
    val invitations: StateFlow<List<FamilyInvitationDto>> = _invitations.asStateFlow()

    private val _state = MutableStateFlow<FamilyState>(FamilyState.Idle)
    val state: StateFlow<FamilyState> = _state.asStateFlow()

    fun loadFamilies() {
        viewModelScope.launch {
            _state.value = FamilyState.Loading
            remoteRepository.getFamilies().onSuccess {
                _families.value = it
                _state.value = FamilyState.Idle
            }.onFailure {
                _state.value = FamilyState.Error(it.message ?: "Load families failed")
            }
        }
    }

    fun loadMembers(familyId: Long) {
        viewModelScope.launch {
            remoteRepository.getFamilyMembers(familyId).onSuccess {
                _members.value = it
            }
        }
    }

    fun loadInvitations(email: String) {
        viewModelScope.launch {
            remoteRepository.getInvitations(email).onSuccess {
                _invitations.value = it
            }
        }
    }

    fun inviteMember(familyId: Long, email: String) {
        viewModelScope.launch {
            _state.value = FamilyState.Loading
            remoteRepository.inviteMember(familyId, InviteMemberRequest(email)).onSuccess {
                _state.value = FamilyState.Success("Đã gửi lời mời tới $email")
            }.onFailure {
                _state.value = FamilyState.Error(it.message ?: "Invite failed")
            }
        }
    }

    fun acceptInvitation(id: Long, email: String) {
        viewModelScope.launch {
            _state.value = FamilyState.Loading
            remoteRepository.acceptInvitation(id, email).onSuccess {
                _state.value = FamilyState.Success("Đã chấp nhận lời mời")
                loadInvitations(email)
                loadFamilies()
            }.onFailure {
                _state.value = FamilyState.Error(it.message ?: "Accept failed")
            }
        }
    }

    fun rejectInvitation(id: Long, email: String) {
        viewModelScope.launch {
            _state.value = FamilyState.Loading
            remoteRepository.rejectInvitation(id, email).onSuccess {
                _state.value = FamilyState.Success("Đã từ chối lời mời")
                loadInvitations(email)
            }.onFailure {
                _state.value = FamilyState.Error(it.message ?: "Reject failed")
            }
        }
    }

    /**
     * Muc 6: moi nguoi ay. Chua co gia dinh thi tao "Nhà của {tên}" truoc, roi gui loi moi qua email.
     * onResult(null) = da gui.
     */
    fun invitePartner(email: String, myName: String, onResult: (String?) -> Unit) {
        val target = email.trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(target).matches()) { onResult("Email không hợp lệ"); return }
        viewModelScope.launch {
            val familyId = remoteRepository.getFamilies().getOrNull()?.firstOrNull()?.id
                ?: remoteRepository.createFamily(CreateFamilyRequest("Nhà của ${myName.ifBlank { "mình" }}"))
                    .getOrElse { onResult(it.message ?: "Không tạo được gia đình"); return@launch }.id
            remoteRepository.inviteMember(familyId, InviteMemberRequest(target))
                .onSuccess { loadFamilies(); onResult(null) }
                .onFailure { onResult(it.message ?: "Không gửi được lời mời") }
        }
    }
}

class FamilyViewModelFactory(private val repository: RemoteRepository) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FamilyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FamilyViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
