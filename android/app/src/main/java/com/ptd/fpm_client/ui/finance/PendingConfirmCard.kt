package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ptd.fpm_client.data.local.entities.Wallet
import com.ptd.fpm_client.data.remote.models.TransactionDto
import java.text.NumberFormat
import java.util.Locale

private val CATEGORIES = listOf("Food", "Transport", "Shopping", "Bills", "Entertainment", "Health", "Education", "Other")

private fun vnd(amount: Double): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " đ"

/**
 * Muc 3: giao dich tu ghi tu thong bao ngan hang cho xac nhan.
 * "Đúng rồi" xac nhan mot cham; "Sửa" cho chon hu, danh muc, muc hien thi truoc khi xac nhan.
 */
@Composable
fun PendingConfirmCard(viewModel: FinanceViewModel, modifier: Modifier = Modifier) {
    val pending by viewModel.pendingTransactions.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    var editing by remember { mutableStateOf<TransactionDto?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<Long?>(null) }
    if (pending.isEmpty()) return

    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Chờ xác nhận (${pending.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Tự ghi từ thông báo ngân hàng. Kiểm tra lại hũ và danh mục.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            pending.take(3).forEach { tx ->
                val walletName = wallets.find { it.id == tx.walletId }?.name ?: tx.walletName ?: "Hũ"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text((if (tx.type == "INCOME") "+" else "-") + vnd(tx.amount), fontWeight = FontWeight.SemiBold)
                        Text("$walletName · ${tx.categoryName ?: "Chưa có danh mục"}",
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        (tx.note ?: tx.description)?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    TextButton(onClick = { editing = tx }, enabled = busyId == null) { Text("Sửa") }
                    Button(onClick = {
                        busyId = tx.id
                        viewModel.confirmPending(tx) { err -> busyId = null; error = err }
                    }, enabled = busyId == null) { Text(if (busyId == tx.id) "..." else "Đúng rồi") }
                }
            }
            if (pending.size > 3) Text("và ${pending.size - 3} giao dịch khác", style = MaterialTheme.typography.bodySmall)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }

    editing?.let { tx ->
        ConfirmSheet(tx, wallets, onDismiss = { editing = null }) { walletId, category, visibility ->
            busyId = tx.id
            viewModel.confirmPending(tx, walletId, category, visibility) { err ->
                busyId = null
                error = err
                if (err == null) editing = null
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmSheet(
    tx: TransactionDto,
    wallets: List<Wallet>,
    onDismiss: () -> Unit,
    onConfirm: (walletId: Long, category: String?, visibility: String) -> Unit
) {
    var walletId by remember { mutableLongStateOf(tx.walletId) }
    var category by remember { mutableStateOf(tx.categoryName) }
    var visibility by remember { mutableStateOf(tx.visibility ?: "SHARED") }
    var walletOpen by remember { mutableStateOf(false) }
    var categoryOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Xác nhận " + vnd(tx.amount), style = MaterialTheme.typography.titleLarge)

            ExposedDropdownMenuBox(expanded = walletOpen, onExpandedChange = { walletOpen = it }) {
                OutlinedTextField(
                    value = wallets.find { it.id == walletId }?.name ?: tx.walletName ?: "Hũ",
                    onValueChange = {}, readOnly = true, label = { Text("Hũ") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(walletOpen) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = walletOpen, onDismissRequest = { walletOpen = false }) {
                    wallets.forEach { w ->
                        DropdownMenuItem(text = { Text(w.name) }, onClick = { walletId = w.id; walletOpen = false })
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = categoryOpen, onExpandedChange = { categoryOpen = it }) {
                OutlinedTextField(
                    value = category ?: "Chưa có danh mục",
                    onValueChange = {}, readOnly = true, label = { Text("Danh mục") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryOpen) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = categoryOpen, onDismissRequest = { categoryOpen = false }) {
                    CATEGORIES.forEach { c ->
                        DropdownMenuItem(text = { Text(c) }, onClick = { category = c; categoryOpen = false })
                    }
                }
            }

            VisibilitySelector(value = visibility, onChange = { visibility = it }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = { onConfirm(walletId, category?.takeIf { it != tx.categoryName }, visibility) },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Xác nhận") }
        }
    }
}
