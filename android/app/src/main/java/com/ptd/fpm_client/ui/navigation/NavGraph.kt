package com.ptd.fpm_client.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ptd.fpm_client.data.repository.RemoteRepository
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.auth.LoginScreen
import com.ptd.fpm_client.ui.auth.RegisterScreen
import com.ptd.fpm_client.ui.budget.AddBudgetScreen
import com.ptd.fpm_client.ui.budget.BudgetScreen
import com.ptd.fpm_client.ui.dashboard.DashboardScreen
import com.ptd.fpm_client.ui.finance.AddTransactionScreen
import com.ptd.fpm_client.ui.finance.AddWalletScreen
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import com.ptd.fpm_client.ui.finance.TransactionHistoryScreen
import com.ptd.fpm_client.ui.finance.WalletListScreen
import com.ptd.fpm_client.ui.notification.NotificationScreen
import com.ptd.fpm_client.ui.notification.NotificationViewModel
import com.ptd.fpm_client.ui.notification.NotificationViewModelFactory
import com.ptd.fpm_client.ui.profile.ProfileScreen
import com.ptd.fpm_client.ui.report.ReportScreen
import com.ptd.fpm_client.ui.report.ReportViewModel
import com.ptd.fpm_client.ui.report.ReportViewModelFactory
import com.ptd.fpm_client.ui.settings.SettingsScreen
import com.ptd.fpm_client.ui.settings.SettingsViewModel
import com.ptd.fpm_client.ui.splash.SplashScreen

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object InvitePartner : Screen("invite_partner")
    object Main : Screen("main")             // ← New Central Hub
    
    // Sub-screens (still needed for full-screen navigation)
    object Wallets : Screen("wallets")
    object AddWallet : Screen("add_wallet")
    object AddTransaction : Screen("add_transaction")
    object EditTransaction : Screen("edit_transaction/{transactionId}")
    object Budgets : Screen("budgets")
    object AddBudget : Screen("add_budget")
    object Settings : Screen("settings")
    object Notifications : Screen("notifications")
    object ReceiptScanner : Screen("receipt_scanner")
    object Families : Screen("families")
    
    // New Advanced Screens
    object SharedWalletDetail : Screen("shared_wallet_detail/{walletId}")
    object WalletPermission : Screen("wallet_permission/{walletId}")
    object TransactionDetail : Screen("transaction_detail/{transactionId}")
    object TransactionSuccess : Screen("transaction_success/{amount}/{category}")
    object DetailedAnalytics : Screen("detailed_analytics")
}

@Composable
fun NavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    financeViewModel: FinanceViewModel,
    settingsViewModel: SettingsViewModel,
    remoteRepository: RemoteRepository,
    currentUserId: Long = 0L
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(navController = navController, viewModel = authViewModel)
        }
        composable(Screen.Login.route) {
            LoginScreen(navController = navController, viewModel = authViewModel)
        }
        composable(Screen.Register.route) {
            RegisterScreen(navController = navController, viewModel = authViewModel)
        }
        
        // Muc 6: buoc "Mời người ấy" sau khi dang ky
        composable(Screen.InvitePartner.route) {
            val familyViewModel: com.ptd.fpm_client.ui.profile.FamilyViewModel = viewModel(
                factory = com.ptd.fpm_client.ui.profile.FamilyViewModelFactory(remoteRepository)
            )
            com.ptd.fpm_client.ui.couple.InvitePartnerScreen(familyViewModel, authViewModel) {
                navController.navigate(Screen.Main.route) {
                    popUpTo(Screen.InvitePartner.route) { inclusive = true }
                }
            }
        }

        // --- MAIN APP FLOW (With Bottom Navigation) ---
        composable(Screen.Main.route) {
            val reportViewModel: ReportViewModel = viewModel(
                factory = ReportViewModelFactory(remoteRepository)
            )
            MainScreen(
                rootNavController = navController,
                authViewModel = authViewModel,
                financeViewModel = financeViewModel,
                reportViewModel = reportViewModel,
                remoteRepository = remoteRepository,
                onNavigateTo = { route -> navController.navigate(route) }
            )
        }

        // --- FULL SCREEN MODAL / FEATURE SCREENS ---
        composable(Screen.Wallets.route) {
            WalletListScreen(
                viewModel = financeViewModel,
                onAddWalletClick = { navController.navigate(Screen.AddWallet.route) },
                onWalletClick = { id -> navController.navigate("shared_wallet_detail/$id") }
            )
        }
        composable(Screen.AddWallet.route) {
            AddWalletScreen(
                viewModel = financeViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.AddTransaction.route) {
            AddTransactionScreen(
                viewModel = financeViewModel,
                onBackClick = { navController.popBackStack() },
                onScanReceiptClick = { navController.navigate(Screen.ReceiptScanner.route) },
                onTransactionSuccess = { amount, category ->
                    navController.navigate("transaction_success/$amount/$category") {
                        popUpTo(Screen.AddTransaction.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.EditTransaction.route) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getString("transactionId")?.toLongOrNull()
            AddTransactionScreen(
                viewModel = financeViewModel,
                onBackClick = { navController.popBackStack() },
                onScanReceiptClick = { navController.navigate(Screen.ReceiptScanner.route) },
                onTransactionSuccess = { _, _ -> navController.popBackStack() },
                editTransactionId = transactionId
            )
        }
        composable(Screen.Budgets.route) {
            BudgetScreen(
                viewModel = financeViewModel,
                onAddBudgetClick = { navController.navigate(Screen.AddBudget.route) }
            )
        }
        composable(Screen.AddBudget.route) {
            AddBudgetScreen(
                viewModel = financeViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.Notifications.route) {
            val notifViewModel: NotificationViewModel = viewModel(
                factory = NotificationViewModelFactory(remoteRepository, currentUserId)
            )
            NotificationScreen(
                viewModel = notifViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.ReceiptScanner.route) {
            com.ptd.fpm_client.ui.ai.ReceiptScannerScreen(
                viewModel = financeViewModel,
                // Ket qua quet dien san vao man them giao dich de nguoi dung kiem tra roi moi luu
                onConfirmTransaction = {
                    if (navController.previousBackStackEntry?.destination?.route == Screen.AddTransaction.route) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.AddTransaction.route) {
                            popUpTo(Screen.ReceiptScanner.route) { inclusive = true }
                        }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Screen.Families.route) {
            val familyViewModel: com.ptd.fpm_client.ui.profile.FamilyViewModel = viewModel(
                factory = com.ptd.fpm_client.ui.profile.FamilyViewModelFactory(remoteRepository)
            )
            com.ptd.fpm_client.ui.profile.FamilyManagementScreen(
                viewModel = familyViewModel,
                authViewModel = authViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.SharedWalletDetail.route) { backStackEntry ->
            val walletId = backStackEntry.arguments?.getString("walletId")?.toLongOrNull() ?: 0L
            com.ptd.fpm_client.ui.finance.SharedWalletDetailScreen(
                walletId = walletId,
                viewModel = financeViewModel,
                authViewModel = authViewModel,
                onBackClick = { navController.popBackStack() },
                onManagePermissionsClick = { id -> navController.navigate("wallet_permission/$id") }
            )
        }
        composable(Screen.WalletPermission.route) { backStackEntry ->
            val walletId = backStackEntry.arguments?.getString("walletId")?.toLongOrNull() ?: 0L
            com.ptd.fpm_client.ui.finance.WalletPermissionScreen(
                walletId = walletId,
                viewModel = financeViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(Screen.TransactionDetail.route) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getString("transactionId")?.toLongOrNull() ?: 0L
            com.ptd.fpm_client.ui.finance.TransactionDetailScreen(
                transactionId = transactionId,
                viewModel = financeViewModel,
                onBackClick = { navController.popBackStack() },
                onEditClick = { id -> navController.navigate("edit_transaction/$id") }
            )
        }
        composable(Screen.TransactionSuccess.route) { backStackEntry ->
            val amount = backStackEntry.arguments?.getString("amount")?.toDoubleOrNull() ?: 0.0
            val category = backStackEntry.arguments?.getString("category") ?: "Chi tiêu"
            com.ptd.fpm_client.ui.finance.TransactionSuccessScreen(
                amount = amount,
                categoryName = category,
                onDoneClick = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.DetailedAnalytics.route) {
            com.ptd.fpm_client.ui.report.DetailedAnalyticsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
