package com.ptd.fpm_client.ui.finance

import java.util.Locale

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.components.AtmosphericBackground
import com.ptd.fpm_client.ui.components.GlassCard
import com.ptd.fpm_client.ui.theme.PrimaryTeal
import com.ptd.fpm_client.ui.theme.AccentPink
import kotlinx.coroutines.delay

@Composable
fun TransactionSuccessScreen(
    amount: Double,
    categoryName: String,
    onDoneClick: () -> Unit
) {
    // Canvas animation progress states
    val circleAnim = remember { Animatable(0f) }
    val checkAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        circleAnim.animateTo(1f, animationSpec = tween(600, easing = LinearOutSlowInEasing))
        checkAnim.animateTo(1f, animationSpec = tween(400, easing = FastOutSlowInEasing))
        delay(3000)
        onDoneClick() // auto dismiss after 3 seconds
    }

    AtmosphericBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated Canvas Checkmark
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                val ringColor = PrimaryTeal
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2.2f
                    val centerOffset = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                    
                    // Draw outer glowing circle
                    drawCircle(
                        color = ringColor.copy(alpha = 0.1f * circleAnim.value),
                        radius = radius + 15.dp.toPx()
                    )
                    
                    // Draw main circle outline
                    drawCircle(
                        color = ringColor,
                        radius = radius,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = PrimaryTeal,
                    modifier = Modifier.size(64.dp * checkAnim.value)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Giao dịch thành công!",
                color = com.ptd.fpm_client.ui.theme.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            
            Text(
                text = "Giao dịch của bạn đã được ghi nhận.",
                color = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.5f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )

            // Summarized receipt box
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Text(
                        text = categoryName.uppercase(),
                        color = PrimaryTeal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val formatter = java.text.NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
                    Text(
                        text = formatter.format(amount),
                        color = com.ptd.fpm_client.ui.theme.TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = onDoneClick,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryTeal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Hoàn tất",
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
