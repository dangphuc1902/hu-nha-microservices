package com.ptd.fpm_client.data.repository

import com.ptd.fpm_client.data.local.TokenManager
import com.ptd.fpm_client.data.remote.AuthService
import com.ptd.fpm_client.data.remote.models.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import android.util.Log

class AuthRepository(
    private val authService: AuthService,
    private val tokenManager: TokenManager
) {
    suspend fun login(request: LoginRequest): Result<AuthResponse> {
        return try {
            val response = authService.login(request)
            val apiResponse = response.body()
            
            if (response.isSuccessful && apiResponse?.data != null) {
                val authData = apiResponse.data
                val token = authData.accessToken ?: authData.token
                val userId = authData.user?.id ?: ""
                
                if (!token.isNullOrBlank()) {
                    tokenManager.saveToken(token, authData.refreshToken, userId)
                    Result.success(authData)
                } else {
                    Result.failure(Exception("Server không trả về mã xác thực (Token)"))
                }
            } else {
                val errorMsg = apiResponse?.message ?: parseError(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Login Error", e)
            Result.failure(networkFriendly(e))
        }
    }

    suspend fun googleLogin(idToken: String): Result<AuthResponse> {
        return try {
            val response = authService.googleLogin(GoogleLoginRequest(googleAuthCode = idToken))
            val apiResponse = response.body()
            
            if (response.isSuccessful && apiResponse?.data != null) {
                val authData = apiResponse.data
                val token = authData.accessToken ?: authData.token
                val userId = authData.user?.id ?: ""

                if (!token.isNullOrBlank()) {
                    tokenManager.saveToken(token, authData.refreshToken, userId)
                    Result.success(authData)
                } else {
                    Result.failure(Exception("Google Login: Thiếu Token từ Server"))
                }
            } else {
                val errorMsg = apiResponse?.message ?: parseError(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Google Login Error", e)
            Result.failure(networkFriendly(e))
        }
    }

    suspend fun register(request: RegisterRequest): Result<AuthResponse> {
        return try {
            val response = authService.register(request)
            val apiResponse = response.body()
            
            if (response.isSuccessful) {
                if (apiResponse?.data != null) {
                    val authData = apiResponse.data
                    val token = authData.accessToken ?: authData.token
                    val userId = authData.user?.id ?: ""
                    if (!token.isNullOrBlank()) tokenManager.saveToken(token, authData.refreshToken, userId)
                    Result.success(authData)
                } else {
                    Result.success(AuthResponse(message = apiResponse?.message ?: "Đăng ký thành công"))
                }
            } else {
                val errorMsg = apiResponse?.message ?: parseError(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Register Error", e)
            Result.failure(networkFriendly(e))
        }
    }

    suspend fun isLoggedIn(): Boolean {
        return tokenManager.getToken().first() != null
    }

    suspend fun logout() {
        // BR-AUTH-06: bao server dua token vao blacklist truoc khi xoa tren may.
        // Loi mang khong chan dang xuat (token van het han sau 1 gio).
        // Khong co refresh token thi gui chuoi rong: server thu hoi moi phien cua user.
        runCatching { authService.logout(RefreshTokenRequest(tokenManager.getRefreshToken().first().orEmpty())) }
            .onFailure { Log.w("AuthRepository", "Logout API failed: ${it.message}") }
        tokenManager.clearToken()
    }

    // ── Muc 5: tai khoan ──────────────────────────────────────
    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> =
        unitCall { authService.changePassword(ChangePasswordRequest(oldPassword, newPassword)) }

    /** Server luon tra 200 du email co ton tai hay khong. */
    suspend fun forgotPassword(email: String): Result<Unit> =
        unitCall { authService.forgotPassword(ForgotPasswordRequest(email.trim())) }

    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> =
        unitCall { authService.resetPassword(ResetPasswordRequest(email.trim(), code.trim(), newPassword)) }

    /** Xoa tai khoan tren server roi xoa token tren may. */
    suspend fun deleteAccount(password: String): Result<Unit> =
        unitCall { authService.deleteAccount(DeleteAccountRequest(password)) }
            .onSuccess { tokenManager.clearToken() }

    private suspend fun unitCall(block: suspend () -> retrofit2.Response<Unit>): Result<Unit> = try {
        val response = block()
        if (response.isSuccessful) Result.success(Unit)
        else Result.failure(Exception(parseError(response.errorBody()?.string())))
    } catch (e: Exception) {
        Log.e("AuthRepository", "Account call error", e)
        Result.failure(networkFriendly(e))
    }

    suspend fun refreshToken(): Result<AuthResponse> {
        return try {
            val refreshToken = tokenManager.getRefreshToken().first()
            if (refreshToken.isNullOrBlank()) {
                return Result.failure(Exception("No refresh token stored"))
            }
            val response = authService.refreshToken(RefreshTokenRequest(refreshToken))
            val apiResponse = response.body()
            
            if (response.isSuccessful && apiResponse?.data != null) {
                val authData = apiResponse.data
                val token = authData.accessToken ?: authData.token
                val newRefreshToken = authData.refreshToken ?: refreshToken
                val userId = authData.user?.id ?: ""
                
                if (!token.isNullOrBlank()) {
                    tokenManager.saveToken(token, newRefreshToken, userId)
                    Result.success(authData)
                } else {
                    Result.failure(Exception("No token in refresh response"))
                }
            } else {
                val errorMsg = apiResponse?.message ?: parseError(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Refresh Token Error", e)
            Result.failure(networkFriendly(e))
        }
    }

    suspend fun getProfile(): Result<UserDto> {
        return try {
            val response = authService.getProfile()
            val apiResponse = response.body()
            if (response.isSuccessful && apiResponse?.data != null) {
                Result.success(apiResponse.data)
            } else {
                val errorMsg = apiResponse?.message ?: parseError(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Get Profile Error", e)
            Result.failure(networkFriendly(e))
        }
    }

    suspend fun updateProfile(username: String): Result<UserDto> {
        return try {
            val response = authService.updateProfile(mapOf("username" to username))
            val apiResponse = response.body()
            if (response.isSuccessful && apiResponse?.data != null) {
                Result.success(apiResponse.data)
            } else {
                val errorMsg = apiResponse?.message ?: parseError(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "Update Profile Error", e)
            Result.failure(networkFriendly(e))
        }
    }

    private fun parseError(errorJson: String?): String {
        if (errorJson.isNullOrBlank()) return "Lỗi kết nối Server"
        return try {
            val obj = JSONObject(errorJson)
            obj.optString("message", obj.optString("error", "Lỗi Server ($errorJson)"))
        } catch (e: Exception) {
            val lower = errorJson.lowercase()
            if (lower.contains("503") || lower.contains("service unavailable")) {
                "Lỗi 503: Server Auth hiện đang tắt (Hãy bật port 8081)."
            } else if (lower.contains("404") || lower.contains("not found")) {
                "Lỗi 404: Không tìm thấy đường dẫn đăng ký/đăng nhập."
            } else {
                "Lỗi phản hồi từ Server (Định dạng không hợp lệ)"
            }
        }
    }
}
