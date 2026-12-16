package com.ptd.fpm_client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import com.ptd.fpm_client.data.local.AppDatabase
import com.ptd.fpm_client.data.local.SettingsManager
import com.ptd.fpm_client.data.local.TokenManager
import com.ptd.fpm_client.data.repository.AuthRepository
import com.ptd.fpm_client.data.repository.FinanceRepository
import com.ptd.fpm_client.data.repository.RemoteRepository
import com.ptd.fpm_client.di.NetworkModule
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.auth.AuthViewModelFactory
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import com.ptd.fpm_client.ui.finance.FinanceViewModelFactory
import com.ptd.fpm_client.ui.navigation.NavGraph
import com.ptd.fpm_client.ui.settings.SettingsViewModel
import com.ptd.fpm_client.ui.settings.SettingsViewModelFactory
import com.ptd.fpm_client.ui.theme.Fpm_clientTheme
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Muc 3: gui not giao dich ngan hang con trong hang doi (mat mang luc nhan thong bao)
        com.ptd.fpm_client.data.local.BankTxSyncWorker.schedule(applicationContext)
        enableEdgeToEdge()
        setContent {
            Fpm_clientTheme {
                val context = LocalContext.current
                val navController = rememberNavController()
                val scope = rememberCoroutineScope()

                // --- QUYEN: chi xin SAU khi nguoi dung doc man giai thich (Tang 0, chinh sach Play) ---
                // Truoc day: vua mo app (ca khi chua dang nhap) la xin quyen SMS va nhay sang Cai dat ngay.
                val prefs = remember { context.getSharedPreferences("fpm_onboarding", android.content.Context.MODE_PRIVATE) }
                var showBankDialog by remember { mutableStateOf(false) }
                val openListenerSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { _ -> openListenerSettings() }

                // Manual DI
                NetworkModule.initialize(applicationContext)
                val remoteRepository = RemoteRepository(
                    NetworkModule.familyService,
                    NetworkModule.walletService,
                    NetworkModule.transactionService,
                    NetworkModule.reportingService,
                    NetworkModule.notificationService,
                    NetworkModule.ocrService,
                    NetworkModule.aiService,
                    NetworkModule.budgetService,
                    NetworkModule.userService
                )

                val tokenManager = TokenManager(applicationContext)
                val authRepository = AuthRepository(NetworkModule.authService, tokenManager)
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModelFactory(authRepository)
                )

                val database = AppDatabase.getDatabase(applicationContext)
                val financeRepository = FinanceRepository(database.walletDao(), database.transactionDao(), database.budgetDao())
                val financeViewModel: FinanceViewModel = viewModel(
                    factory = FinanceViewModelFactory(financeRepository, remoteRepository)
                )

                // --- ĐĂNG KÝ FCM TOKEN ---
                LaunchedEffect(Unit) {
                    scope.launch {
                        try {
                            val userIdStr = tokenManager.getUserId().first()
                            userIdStr?.let { id ->
                                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        val token = task.result
                                        if (BuildConfig.DEBUG) android.util.Log.d("FCM", "App Start Token: ${token.take(8)}…")
                                        scope.launch {
                                            try {
                                                remoteRepository.registerFcmToken(id.toLong(), android.os.Build.MODEL, token)
                                            } catch (e: Exception) {
                                                android.util.Log.e("FCM", "Lỗi đăng ký token", e)
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("MainActivity", "Lỗi lấy UserId", e)
                        }
                    }
                }

                // "__loading__" = DataStore chua doc xong. Khong duoc coi la "da dang xuat",
                // neu khong se xoa sach Room moi lan mo app.
                val currentUserIdStr by tokenManager.getUserId().collectAsState(initial = "__loading__")
                val isUserIdLoading = currentUserIdStr == "__loading__"
                val currentUserId = if (isUserIdLoading) 0L else currentUserIdStr?.toLongOrNull() ?: 0L

                // Da dang nhap roi token bi xoa (het phien hoac dang xuat) -> ve man dang nhap
                var wasLoggedIn by remember { mutableStateOf(false) }

                LaunchedEffect(currentUserId, isUserIdLoading) {
                    if (isUserIdLoading) return@LaunchedEffect
                    if (currentUserId != 0L) {
                        wasLoggedIn = true
                        financeViewModel.syncFromServer()
                    } else {
                        if (wasLoggedIn) {
                            wasLoggedIn = false
                            navController.navigate(com.ptd.fpm_client.ui.navigation.Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            try {
                                database.clearAllTables()
                            } catch (e: Exception) {
                                android.util.Log.e("MainActivity", "Error clearing local database", e)
                            }
                        }
                    }
                }

                // Hien man giai thich 1 lan sau khi dang nhap, neu chua cap quyen doc thong bao
                LaunchedEffect(currentUserId) {
                    if (currentUserId != 0L && !isNotificationServiceEnabled(context) &&
                        !prefs.getBoolean("bank_dialog_answered", false)) {
                        showBankDialog = true
                    }
                }
                if (showBankDialog) {
                    com.ptd.fpm_client.ui.onboarding.BankAccessDialog(
                        onAllow = {
                            showBankDialog = false
                            prefs.edit().putBoolean("bank_dialog_answered", true).apply()
                            val perms = mutableListOf<String>()
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                perms.add(Manifest.permission.POST_NOTIFICATIONS) // de nhan canh bao hu am / vuot ngan sach
                            }
                            if (perms.isEmpty()) openListenerSettings() else permissionLauncher.launch(perms.toTypedArray())
                        },
                        onLater = {
                            showBankDialog = false
                            prefs.edit().putBoolean("bank_dialog_answered", true).apply()
                        }
                    )
                }

                val settingsManager = SettingsManager(applicationContext)
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModelFactory(settingsManager, remoteRepository)
                )

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        NavGraph(
                            navController = navController,
                            authViewModel = authViewModel,
                            financeViewModel = financeViewModel,
                            settingsViewModel = settingsViewModel,
                            remoteRepository = remoteRepository,
                            currentUserId = currentUserId
                        )
                    }
                }
            }
        }
    }

    private fun isNotificationServiceEnabled(context: android.content.Context): Boolean {
        val pkgName = context.packageName
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        if (!flat.isNullOrEmpty()) {
            val names = flat.split(":")
            for (name in names) {
                val cn = android.content.ComponentName.unflattenFromString(name)
                if (cn != null && cn.packageName == pkgName) {
                    return true
                }
            }
        }
        return false
    }
}
