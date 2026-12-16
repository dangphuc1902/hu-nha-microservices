package com.ptd.fpm_client.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ptd.fpm_client.data.repository.RemoteRepository
import com.ptd.fpm_client.ui.ai.AiAssistantScreen
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.dashboard.DashboardScreen
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import com.ptd.fpm_client.ui.finance.TransactionHistoryScreen
import com.ptd.fpm_client.ui.profile.FamilyManagementScreen
import com.ptd.fpm_client.ui.profile.FamilyViewModel
import com.ptd.fpm_client.ui.profile.FamilyViewModelFactory
import com.ptd.fpm_client.ui.profile.ProfileScreen
import com.ptd.fpm_client.ui.report.ReportScreen
import com.ptd.fpm_client.ui.report.ReportViewModel
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.DarkBackgroundStart
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorTransfer

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Home : BottomNavItem("home", Icons.Default.Home, "Trang chủ")
    object History : BottomNavItem("history", Icons.Default.ReceiptLong, "Giao dịch")
    object QuickAdd : BottomNavItem("quick_add_placeholder", Icons.Default.Add, "Thêm")
    object Family : BottomNavItem("family", Icons.Default.People, "Ví Đôi")
    object Report : BottomNavItem("report", Icons.Default.BarChart, "Báo cáo")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    rootNavController: androidx.navigation.NavHostController,
    authViewModel: AuthViewModel,
    financeViewModel: FinanceViewModel,
    reportViewModel: ReportViewModel,
    remoteRepository: RemoteRepository,
    onNavigateTo: (String) -> Unit
) {
    val navController = rememberNavController()
    var showBottomSheet by remember { mutableStateOf(false) }

    val items = listOf(
        BottomNavItem.Home,
        BottomNavItem.History,
        BottomNavItem.QuickAdd,
        BottomNavItem.Family,
        BottomNavItem.Report
    )

    // Instantiate FamilyViewModel locally inside MainScreen to feed the Family tab
    val familyViewModel: FamilyViewModel = viewModel(
        factory = FamilyViewModelFactory(remoteRepository)
    )

    Scaffold(
        bottomBar = {
            // NavigationBar chuan Material 3; "Them" o giua nhu cac app thu chi quen thuoc (Money Lover, MISA)
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                items.forEach { item ->
                    if (item == BottomNavItem.QuickAdd) {
                        NavigationBarItem(
                            selected = false,
                            onClick = {
                                // MVP chua co AI/OCR: nut + mo thang man ghi tay
                                if (com.ptd.fpm_client.FeatureFlags.AI || com.ptd.fpm_client.FeatureFlags.OCR) showBottomSheet = true
                                else onNavigateTo(Screen.AddTransaction.route)
                            },
                            icon = {
                                Box(
                                    Modifier.size(width = 56.dp, height = 40.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Thêm giao dịch", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            },
                            label = { Text(item.label) }
                        )
                    } else {
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Home.route,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(BottomNavItem.Home.route) {
                DashboardScreen(
                    viewModel = financeViewModel,
                    onWalletsClick = { onNavigateTo(Screen.Wallets.route) },
                    onAddTransactionClick = { onNavigateTo(Screen.AddTransaction.route) },
                    onSeeAllTransactionsClick = {
                        navController.navigate(BottomNavItem.History.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onBudgetsClick = { onNavigateTo(Screen.Budgets.route) },
                    onProfileClick = {
                        // Switch to Report & Me tab, specifically the "Tôi" section
                        navController.navigate(BottomNavItem.Report.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onReportClick = {
                        navController.navigate(BottomNavItem.Report.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNotificationClick = { onNavigateTo(Screen.Notifications.route) },
                    onAiChatClick = {
                        navController.navigate("ai") {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onWalletClick = { id -> rootNavController.navigate("shared_wallet_detail/$id") },
                    invitations = {
                        val profile by authViewModel.userProfile.collectAsState()
                        com.ptd.fpm_client.ui.couple.InvitationsCard(familyViewModel, profile?.email ?: "")
                    }
                )
            }
            composable(BottomNavItem.History.route) {
                TransactionHistoryScreen(
                    viewModel = financeViewModel,
                    onBackClick = { navController.popBackStack() },
                    onTransactionClick = { id -> rootNavController.navigate("transaction_detail/$id") }
                )
            }
            composable(BottomNavItem.Family.route) {
                // Muc 7: tab Ví Đôi; quan ly gia dinh chi tiet o man Families
                com.ptd.fpm_client.ui.couple.CoupleScreen(
                    financeViewModel = financeViewModel,
                    familyViewModel = familyViewModel,
                    authViewModel = authViewModel,
                    onManageFamily = { onNavigateTo(Screen.Families.route) },
                    onWalletClick = { id -> rootNavController.navigate("shared_wallet_detail/$id") }
                )
            }
            composable(BottomNavItem.Report.route) {
                // Wrapper displaying Báo Cáo or Tôi tab switcher
                var selectedSubTab by remember { mutableStateOf(0) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = selectedSubTab,
                        containerColor = MaterialTheme.colorScheme.background
                    ) {
                        Tab(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, text = { Text("Báo cáo") })
                        Tab(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, text = { Text("Tài khoản") })
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (selectedSubTab == 0) {
                            ReportScreen(
                                viewModel = reportViewModel,
                                onBackClick = { navController.popBackStack() }
                            )
                        } else {
                            ProfileScreen(
                                authViewModel = authViewModel,
                                onFamiliesClick = {
                                    navController.navigate(BottomNavItem.Family.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onSettingsClick = { onNavigateTo(Screen.Settings.route) },
                                onBackClick = { navController.popBackStack() },
                                onLogoutClick = {
                                    authViewModel.logout()
                                    rootNavController.navigate(Screen.Login.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
            composable("ai") {
                AiAssistantScreen(
                    viewModel = financeViewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }

    // Modal Bottom Sheet: "Thêm giao dịch nhanh" with glassmorphic cards
    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer,
            dragHandle = { BottomSheetDefaults.DragHandle(color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f)) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Thêm giao dịch nhanh",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary
                )
                Text(
                    text = if (com.ptd.fpm_client.FeatureFlags.AI) "Hãy để AI hoặc camera hỗ trợ bạn nhập liệu một chạm"
                           else "Chụp hóa đơn để tự điền, hoặc nhập tay",
                    fontSize = 13.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (com.ptd.fpm_client.FeatureFlags.AI) Box(modifier = Modifier.weight(1f)) {
                        QuickActionCard(
                            title = "Nói chuyện với AI",
                            subtitle = "Ghi âm giọng nói (NLP)",
                            icon = Icons.Default.Mic,
                            color = PrimaryTeal,
                            onClick = {
                                showBottomSheet = false
                                navController.navigate("ai")
                            }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        QuickActionCard(
                            title = "Quét hóa đơn",
                            subtitle = "Nhận diện bằng OCR",
                            icon = Icons.Default.CameraAlt,
                            color = AccentPink,
                            onClick = {
                                showBottomSheet = false
                                onNavigateTo(Screen.ReceiptScanner.route)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        QuickActionCard(
                            title = "Nhập tay",
                            subtitle = "Sử dụng bàn phím số",
                            icon = Icons.Default.Keyboard,
                            color = ColorTransfer,
                            onClick = {
                                showBottomSheet = false
                                onNavigateTo(Screen.AddTransaction.route)
                            }
                        )
                    }
                    if (com.ptd.fpm_client.FeatureFlags.AI) Box(modifier = Modifier.weight(1f)) {
                        QuickActionCard(
                            title = "Gợi ý thông minh",
                            subtitle = "AI tự động đề xuất",
                            icon = Icons.Default.AutoAwesome,
                            color = ColorIncome,
                            onClick = {
                                showBottomSheet = false
                                navController.navigate("ai")
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f)
        ),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.15f),
                    com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.02f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)
                )
            }
        }
    }
}
