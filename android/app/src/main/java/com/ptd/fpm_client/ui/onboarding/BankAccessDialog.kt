package com.ptd.fpm_client.ui.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Man giai thich BAT BUOC truoc khi xin quyen doc thong bao (chinh sach Google Play,
 * Tang 0): doc gi, gui gi len server, de lam gi. Noi dung phai khop voi code that:
 * BankMessageFilter chi gui tin bien dong so du cua app ngan hang trong danh sach.
 */
@Composable
fun BankAccessDialog(onAllow: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("Tự ghi giao dịch từ thông báo ngân hàng", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Khi app ngân hàng hoặc ví (MB, VCB, HDBank, MoMo…) báo biến động số dư, " +
                        "FPM tự ghi khoản thu/chi đó để bạn không phải nhập tay.",
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(12.dp))
                Text("• FPM đọc: chỉ thông báo của các app ngân hàng/ví được hỗ trợ.", fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "• FPM gửi lên máy chủ: chỉ thông báo biến động số dư (số tiền, số dư, nội dung giao dịch). " +
                        "Tin khuyến mãi, mã OTP và thông báo của app khác bị bỏ ngay trên điện thoại.",
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "• FPM không hỏi mật khẩu, mã OTP và không kết nối vào tài khoản ngân hàng của bạn.",
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Bấm \"Bật tự ghi\", rồi bật FPM trong màn \"Truy cập thông báo\". " +
                        "Bạn có thể tắt lại bất cứ lúc nào ở cùng màn đó.",
                    fontSize = 13.sp
                )
            }
        },
        confirmButton = { Button(onClick = onAllow) { Text("Bật tự ghi") } },
        dismissButton = { TextButton(onClick = onLater) { Text("Để sau") } }
    )
}
