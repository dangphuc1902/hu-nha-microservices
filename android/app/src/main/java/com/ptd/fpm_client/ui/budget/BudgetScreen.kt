package com.ptd.fpm_client.ui.budget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.data.local.entities.Budget
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    viewModel: FinanceViewModel,
    onAddBudgetClick: () -> Unit
) {
    val budgets by viewModel.currentBudgets.collectAsState()

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("Ngân sách", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddBudgetClick) {
                Icon(Icons.Default.Add, contentDescription = "Add Budget")
            }
        }
    ) { padding ->
        if (budgets.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(text = "Chưa có ngân sách cho tháng này", color = MaterialTheme.colorScheme.secondary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(budgets) { budget ->
                    BudgetItem(budget = budget)
                }
            }
        }
    }
}

@Composable
fun BudgetItem(budget: Budget) {
    val progress = (budget.spentAmount / budget.limitAmount).toFloat().coerceIn(0f, 1f)
    val isOverBudget = budget.spentAmount > budget.limitAmount
    val isNearThreshold = budget.spentAmount >= budget.limitAmount * budget.thresholdAlert

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = budget.category, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (isOverBudget) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = when {
                    isOverBudget -> MaterialTheme.colorScheme.error
                    isNearThreshold -> com.ptd.fpm_client.ui.theme.ColorWarning
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Tien VND: "1.876.000 đ / 1.500.000 đ" (truoc day hien "$1876000.00")
                val vnd = java.text.NumberFormat.getNumberInstance(Locale("vi", "VN"))
                val spentFormatted = vnd.format(budget.spentAmount.toLong())
                val limitFormatted = vnd.format(budget.limitAmount.toLong())
                Text(
                    text = "$spentFormatted đ / $limitFormatted đ",
                    fontSize = 14.sp,
                    color = if (isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
