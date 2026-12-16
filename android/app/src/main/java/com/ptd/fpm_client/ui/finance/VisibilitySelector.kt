package com.ptd.fpm_client.ui.finance

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp

/** Muc 7: ai trong Ví Đôi thấy giao dịch này. Giá trị gửi lên server: SHARED | TOTAL_ONLY | PRIVATE. */
val VISIBILITY_OPTIONS = listOf(
    "SHARED" to "Chung",
    "TOTAL_ONLY" to "Chỉ hiện tổng",
    "PRIVATE" to "Riêng"
)

fun visibilityHint(value: String): String = when (value) {
    "PRIVATE" -> "Người ấy không thấy giao dịch này."
    "TOTAL_ONLY" -> "Người ấy chỉ thấy tổng thu/chi, không thấy chi tiết."
    else -> "Người ấy thấy đầy đủ giao dịch này."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisibilitySelector(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text("Ai thấy giao dịch này", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            VISIBILITY_OPTIONS.forEachIndexed { index, (key, label) ->
                SegmentedButton(
                    selected = value == key,
                    onClick = { onChange(key) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = VISIBILITY_OPTIONS.size)
                ) { Text(label, fontSize = 13.sp) }
            }
        }
        Text(visibilityHint(value), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
