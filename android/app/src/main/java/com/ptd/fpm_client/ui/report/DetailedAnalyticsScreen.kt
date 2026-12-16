package com.ptd.fpm_client.ui.report

import java.util.Locale

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.components.AtmosphericBackground
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.ColorExpense

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailedAnalyticsScreen(
    onBackClick: () -> Unit
) {
    val months = listOf("T12", "T1", "T2", "T3", "T4", "T5")
    val incomeData = listOf(12000000f, 15000000f, 13500000f, 18000000f, 21000000f, 22500000f)
    val expenseData = listOf(9500000f, 11000000f, 14000000f, 12500000f, 16000000f, 15500000f)

    AtmosphericBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Phân tích Xu hướng", color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Indicator
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(PrimaryTeal.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = PrimaryTeal, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text("Tổng quan dòng tiền", color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("AI nhận định: Chi tiêu tăng 12% do mua sắm mùa hè.", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Custom Neon Line Chart
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("XU HƯỚNG 6 THÁNG QUA", color = PrimaryTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))

                        // High-end Custom Canvas Line Chart drawing
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            val incomeColor = ColorIncome
                            val expenseColor = ColorExpense
                            val pointFill = MaterialTheme.colorScheme.surface
                            val gridColor = MaterialTheme.colorScheme.outlineVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val width = size.width
                                val height = size.height
                                val maxVal = 25000000f
                                
                                val pointsIncome = incomeData.mapIndexed { idx, valStr ->
                                    val x = (width / (incomeData.size - 1)) * idx
                                    val y = height - ((valStr / maxVal) * (height - 30.dp.toPx())) - 20.dp.toPx()
                                    androidx.compose.ui.geometry.Offset(x, y)
                                }
                                
                                val pointsExpense = expenseData.mapIndexed { idx, valStr ->
                                    val x = (width / (expenseData.size - 1)) * idx
                                    val y = height - ((valStr / maxVal) * (height - 30.dp.toPx())) - 20.dp.toPx()
                                    androidx.compose.ui.geometry.Offset(x, y)
                                }

                                // Draw grids
                                for (gridLine in 1..4) {
                                    val yGrid = (height / 5) * gridLine
                                    drawLine(
                                        color = gridColor,
                                        start = androidx.compose.ui.geometry.Offset(0f, yGrid),
                                        end = androidx.compose.ui.geometry.Offset(width, yGrid),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }

                                // Draw Income neon line
                                val pathIncome = Path().apply {
                                    moveTo(pointsIncome[0].x, pointsIncome[0].y)
                                    for (i in 1 until pointsIncome.size) {
                                        lineTo(pointsIncome[i].x, pointsIncome[i].y)
                                    }
                                }
                                drawPath(
                                    path = pathIncome,
                                    color = incomeColor,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )

                                // Draw Expense neon line
                                val pathExpense = Path().apply {
                                    moveTo(pointsExpense[0].x, pointsExpense[0].y)
                                    for (i in 1 until pointsExpense.size) {
                                        lineTo(pointsExpense[i].x, pointsExpense[i].y)
                                    }
                                }
                                drawPath(
                                    path = pathExpense,
                                    color = expenseColor,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )
                                
                                // Draw points circles
                                pointsIncome.forEach { pt ->
                                    drawCircle(color = pointFill, radius = 5.dp.toPx(), center = pt)
                                    drawCircle(color = incomeColor, radius = 3.dp.toPx(), center = pt)
                                }
                                pointsExpense.forEach { pt ->
                                    drawCircle(color = pointFill, radius = 5.dp.toPx(), center = pt)
                                    drawCircle(color = expenseColor, radius = 3.dp.toPx(), center = pt)
                                }
                            }
                        }

                        // Chart Labels Bottom Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            months.forEach { m ->
                                Text(m, color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.4f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Chart Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ColorIncome))
                                Text("Thu nhập", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.7f), fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ColorExpense))
                                Text("Chi tiêu", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.7f), fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Table detail card
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("THỐNG KÊ CHI TIẾT", color = PrimaryTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tháng", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Thu vào", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Chi ra", color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        months.takeLast(3).reversed().forEachIndexed { idx, m ->
                            val inc = when(m) {
                                "T5" -> 22500000.0
                                "T4" -> 21000000.0
                                else -> 18000000.0
                            }
                            val exp = when(m) {
                                "T5" -> 15500000.0
                                "T4" -> 16000000.0
                                else -> 12500000.0
                            }
                            val formatter = java.text.NumberFormat.getCurrencyInstance(Locale("vi", "VN"))

                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m, color = com.ptd.fpm_client.ui.theme.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(formatter.format(inc), color = ColorIncome, fontSize = 13.sp)
                                Text(formatter.format(exp), color = ColorExpense, fontSize = 13.sp)
                            }
                            HorizontalDivider(color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f), modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(30.dp)) }
            }
        }
    }
}
