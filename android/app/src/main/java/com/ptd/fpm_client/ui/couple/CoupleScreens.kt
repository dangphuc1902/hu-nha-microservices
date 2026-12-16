package com.ptd.fpm_client.ui.couple

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ptd.fpm_client.data.remote.models.TransactionDto
import com.ptd.fpm_client.ui.auth.AuthViewModel
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import com.ptd.fpm_client.ui.profile.FamilyViewModel
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorIncome
import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale

private fun vnd(amount: Double): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " đ"

/** O nhap email + nut gui loi moi (dung o man bat dau va o Ví Đôi khi chua co nguoi ay). */
@Composable
private fun InviteForm(familyViewModel: FamilyViewModel, myName: String, onSent: () -> Unit = {}) {
    var email by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = email, onValueChange = { email = it; message = null },
            label = { Text("Email của người ấy") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                busy = true
                familyViewModel.invitePartner(email, myName) { err ->
                    busy = false
                    isError = err != null
                    message = err ?: "Đã gửi lời mời tới ${email.trim()}. Người ấy đăng nhập là thấy lời mời."
                    if (err == null) { email = ""; onSent() }
                }
            },
            enabled = !busy && email.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (busy) "Đang gửi..." else "Gửi lời mời") }
        message?.let {
            Text(it, color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Muc 6: buoc "Mời người ấy" ngay sau khi dang ky. Co the bo qua. */
@Composable
fun InvitePartnerScreen(familyViewModel: FamilyViewModel, authViewModel: AuthViewModel, onDone: () -> Unit) {
    val profile by authViewModel.userProfile.collectAsState()
    var sent by remember { mutableStateOf(false) }
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text("Mời người ấy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("Hũ Nhà dành cho hai người. Mời người ấy để cùng góp hũ chung và xem Ví Đôi. " +
                    "Bạn tự chọn giao dịch nào là Chung, Riêng hay Chỉ hiện tổng.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            InviteForm(familyViewModel, profile?.username ?: "", onSent = { sent = true })
            Spacer(Modifier.weight(1f))
            if (sent) Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Tiếp tục") }
            else TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Để sau") }
        }
    }
}

/** Muc 6: the loi moi tren Tong quan, chap nhan mot cham. An khi khong co loi moi. */
@Composable
fun InvitationsCard(familyViewModel: FamilyViewModel, email: String, onAccepted: () -> Unit = {}) {
    val invitations by familyViewModel.invitations.collectAsState()
    LaunchedEffect(email) { if (email.isNotBlank()) familyViewModel.loadInvitations(email) }
    val pending = invitations.filter { it.status == "PENDING" }
    if (pending.isEmpty()) return
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pending.forEach { inv ->
                Text("Bạn được mời vào ${inv.familyName ?: "một gia đình"}", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { familyViewModel.acceptInvitation(inv.id, email); onAccepted() }) { Text("Chấp nhận") }
                    TextButton(onClick = { familyViewModel.rejectInvitation(inv.id, email) }) { Text("Từ chối") }
                }
            }
        }
    }
}

/**
 * Muc 7: Ví Đôi. Hien hu chung, giao dich Chung cua nguoi ay (day du) va tong thu/chi cac giao dich
 * "Chỉ hiện tổng" cua nguoi ay. Giao dich Riêng khong bao gio co trong du lieu server tra ve.
 */
@Composable
fun CoupleScreen(
    financeViewModel: FinanceViewModel,
    familyViewModel: FamilyViewModel,
    authViewModel: AuthViewModel,
    onManageFamily: () -> Unit,
    onWalletClick: (Long) -> Unit
) {
    val overview by financeViewModel.coupleOverview.collectAsState()
    val error by financeViewModel.coupleError.collectAsState()
    val profile by authViewModel.userProfile.collectAsState()
    var month by remember { mutableStateOf(YearMonth.now()) }
    LaunchedEffect(month) { financeViewModel.loadCoupleOverview(month.toString()) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ví Đôi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = onManageFamily) { Text("Gia đình") }
            }
        }
        item { InvitationsCard(familyViewModel, profile?.email ?: "", onAccepted = { financeViewModel.loadCoupleOverview(month.toString()) }) }
        error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        val data = overview
        if (data != null && data.partner == null) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Chưa có người ấy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Mời người ấy bằng email để cùng dùng hũ chung.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        InviteForm(familyViewModel, profile?.username ?: "")
                    }
                }
            }
        }
        if (data?.partner != null) {
            val partnerName = data.partner.username ?: data.partner.email ?: "Người ấy"
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                    Text("Tháng ${month.monthValue}/${month.year}", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.now()) { Text("›") }
                }
            }
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Hũ chung", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (data.sharedWallets.isEmpty()) Text("Chưa có hũ chung. Tạo hũ mới và chọn gia đình để dùng chung.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        data.sharedWallets.forEach { w ->
                            Row(Modifier.fillMaxWidth()) {
                                TextButton(onClick = { onWalletClick(w.id) }, modifier = Modifier.weight(1f)) {
                                    Text(w.name, modifier = Modifier.fillMaxWidth())
                                }
                                Text(vnd(w.balance), modifier = Modifier.align(Alignment.CenterVertically), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$partnerName · Chỉ hiện tổng", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row { Text("Thu", Modifier.weight(1f)); Text(vnd(data.partnerTotalOnlyIncome), color = ColorIncome) }
                        Row { Text("Chi", Modifier.weight(1f)); Text(vnd(data.partnerTotalOnlyExpense), color = ColorExpense) }
                        Text("Người ấy chọn chỉ cho bạn xem tổng các giao dịch này.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Text("Giao dịch chung của $partnerName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            if (data.partnerTransactions.isEmpty()) {
                item { Text("Chưa có giao dịch chung trong tháng này.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(data.partnerTransactions, key = { it.id }) { tx -> PartnerTxRow(tx) }
        }
    }
}

@Composable
private fun PartnerTxRow(tx: TransactionDto) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tx.categoryName ?: "Khác", fontWeight = FontWeight.Medium)
            (tx.note ?: tx.description)?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(tx.transactionDate.take(10), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val income = tx.type == "INCOME"
        Text((if (income) "+" else "-") + vnd(tx.amount), color = if (income) ColorIncome else ColorExpense,
            fontWeight = FontWeight.SemiBold)
    }
}
