package com.ptd.fpm_client.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.DarkBackgroundStart
import com.ptd.fpm_client.ui.theme.PrimaryTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    onFamiliesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBackClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val userProfile by authViewModel.userProfile.collectAsState()

    var userName by remember { mutableStateOf("") }
    var userEmail by remember { mutableStateOf("") }
    var showChangePassword by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }

    if (showChangePassword) {
        com.ptd.fpm_client.ui.auth.ChangePasswordDialog(authViewModel, onDismiss = { showChangePassword = false })
    }
    if (showDeleteAccount) {
        com.ptd.fpm_client.ui.auth.DeleteAccountDialog(authViewModel,
            onDismiss = { showDeleteAccount = false },
            onDeleted = { showDeleteAccount = false; onLogoutClick() })
    }

    LaunchedEffect(userProfile) {
        userProfile?.let {
            userName = it.username
            userEmail = it.email
        }
    }

    var isEditing by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(DarkBackgroundStart, com.ptd.fpm_client.ui.theme.DarkBackgroundEnd)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Hồ sơ cá nhân", fontWeight = FontWeight.ExtraBold, color = com.ptd.fpm_client.ui.theme.TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    actions = {
                        IconButton(onClick = onSettingsClick) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glow-bordered profile avatar container
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(PrimaryTeal.copy(alpha = 0.2f), AccentPink.copy(alpha = 0.2f))
                            )
                        )
                        .border(
                            BorderStroke(
                                2.dp,
                                Brush.linearGradient(listOf(androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer, androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer))
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = com.ptd.fpm_client.ui.theme.TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (isEditing) {
                    GlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "Chỉnh sửa hồ sơ",
                                fontWeight = FontWeight.Bold,
                                color = com.ptd.fpm_client.ui.theme.TextPrimary,
                                fontSize = 16.sp
                            )
                            
                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                label = { Text("Tên hiển thị", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                                    unfocusedTextColor = com.ptd.fpm_client.ui.theme.TextPrimary,
                                    focusedBorderColor = PrimaryTeal,
                                    unfocusedBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)
                                )
                            )

                            OutlinedTextField(
                                value = userEmail,
                                onValueChange = {},
                                label = { Text("Địa chỉ Email (Cố định)", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f)) },
                                enabled = false,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f),
                                    disabledBorderColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f)
                                )
                            )

                            Button(
                                onClick = {
                                    authViewModel.updateProfile(userName)
                                    isEditing = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryTeal,
                                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Lưu thay đổi", fontWeight = FontWeight.Bold)
                            }
                            
                            TextButton(
                                onClick = { isEditing = false },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Hủy bỏ", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f))
                            }
                        }
                    }
                } else {
                    Text(
                        text = userName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = com.ptd.fpm_client.ui.theme.TextPrimary
                    )
                    Text(
                        text = userEmail,
                        fontSize = 14.sp,
                        color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f),
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(40.dp))

                    // Action buttons as beautiful glass-cards/buttons
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Gia đình của tôi row card
                        Button(
                            onClick = onFamiliesClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.06f),
                                contentColor = com.ptd.fpm_client.ui.theme.TextPrimary
                            ),
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.15f), com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.02f))
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.People, contentDescription = null, tint = PrimaryTeal)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "Quản lý nhóm gia đình",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = com.ptd.fpm_client.ui.theme.TextPrimary
                                )
                            }
                        }

                        // Edit Profile row card
                        Button(
                            onClick = { isEditing = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.06f),
                                contentColor = com.ptd.fpm_client.ui.theme.TextPrimary
                            ),
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.15f), com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.02f))
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = AccentPink)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "Chỉnh sửa thông tin",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = com.ptd.fpm_client.ui.theme.TextPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Muc 5: bao mat tai khoan
                        OutlinedButton(
                            onClick = { showChangePassword = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Đổi mật khẩu") }
                        Spacer(modifier = Modifier.height(12.dp))

                        // Logout button
                        Button(
                            onClick = onLogoutClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ColorExpense.copy(alpha = 0.15f),
                                contentColor = ColorExpense
                            ),
                            border = BorderStroke(1.dp, ColorExpense.copy(alpha = 0.3f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Đăng xuất tài khoản", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { showDeleteAccount = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Xóa tài khoản", color = ColorExpense) }
                    }
                }
            }
        }
    }
}
