package com.ptd.fpm_client.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ptd.fpm_client.data.local.entities.Transaction
import com.ptd.fpm_client.data.local.entities.TransactionType
import com.ptd.fpm_client.data.local.entities.Wallet
import com.ptd.fpm_client.data.local.entities.WalletType
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.chartPalette
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

fun isInCurrentMonth(epochMillis: Long, now: Calendar = Calendar.getInstance()): Boolean {
    val date = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return date.get(Calendar.YEAR) == now.get(Calendar.YEAR) && date.get(Calendar.MONTH) == now.get(Calendar.MONTH)
}

private val vnd: NumberFormat = NumberFormat.getNumberInstance(Locale("vi", "VN"))
internal fun formatVnd(amount: Double): String = "${vnd.format(amount.toLong())} ₫"

private data class CategorySlice(val name: String, val amount: Double, val fraction: Float, val color: Color)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: FinanceViewModel,
    onWalletsClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onSeeAllTransactionsClick: () -> Unit,
    onBudgetsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onReportClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onAiChatClick: () -> Unit = {},
    onWalletClick: (Long) -> Unit = {},
    invitations: @Composable () -> Unit = {} // Muc 6: the loi moi vao gia dinh
) {
    val totalBalance by viewModel.totalBalance.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val wallets by viewModel.wallets.collectAsState()
    val pending by viewModel.pendingTransactions.collectAsState()

    val monthTransactions = remember(transactions) { transactions.filter { isInCurrentMonth(it.date) } }
    val monthlyIncome = monthTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val monthlyExpense = monthTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val monthLabel = remember { "Tháng ${Calendar.getInstance().get(Calendar.MONTH) + 1}" }

    val palette = chartPalette
    val slices = remember(monthTransactions, palette) {
        val expenses = monthTransactions.filter { it.type == TransactionType.EXPENSE }
        val total = expenses.sumOf { it.amount }
        if (total <= 0) emptyList() else {
            val byCategory = expenses.groupBy { it.category }
                .map { (name, items) -> name to items.sumOf { it.amount } }
                .sortedByDescending { it.second }
            val top = byCategory.take(4)
            val rest = byCategory.drop(4).sumOf { it.second }
            (top + if (rest > 0) listOf("Khác" to rest) else emptyList())
                .mapIndexed { i, (name, amount) ->
                    CategorySlice(name, amount, (amount / total).toFloat(), palette[i % palette.size])
                }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Hũ Nhà", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) },
                    actions = {
                        IconButton(onClick = onNotificationClick) {
                            Icon(Icons.Default.Notifications, contentDescription = "Thông báo")
                        }
                        IconButton(onClick = onProfileClick) {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Tôi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
                if (isSyncing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Đang đồng bộ" }
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SummaryCard(totalBalance, monthLabel, monthlyIncome, monthlyExpense)
            }

            // Muc 3: giao dich tu ghi cho xac nhan (an khi khong co)
            item { invitations() }

            if (pending.isNotEmpty()) item {
                com.ptd.fpm_client.ui.finance.PendingConfirmCard(viewModel)
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAction("Ví", Icons.Default.AccountBalanceWallet, onWalletsClick, Modifier.weight(1f))
                    QuickAction("Ngân sách", Icons.AutoMirrored.Filled.TrendingUp, onBudgetsClick, Modifier.weight(1f))
                    QuickAction("Báo cáo", Icons.Default.PieChart, onReportClick, Modifier.weight(1f))
                    if (com.ptd.fpm_client.FeatureFlags.AI) {
                        QuickAction("Trợ lý", Icons.Default.AutoAwesome, onAiChatClick, Modifier.weight(1f))
                    }
                }
            }

            item {
                SectionHeader("Ví của bạn", "Tất cả", onWalletsClick)
                Spacer(Modifier.height(8.dp))
                if (wallets.isEmpty()) {
                    EmptyCard("Chưa có ví nào. Thêm ví đầu tiên để bắt đầu ghi chép.")
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(wallets, key = { it.id }) { wallet ->
                            WalletCard(wallet, onClick = { onWalletClick(wallet.id) })
                        }
                    }
                }
            }

            item {
                SectionHeader("Chi tiêu $monthLabel".lowercase().replaceFirstChar { it.uppercase() }, "Báo cáo", onReportClick)
                Spacer(Modifier.height(8.dp))
                SpendingCard(slices, monthlyExpense)
            }

            item {
                SectionHeader("Giao dịch gần đây", "Xem tất cả", onSeeAllTransactionsClick)
                Spacer(Modifier.height(8.dp))
                if (transactions.isEmpty()) {
                    EmptyCard("Chưa có giao dịch. Bấm + để ghi khoản đầu tiên, hoặc bật tự ghi từ thông báo ngân hàng.")
                } else {
                    RecentTransactionsCard(transactions.take(5), wallets)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(total: Double, monthLabel: String, income: Double, expense: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Tổng số dư", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                formatVnd(total),
                style = MaterialTheme.typography.headlineLarge,
                color = if (total < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Text(monthLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row {
                FlowFigure("Thu", "+${formatVnd(income)}", ColorIncome, Icons.Default.ArrowDownward, Modifier.weight(1f))
                FlowFigure("Chi", "−${formatVnd(expense)}", ColorExpense, Icons.Default.ArrowUpward, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FlowFigure(label: String, value: String, color: Color, icon: ImageVector, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 72.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun EmptyCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}

@Composable
private fun WalletCard(wallet: Wallet, onClick: () -> Unit) {
    val shared = wallet.type == WalletType.SHARED || wallet.type == WalletType.FAMILY
    Card(
        onClick = onClick,
        modifier = Modifier.width(168.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AccountBalanceWallet, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.weight(1f))
                if (shared) {
                    Text(
                        "Chung",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(wallet.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                formatVnd(wallet.balance),
                style = MaterialTheme.typography.titleMedium,
                color = if (wallet.balance < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpendingCard(slices: List<CategorySlice>, totalExpense: Double) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        if (slices.isEmpty()) {
            Text(
                "Chưa có khoản chi nào trong tháng.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
            return@Card
        }
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    drawCircle(track, style = Stroke(stroke))
                    var start = -90f
                    slices.forEach { s ->
                        val sweep = s.fraction * 360f
                        // khe 2 do giua cac lat de phan biet lat cung sac do
                        drawArc(s.color, start + 1f, (sweep - 2f).coerceAtLeast(0.5f), false, style = Stroke(stroke, cap = StrokeCap.Butt))
                        start += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tổng chi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(compactVnd(totalExpense), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.width(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slices.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(s.color))
                        Spacer(Modifier.width(8.dp))
                        Text(s.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${(s.fraction * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** 3.364.000 -> "3,36 tr"; 15.000.000 -> "15 tr"; < 1 triệu -> "850 N". */
private fun compactVnd(amount: Double): String = when {
    amount >= 1_000_000_000 -> String.format(Locale("vi", "VN"), "%.2f tỷ", amount / 1_000_000_000).replace(",00", "")
    amount >= 1_000_000 -> String.format(Locale("vi", "VN"), "%.2f tr", amount / 1_000_000).replace(",00", "")
    amount >= 1_000 -> "${(amount / 1_000).toLong()} N"
    else -> "${amount.toLong()} ₫"
}

@Composable
private fun RecentTransactionsCard(items: List<Transaction>, wallets: List<Wallet>) {
    val dateFormat = remember { SimpleDateFormat("dd/MM", Locale("vi", "VN")) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        items.forEachIndexed { index, tx ->
            val income = tx.type == TransactionType.INCOME
            val walletName = wallets.find { it.id == tx.walletId }?.name ?: "Ví"
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            tx.category.trim().take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                },
                headlineContent = {
                    Text(tx.description.ifBlank { tx.category }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                supportingContent = {
                    Text("${tx.category} · $walletName · ${dateFormat.format(Date(tx.date))}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                trailingContent = {
                    Text(
                        (if (income) "+" else "−") + formatVnd(tx.amount),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (income) ColorIncome else ColorExpense
                    )
                }
            )
            if (index < items.lastIndex) {
                HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
