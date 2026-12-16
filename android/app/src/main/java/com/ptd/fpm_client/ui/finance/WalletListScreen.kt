package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.local.entities.Wallet
import com.ptd.fpm_client.data.local.entities.WalletType
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ptd.fpm_client.data.remote.models.WalletPermissionDto
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletListScreen(
    viewModel: FinanceViewModel,
    onAddWalletClick: () -> Unit,
    onWalletClick: (Long) -> Unit = {}
) {
    val wallets by viewModel.wallets.collectAsState()
    var showShareSheet by remember { mutableStateOf(false) }
    var selectedWallet by remember { mutableStateOf<Wallet?>(null) }
    val sheetState = rememberModalBottomSheetState()
    var pendingDelete by remember { mutableStateOf<Wallet?>(null) }

    pendingDelete?.let { wallet ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Xóa ví \"${wallet.name}\"?") },
            text = { Text("Không thể hoàn tác thao tác này.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteWallet(wallet)
                    pendingDelete = null
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Hủy") }
            }
        )
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("Ví của tôi", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddWalletClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Wallet")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(wallets) { wallet ->
                WalletItem(
                    wallet = wallet,
                    onToggleActive = { viewModel.toggleWalletActive(wallet) },
                    onDelete = { pendingDelete = wallet },
                    onShareClick = {
                        selectedWallet = wallet
                        viewModel.loadSharedUsers(wallet.id)
                        showShareSheet = true
                    },
                    onClick = { onWalletClick(wallet.id) }
                )
            }
        }
    }

    if (showShareSheet && selectedWallet != null) {
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            WalletShareBottomSheet(
                wallet = selectedWallet!!,
                viewModel = viewModel,
                onDismiss = { showShareSheet = false }
            )
        }
    }
}

@Composable
fun WalletShareBottomSheet(
    wallet: Wallet,
    viewModel: FinanceViewModel,
    onDismiss: () -> Unit
) {
    val sharedUsers by viewModel.sharedUsers.collectAsState()
    var targetUserId by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
    ) {
        Text(
            text = "Share Wallet: ${wallet.name}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Collaborate with family members or friends by sharing access.",
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // --- ADD USER SECTION ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = targetUserId,
                onValueChange = { targetUserId = it },
                label = { Text("Email người nhận") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (android.util.Patterns.EMAIL_ADDRESS.matcher(targetUserId.trim()).matches()) {
                        viewModel.shareWallet(wallet.id, targetUserId)
                        targetUserId = ""
                    }
                },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Users with Access",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (sharedUsers.isEmpty()) {
            Text(
                text = "No one has access yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
        } else {
            for (permission in sharedUsers) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("User ID: ${permission.userId}", fontWeight = FontWeight.Medium)
                        Text(
                            text = "Access: ${permission.permissionLevel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewModel.removeShare(wallet.id, permission.userId) }) {
                        Icon(
                            Icons.Default.RemoveCircleOutline,
                            contentDescription = "Remove Access",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun WalletItem(
    wallet: Wallet,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onShareClick: () -> Unit,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (wallet.isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = getWalletIcon(wallet.type),
                    contentDescription = null,
                    tint = if (wallet.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wallet.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (wallet.isActive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = if (wallet.familyId != null) "Family Wallet" else if (wallet.type == WalletType.SHARED) "Shared Wallet" else wallet.type.name,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                val balanceFormatted = String.format(Locale.getDefault(), "%.2f", wallet.balance)
                Text(
                    text = "$" + balanceFormatted,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        wallet.balance < 0 -> MaterialTheme.colorScheme.error // hu am (cach A)
                        wallet.isActive -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                )
            }
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 0.5.dp)
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = wallet.isActive,
                        onCheckedChange = onToggleActive,
                        scale = 0.8f // Custom scaling if needed, but Switch is fine
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (wallet.isActive) "Active" else "Inactive",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShareClick) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share Wallet",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Wallet",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

// Helper for Switch scaling since M3 Switch doesn't have scale property directly in constructor
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = 1f
) {
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.height(24.dp) // Basic height constraint
    )
}

fun getWalletIcon(type: WalletType): ImageVector {
    return when (type) {
        WalletType.CASH -> Icons.Default.Payments
        WalletType.CARD -> Icons.Default.CreditCard
        WalletType.BANK -> Icons.Default.AccountBalance
        WalletType.SHARED -> Icons.Default.Group
        WalletType.FAMILY -> Icons.Default.Diversity3
    }
}
