package com.ptd.fpm_client.di

import android.content.Context
import com.ptd.fpm_client.data.local.TokenManager
import com.ptd.fpm_client.data.local.dataStore
import com.ptd.fpm_client.data.remote.*
import com.ptd.fpm_client.data.remote.AuthService
import com.ptd.fpm_client.data.remote.TokenRefreshPolicy
import com.ptd.fpm_client.data.remote.BudgetApiService
import com.ptd.fpm_client.data.remote.UserService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.ptd.fpm_client.data.remote.models.RefreshTokenRequest
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    /**
     * BASE URL trỏ tới API Gateway.
     */
    // debug: IP LAN; release: domain HTTPS (xem buildTypes trong app/build.gradle.kts)
    const val BASE_URL = com.ptd.fpm_client.BuildConfig.BASE_URL

    val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Ban release khong ghi log request/response (co token, so tien, ghi chu)
        level = if (com.ptd.fpm_client.BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                else HttpLoggingInterceptor.Level.NONE
        // Khong in JWT ra logcat ke ca ban debug
        redactHeader("Authorization")
    }

    /**
     * JWT Auth Interceptor — tự động gắn Authorization header từ DataStore.
     */
    private fun buildAuthInterceptor(context: Context): Interceptor = Interceptor { chain ->
        val token = runBlocking {
            context.dataStore.data.first()[
                androidx.datastore.preferences.core.stringPreferencesKey("jwt_token")
            ]
        }
        val request = if (token != null) {
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            chain.request()
        }
        chain.proceed(request)
    }

    private fun buildAuthenticator(context: Context): Authenticator = Authenticator { _, response ->
        if (response.priorResponse != null) {
            return@Authenticator null
        }

        val path = response.request.url.encodedPath
        if (path.contains("auth/login") || path.contains("auth/register") || path.contains("auth/refresh") || path.contains("auth/google") || path.contains("auth/logout")) {
            return@Authenticator null
        }

        val tokenManager = TokenManager(context)

        // Refresh token chi dung duoc 1 lan: nhieu request cung nhan 401 thi chi mot request duoc refresh
        synchronized(refreshLock) {
            val storedToken = runBlocking { tokenManager.getToken().first() }
            val sentToken = response.request.header("Authorization")?.removePrefix("Bearer ")
            TokenRefreshPolicy.tokenToRetryWith(sentToken, storedToken)?.let { token ->
                return@Authenticator response.request.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            }

            val refreshToken = runBlocking { tokenManager.getRefreshToken().first() }

            if (refreshToken.isNullOrBlank()) {
                if (!storedToken.isNullOrBlank()) runBlocking { tokenManager.clearToken() }
                return@Authenticator null
            }

            val refreshResponse = runBlocking {
                try {
                    refreshAuthService.refreshToken(RefreshTokenRequest(refreshToken))
                } catch (e: Exception) {
                    null
                }
            }

            if (refreshResponse != null && refreshResponse.isSuccessful) {
                val authData = refreshResponse.body()?.data
                val newToken = authData?.accessToken ?: authData?.token
                val newRefreshToken = authData?.refreshToken ?: refreshToken
                val userId = authData?.user?.id ?: ""

                if (!newToken.isNullOrBlank()) {
                    runBlocking {
                        tokenManager.saveToken(newToken, newRefreshToken, userId)
                    }
                    return@Authenticator response.request.newBuilder()
                        .header("Authorization", "Bearer $newToken")
                        .build()
                }
            }

            // Xoa token -> MainActivity dua nguoi dung ve man dang nhap
            if (refreshResponse != null && TokenRefreshPolicy.isSessionRejected(refreshResponse.code())) {
                runBlocking { tokenManager.clearToken() }
            }

            null
        }
    }

    private val refreshLock = Any()

    // Client rieng: request dang cho trong Authenticator van chiem slot cua dispatcher,
    // goi refresh qua client chinh co the bi ket vi het slot.
    private val refreshAuthService: AuthService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(
                OkHttpClient.Builder()
                    .addInterceptor(loggingInterceptor)
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .build()
            )
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AuthService::class.java)
    }

    fun buildOkHttpClient(context: Context): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(buildAuthInterceptor(context))
            .addInterceptor(loggingInterceptor)
            .authenticator(buildAuthenticator(context))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

    fun buildRetrofit(context: Context): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(buildOkHttpClient(context))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

    // ──────────────────────────────────────
    // Service instances — khởi tạo lazy với context
    // ──────────────────────────────────────
    private var retrofit: Retrofit? = null

    fun initialize(context: Context) {
        retrofit = buildRetrofit(context.applicationContext)
    }

    private fun getRetrofit(): Retrofit =
        retrofit ?: throw IllegalStateException("NetworkModule.initialize(context) not called!")

    val authService: AuthService by lazy { getRetrofit().create(AuthService::class.java) }
    val familyService: FamilyService by lazy { getRetrofit().create(FamilyService::class.java) }
    val walletService: WalletService by lazy { getRetrofit().create(WalletService::class.java) }
    val transactionService: TransactionService by lazy { getRetrofit().create(TransactionService::class.java) }
    val reportingService: ReportingService by lazy { getRetrofit().create(ReportingService::class.java) }
    val notificationService: NotificationApiService by lazy { getRetrofit().create(NotificationApiService::class.java) }
    val ocrService: OcrApiService by lazy { getRetrofit().create(OcrApiService::class.java) }
    val aiService: AiApiService by lazy { getRetrofit().create(AiApiService::class.java) }
    val budgetService: BudgetApiService by lazy { getRetrofit().create(BudgetApiService::class.java) }
    val userService: UserService by lazy { getRetrofit().create(UserService::class.java) }

    val remoteRepository: com.ptd.fpm_client.data.repository.RemoteRepository by lazy {
        com.ptd.fpm_client.data.repository.RemoteRepository(
            // SỬA TẠI ĐÂY: Loại bỏ authService vì RemoteRepository không yêu cầu nó trong constructor
            familyService,
            walletService,
            transactionService,
            reportingService,
            notificationService,
            ocrService,
            aiService,
            budgetService,
            userService
        )
    }
}
