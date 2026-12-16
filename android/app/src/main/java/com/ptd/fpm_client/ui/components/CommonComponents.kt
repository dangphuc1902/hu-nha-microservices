package com.ptd.fpm_client.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import com.ptd.fpm_client.ui.theme.ColorIncome
import com.ptd.fpm_client.ui.theme.ColorExpense
import com.ptd.fpm_client.ui.theme.ColorTransfer
import java.text.NumberFormat
import java.util.Locale

/**
 * The chuan cua app (giu ten cu GlassCard de cac man dang goi khong doi): nen surface phang,
 * do noi tonal 1dp, bo 16dp. Truoc day la kinh mo toi voi vien gradient trang.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = CardDefaults.cardColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun BalanceText(
    amount: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
    color: Color = com.ptd.fpm_client.ui.theme.TextPrimary
) {
    val animAmount = remember { Animatable(0f) }
    
    LaunchedEffect(amount) {
        animAmount.animateTo(
            targetValue = amount.toFloat(),
            animationSpec = tween(durationMillis = 1200)
        )
    }
    
    val formatted = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
        .format(animAmount.value.toDouble())
        
    Text(
        text = formatted,
        modifier = modifier,
        style = style,
        color = color
    )
}

@Composable
fun CategoryChip(
    category: String,
    type: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (type.uppercase()) {
        "INCOME" -> ColorIncome.copy(alpha = 0.15f) to ColorIncome
        "EXPENSE" -> ColorExpense.copy(alpha = 0.15f) to ColorExpense
        else -> ColorTransfer.copy(alpha = 0.15f) to ColorTransfer
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = category,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TransactionRow(
    categoryName: String,
    note: String,
    amount: Double,
    type: String, // INCOME | EXPENSE | TRANSFER
    walletName: String,
    dateStr: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isExpense = type.uppercase() == "EXPENSE"
    val isIncome = type.uppercase() == "INCOME"
    val sign = if (isIncome) "+" else if (isExpense) "-" else ""
    val amountColor = if (isIncome) ColorIncome else if (isExpense) ColorExpense else ColorTransfer
    
    val icon = when (categoryName.lowercase()) {
        "food", "eating", "ăn uống" -> Icons.Default.Restaurant
        "transport", "di chuyển", "đi lại" -> Icons.Default.DirectionsCar
        "shopping", "mua sắm" -> Icons.Default.ShoppingBag
        "bills", "hóa đơn" -> Icons.Default.ReceiptLong
        "entertainment", "giải trí" -> Icons.Default.Tv
        "health", "sức khỏe" -> Icons.Default.MedicalServices
        "education", "học tập" -> Icons.Default.School
        else -> Icons.Default.Paid
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        cornerRadius = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon box
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(amountColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = amountColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Name + Subtitles
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (note.isNotBlank()) note else categoryName,
                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = walletName,
                        color = com.ptd.fpm_client.ui.theme.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "•",
                        color = com.ptd.fpm_client.ui.theme.TextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = dateStr,
                        color = com.ptd.fpm_client.ui.theme.TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
            
            // Amount
            val formatter = remember { NumberFormat.getNumberInstance(Locale("vi", "VN")) }
            Text(
                text = "$sign${formatter.format(amount.toLong())} đ",
                color = amountColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun AvatarStack(
    names: List<String>,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 32.dp
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-10).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        names.take(4).forEachIndexed { index, name ->
            val color = when (index % 3) {
                0 -> PrimaryTeal
                1 -> AccentPink
                else -> ColorTransfer
            }
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(color)
                    .background(Brush.radialGradient(listOf(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.2f), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(1).uppercase(),
                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        
        if (names.size > 4) {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+${names.size - 4}",
                    color = com.ptd.fpm_client.ui.theme.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    // Nen phang theo theme (truoc day: nen toi viet cung + 2 vong sang trang tri)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

