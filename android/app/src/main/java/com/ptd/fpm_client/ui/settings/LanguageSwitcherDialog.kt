package com.ptd.fpm_client.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.theme.PrimaryTeal

@Composable
fun LanguageSwitcherDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Chọn Ngôn ngữ / Language",
                color = com.ptd.fpm_client.ui.theme.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LanguageOption(
                    title = "Tiếng Việt (Vietnamese)",
                    isSelected = currentLanguage == "vi",
                    onClick = {
                        onLanguageSelected("vi")
                        onDismiss()
                    }
                )
                LanguageOption(
                    title = "English (English)",
                    isSelected = currentLanguage == "en",
                    onClick = {
                        onLanguageSelected("en")
                        onDismiss()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = PrimaryTeal, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun LanguageOption(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimaryTeal.copy(alpha = 0.15f) else com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = if (isSelected) PrimaryTeal else com.ptd.fpm_client.ui.theme.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = PrimaryTeal,
                unselectedColor = com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f)
            )
        )
    }
}
