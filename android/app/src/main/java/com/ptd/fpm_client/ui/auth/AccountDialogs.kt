package com.ptd.fpm_client.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

private const val PASSWORD_RULE = "Ít nhất 8 ký tự, có chữ hoa, chữ số và ký tự đặc biệt."

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Muc 5: doi mat khau (can mat khau hien tai). Doi xong cac may khac phai dang nhap lai. */
@Composable
fun ChangePasswordDialog(viewModel: AuthViewModel, onDismiss: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (done) "Đã đổi mật khẩu" else "Đổi mật khẩu") },
        text = {
            if (done) Text("Các thiết bị khác sẽ phải đăng nhập lại.")
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasswordField(old, { old = it; error = null }, "Mật khẩu hiện tại")
                PasswordField(new, { new = it; error = null }, "Mật khẩu mới")
                PasswordField(again, { again = it; error = null }, "Nhập lại mật khẩu mới")
                Text(PASSWORD_RULE, style = MaterialTheme.typography.bodySmall)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (done) TextButton(onClick = onDismiss) { Text("Xong") }
            else TextButton(enabled = !busy && old.isNotBlank() && new.isNotBlank(), onClick = {
                if (new != again) { error = "Hai mật khẩu mới không khớp"; return@TextButton }
                busy = true
                viewModel.changePassword(old, new) { err -> busy = false; error = err; done = err == null }
            }) { Text(if (busy) "Đang đổi..." else "Đổi mật khẩu") }
        },
        dismissButton = { if (!done) TextButton(onClick = onDismiss, enabled = !busy) { Text("Hủy") } }
    )
}

/** Muc 5: quen mat khau. Buoc 1 nhap email, buoc 2 nhap ma 6 so trong email + mat khau moi. */
@Composable
fun ForgotPasswordDialog(viewModel: AuthViewModel, initialEmail: String, onDismiss: () -> Unit) {
    var email by remember { mutableStateOf(initialEmail) }
    var code by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(1) } // 1: email, 2: ma + mat khau moi, 3: xong
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (step == 3) "Đã đặt lại mật khẩu" else "Quên mật khẩu") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (step) {
                    1 -> {
                        Text("Nhập email đã đăng ký. Chúng tôi sẽ gửi mã 6 chữ số, có hiệu lực 15 phút.")
                        OutlinedTextField(email, { email = it; error = null }, label = { Text("Email") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                    }
                    2 -> {
                        Text("Nếu $email đã đăng ký, mã đã được gửi tới hộp thư (kiểm tra cả mục Spam).")
                        OutlinedTextField(code, { if (it.length <= 6) code = it.filter(Char::isDigit); error = null },
                            label = { Text("Mã 6 chữ số") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                        PasswordField(new, { new = it; error = null }, "Mật khẩu mới")
                        Text(PASSWORD_RULE, style = MaterialTheme.typography.bodySmall)
                    }
                    else -> Text("Hãy đăng nhập bằng mật khẩu mới.")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            when (step) {
                1 -> TextButton(enabled = !busy && email.isNotBlank(), onClick = {
                    busy = true
                    viewModel.forgotPassword(email) { err -> busy = false; error = err; if (err == null) step = 2 }
                }) { Text(if (busy) "Đang gửi..." else "Gửi mã") }
                2 -> TextButton(enabled = !busy && code.length == 6 && new.isNotBlank(), onClick = {
                    busy = true
                    viewModel.resetPassword(email, code, new) { err -> busy = false; error = err; if (err == null) step = 3 }
                }) { Text(if (busy) "Đang lưu..." else "Đặt lại mật khẩu") }
                else -> TextButton(onClick = onDismiss) { Text("Đăng nhập") }
            }
        },
        dismissButton = {
            if (step == 2) TextButton(enabled = !busy, onClick = {
                busy = true
                viewModel.forgotPassword(email) { err -> busy = false; error = err ?: "Đã gửi lại mã" }
            }) { Text("Gửi lại mã") }
            else if (step == 1) TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

/** Muc 5: xoa tai khoan va toan bo du lieu. Can nhap mat khau; xoa xong goi onDeleted de ve man dang nhap. */
@Composable
fun DeleteAccountDialog(viewModel: AuthViewModel, onDismiss: () -> Unit, onDeleted: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Xóa tài khoản?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Toàn bộ hũ, giao dịch, ngân sách và thông báo của bạn sẽ bị xóa vĩnh viễn. " +
                        "Hũ chung bạn tạo cũng bị xóa. Bạn sẽ rời khỏi gia đình. Không thể hoàn tác.")
                PasswordField(password, { password = it; error = null }, "Nhập mật khẩu để xác nhận")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && password.isNotBlank(), onClick = {
                busy = true
                viewModel.deleteAccount(password) { err -> busy = false; error = err; if (err == null) onDeleted() }
            }) { Text(if (busy) "Đang xóa..." else "Xóa vĩnh viễn", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Hủy") } }
    )
}
