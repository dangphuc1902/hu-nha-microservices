package com.ptd.fpm_client.ui.report

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.remote.models.BudgetComparisonDto
import com.ptd.fpm_client.data.remote.models.ChartDataResponse
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.theme.DarkBackgroundStart
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorTransfer
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: ReportViewModel,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val spendingChart by viewModel.spendingChart.collectAsState()
    val trendsChart by viewModel.trendsChart.collectAsState()
    val budgetComparison by viewModel.budgetComparison.collectAsState()
    val selectedMonth by viewModel.selectedYearMonth.collectAsState()

    // Load khi vào màn hình
    LaunchedEffect(Unit) { viewModel.loadAll() }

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
                    title = {
                        Text(
                            text = "Báo Cáo Tài Chính",
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ptd.fpm_client.ui.theme.TextPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.Default.ArrowBack, "Back", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.exportPdf() }) {
                            Icon(Icons.Default.PictureAsPdf, "Báo cáo PDF", tint = AccentPink)
                        }
                        IconButton(onClick = { viewModel.exportExcel() }) {
                            Icon(Icons.Default.Description, "Báo cáo Excel", tint = ColorIncome)
                        }
                        IconButton(onClick = { viewModel.loadAll() }) {
                            Icon(Icons.Default.Refresh, "Refresh", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item { Spacer(Modifier.height(4.dp)) }

                // ── Loading / Error banner ──
                if (uiState is ReportUiState.Loading) {
                    item {
                        LinearProgressIndicator(
                            color = PrimaryTeal,
                            trackColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (uiState is ReportUiState.Error) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = ColorExpense.copy(alpha = 0.15f)
                            ),
                            border = BorderStroke(1.dp, ColorExpense.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠️ ${(uiState as ReportUiState.Error).message}",
                                modifier = Modifier.padding(12.dp),
                                color = ColorExpense,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // ── Section 1: Chi tiêu theo danh mục (Pie) ──
                item {
                    SectionTitle("🍰 Chi Tiêu Theo Danh Mục")
                    if (spendingChart != null && spendingChart!!.labels.isNotEmpty()) {
                        GlassCard {
                            SpendingCategorySection(spendingChart!!)
                        }
                    } else {
                        EmptyState("Không có dữ liệu chi tiêu cho tháng $selectedMonth")
                    }
                }

                // ── Section 2: Xu hướng (Line Chart) ──
                item {
                    SectionTitle("📈 Xu Hướng 6 Tháng Gần Nhất")
                    if (trendsChart != null && trendsChart!!.labels.isNotEmpty()) {
                        GlassCard {
                            TrendsSection(trendsChart!!)
                        }
                    } else {
                        EmptyState("Chưa đủ dữ liệu để hiển thị xu hướng")
                    }
                }

                // ── Section 3: Budget vs Thực tế ──
                item {
                    SectionTitle("🎯 Ngân Sách vs Thực Tế")
                }
                if (budgetComparison.isEmpty()) {
                    item { EmptyState("Chưa thiết lập ngân sách cho tháng này") }
                } else {
                    items(budgetComparison) { item ->
                        BudgetComparisonCard(item)
                    }
                }

                // --- XỬ LÝ TRẠNG THÁI EXPORT ---
                if (uiState is ReportUiState.ExportReady) {
                    val state = uiState as ReportUiState.ExportReady
                    item {
                        LaunchedEffect(state) {
                            viewModel.resetState()
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ColorIncome.copy(alpha = 0.15f)),
                            border = BorderStroke(1.dp, ColorIncome.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                        ) {
                            Text(
                                text = "🎉 Đã xuất báo cáo ${state.format} thành công! Vui lòng kiểm tra thư mục Download.",
                                modifier = Modifier.padding(12.dp),
                                color = ColorIncome,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

// ─────────────────────────────────────────────
// Spending Categories (manual pie representation)
// ─────────────────────────────────────────────
@Composable
fun SpendingCategorySection(chart: ChartDataResponse) {
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    val amounts = chart.datasets.firstOrNull()?.data ?: emptyList()
    val total = amounts.sumOf { it }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        chart.labels.forEachIndexed { index, label ->
            val amount = amounts.getOrElse(index) { 0.0 }
            val pct = if (total > 0) (amount / total * 100).toFloat() else 0f
            val colorHex = chart.datasets.firstOrNull()?.backgroundColor?.getOrElse(index) { "#6C757D" } ?: "#6C757D"
            val color = runCatching {
                val hex = colorHex.trimStart('#')
                Color(android.graphics.Color.parseColor("#$hex"))
            }.getOrElse { Color.Gray }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Medium)
                    Text(
                        text = "${formatter.format(amount.toLong())} đ (${String.format("%.1f", pct)}%)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryTeal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                // Progress bar
                LinearProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = color,
                    trackColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.08f)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Trends Line Chart
// ─────────────────────────────────────────────
@Composable
fun TrendsSection(chart: ChartDataResponse) {
    val incomeData = chart.datasets.getOrNull(0)?.data ?: emptyList()
    val expenseData = chart.datasets.getOrNull(1)?.data ?: emptyList()

    val modelProducer = remember { CartesianChartModelProducer() }

    LaunchedEffect(chart) {
        modelProducer.runTransaction {
            lineSeries {
                if (incomeData.isNotEmpty()) series(incomeData.map { it.toFloat() })
                if (expenseData.isNotEmpty()) series(expenseData.map { it.toFloat() })
            }
        }
    }

    Column {
        // Legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            LegendDot(ColorIncome, "Thu nhập")
            LegendDot(ColorExpense, "Chi tiêu")
        }
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.02f))
                .border(BorderStroke(0.5.dp, com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f)), RoundedCornerShape(16.dp))
        ) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(),
                    bottomAxis = HorizontalAxis.rememberBottom(),
                ),
                modelProducer = modelProducer,
                modifier = Modifier.padding(12.dp)
            )
        }
        
        Spacer(Modifier.height(8.dp))
        
        // Month labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            chart.labels.take(6).forEach { month ->
                Text(
                    text = month.takeLast(5), // "03-25"
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Budget Comparison Card
// ─────────────────────────────────────────────
@Composable
fun BudgetComparisonCard(item: BudgetComparisonDto) {
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    val statusColor = when (item.status) {
        "OVER_BUDGET" -> ColorExpense
        "CRITICAL"    -> com.ptd.fpm_client.ui.theme.ColorWarning
        "WARNING"     -> com.ptd.fpm_client.ui.theme.ColorWarning
        "ON_TRACK"    -> ColorIncome
        else          -> com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f) // NO_BUDGET
    }
    val statusLabel = when (item.status) {
        "OVER_BUDGET" -> "🔴 Vượt ngân sách"
        "CRITICAL"    -> "🟠 Nguy hiểm"
        "WARNING"     -> "🟡 Cảnh báo"
        "ON_TRACK"    -> "🟢 Ổn định"
        else          -> "⚪ Chưa đặt NS"
    }
    val progressPct = ((item.usagePercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()

    GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.categoryName,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary
                )
                Text(
                    text = statusLabel,
                    fontSize = 11.sp,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            if (item.budgetLimit > 0) {
                LinearProgressIndicator(
                    progress = { progressPct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = statusColor,
                    trackColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.08f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Đã dùng: ${formatter.format(item.actualSpending.toLong())} đ",
                        fontSize = 12.sp,
                        color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "Hạn mức: ${formatter.format(item.budgetLimit.toLong())} đ",
                        fontSize = 12.sp,
                        color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f)
                    )
                }
                
                if (item.usagePercent != null) {
                    Text(
                        text = "${String.format("%.1f", item.usagePercent)}% • Còn lại: ${formatter.format(item.difference.toLong())} đ",
                        fontSize = 12.sp,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "Chi tiêu: ${formatter.format(item.actualSpending.toLong())} đ (chưa đặt ngân sách)",
                    fontSize = 13.sp,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────
@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        color = PrimaryTeal,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
fun EmptyState(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.8f),
            fontWeight = FontWeight.Bold
        )
    }
}
