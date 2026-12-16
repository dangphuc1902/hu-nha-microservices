package com.ptd.fpm_client.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ptd.fpm_client.data.remote.models.LoginRequest
import com.ptd.fpm_client.data.remote.models.RegisterRequest
import com.ptd.fpm_client.data.remote.models.UserDto
import com.ptd.fpm_client.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val message: String) : AuthState()
    data class Error(val error: String) : AuthState()
}

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isLoggedIn = MutableStateFlow<Boolean?>(null)
    val isLoggedIn: StateFlow<Boolean?> = _isLoggedIn.asStateFlow()

    private val _userProfile = MutableStateFlow<UserDto?>(null)
    val userProfile: StateFlow<UserDto?> = _userProfile.asStateFlow()

    fun checkLoginStatus() {
        viewModelScope.launch {
            val loggedIn = repository.isLoggedIn()
            _isLoggedIn.value = loggedIn
            if (loggedIn) {
                fetchProfile()
            }
        }
    }

    fun fetchProfile() {
        viewModelScope.launch {
            repository.getProfile().onSuccess {
                _userProfile.value = it
            }.onFailure {
                // handle error silently or log
            }
        }
    }

    fun updateProfile(username: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            repository.updateProfile(username).onSuccess {
                _userProfile.value = it
                _authState.value = AuthState.Success("Cập nhật thông tin thành công")
            }.onFailure {
                _authState.value = AuthState.Error(it.message ?: "Cập nhật thất bại")
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = repository.login(LoginRequest(email, password))
            if (result.isSuccess) {
                _authState.value = AuthState.Success("Login Successful")
                _isLoggedIn.value = true
                fetchProfile()
            } else {
                _authState.value = AuthState.Error(result.exceptionOrNull()?.message ?: "Login failed")
            }
        }
    }

    fun googleLogin(idToken: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = repository.googleLogin(idToken)
            if (result.isSuccess) {
                _authState.value = AuthState.Success("Google Login Successful")
                _isLoggedIn.value = true
                fetchProfile()
            } else {
                _authState.value = AuthState.Error(result.exceptionOrNull()?.message ?: "Google login failed")
            }
        }
    }

    fun register(username: String, email: String, password: String) {
        // BR-AUTH-02 — cung quy tac voi server, bao loi ro bang tieng Viet truoc khi goi API
        passwordError(password)?.let { _authState.value = AuthState.Error(it); return }
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = repository.register(RegisterRequest(username = username, email = email, password = password))
            if (result.isSuccess) {
                _authState.value = AuthState.Success("Registration Successful")
                _isLoggedIn.value = true
                fetchProfile()
            } else {
                _authState.value = AuthState.Error(result.exceptionOrNull()?.message ?: "Registration failed")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _userProfile.value = null
            _isLoggedIn.value = false
        }
    }

    // ── Muc 5: tai khoan. onResult(null) = thanh cong, nguoc lai la thong bao loi tieng Viet ──
    fun changePassword(oldPassword: String, newPassword: String, onResult: (String?) -> Unit) {
        passwordError(newPassword)?.let { onResult(it); return }
        viewModelScope.launch {
            onResult(repository.changePassword(oldPassword, newPassword).exceptionOrNull()?.message)
        }
    }

    fun forgotPassword(email: String, onResult: (String?) -> Unit) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { onResult("Email không hợp lệ"); return }
        viewModelScope.launch { onResult(repository.forgotPassword(email).exceptionOrNull()?.message) }
    }

    fun resetPassword(email: String, code: String, newPassword: String, onResult: (String?) -> Unit) {
        if (code.trim().length != 6) { onResult("Mã gồm 6 chữ số trong email"); return }
        passwordError(newPassword)?.let { onResult(it); return }
        viewModelScope.launch {
            onResult(repository.resetPassword(email, code, newPassword).exceptionOrNull()?.message)
        }
    }

    /** Xoa tai khoan thanh cong thi coi nhu da dang xuat. */
    fun deleteAccount(password: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val err = repository.deleteAccount(password).exceptionOrNull()?.message
            if (err == null) { _userProfile.value = null; _isLoggedIn.value = false }
            onResult(err)
        }
    }

    private fun passwordError(pw: String): String? = when {
        pw.length < 8 -> "Mật khẩu phải có ít nhất 8 ký tự"
        pw.none { it.isUpperCase() } -> "Mật khẩu phải có ít nhất 1 chữ hoa"
        pw.none { it.isDigit() } -> "Mật khẩu phải có ít nhất 1 chữ số"
        pw.all { it.isLetterOrDigit() } -> "Mật khẩu phải có ít nhất 1 ký tự đặc biệt (vd. ! @ #)"
        else -> null
    }

    fun resetAuthState() {
        _authState.value = AuthState.Idle
    }
}
