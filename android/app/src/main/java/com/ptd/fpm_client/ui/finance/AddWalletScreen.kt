package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.local.entities.Wallet
import com.ptd.fpm_client.data.local.entities.WalletType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWalletScreen(
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(WalletType.CASH) }
    var initialBalance by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    // Muc 7: hu chung voi nguoi ay (vi gan voi gia dinh)
    val couple by viewModel.coupleOverview.collectAsState()
    var sharedWithPartner by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadCoupleOverview() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thêm ví", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên ví") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedType.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Loại ví") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    WalletType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.name) },
                            onClick = {
                                selectedType = type
                                expanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = initialBalance,
                onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) initialBalance = it },
                label = { Text("Số dư ban đầu") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                ),
                singleLine = true
            )

            val familyId = couple?.familyId
            if (familyId != null && couple?.partner != null) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Hũ chung với ${couple?.partner?.username ?: "người ấy"}")
                        Text("Cả hai cùng xem và ghi giao dịch vào hũ này.", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = sharedWithPartner, onCheckedChange = { sharedWithPartner = it })
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            saveError?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }

            Button(
                onClick = {
                    val balance = initialBalance.toDoubleOrNull() ?: 0.0
                    saving = true
                    saveError = null
                    viewModel.addWallet(Wallet(name = name, type = selectedType, balance = balance,
                        familyId = if (sharedWithPartner) couple?.familyId else null)) { err ->
                        saving = false
                        if (err == null) onBackClick() else saveError = err
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = name.isNotBlank() && !saving
            ) {
                Text(if (saving) "Đang lưu..." else "Lưu hũ", fontSize = 18.sp)
            }
        }
    }
}
