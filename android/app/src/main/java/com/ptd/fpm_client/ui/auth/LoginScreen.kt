package com.ptd.fpm_client.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.ptd.fpm_client.R
import com.ptd.fpm_client.ui.components.AppButton
import com.ptd.fpm_client.ui.components.AppButtonVariant
import com.ptd.fpm_client.ui.components.AppTextField
import com.ptd.fpm_client.ui.navigation.Screen

@Composable
fun LoginScreen(
    navController: NavHostController,
    viewModel: AuthViewModel
) {
    // Giữ nguyên TextFieldValue để gõ tiếng Việt không bị mất dấu
    var email by remember { mutableStateOf(TextFieldValue("")) }
    var password by remember { mutableStateOf(TextFieldValue("")) }
    var passwordVisible by remember { mutableStateOf(false) }

    val authState by viewModel.authState.collectAsState()
    val focusManager = LocalFocusManager.current
    val errorMessage = (authState as? AuthState.Error)?.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painter = painterResource(R.drawable.ic_app_logo),
            contentDescription = null,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text("Hũ Nhà", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(4.dp))
        Text(
            "Sổ thu chi chung cho hai người",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(40.dp))

        AppTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            placeholderText = "ban@email.com",
            errorMessage = if (errorMessage != null && errorMessage.lowercase().contains("email")) errorMessage else null,
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        Spacer(Modifier.height(16.dp))

        AppTextField(
            value = password,
            onValueChange = { password = it },
            label = "Mật khẩu",
            placeholderText = "Nhập mật khẩu",
            errorMessage = if (errorMessage != null && !errorMessage.lowercase().contains("email")) errorMessage else null,
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                viewModel.login(email.text, password.text)
            })
        )

        var showForgot by remember { mutableStateOf(false) }
        if (showForgot) ForgotPasswordDialog(viewModel, initialEmail = email.text, onDismiss = { showForgot = false })
        TextButton(onClick = { showForgot = true }, modifier = Modifier.align(Alignment.End)) { Text("Quên mật khẩu?") }

        Spacer(Modifier.height(12.dp))

        AppButton(
            text = "Đăng nhập",
            onClick = {
                focusManager.clearFocus()
                viewModel.login(email.text, password.text)
            },
            isLoading = authState is AuthState.Loading,
            variant = AppButtonVariant.PRIMARY
        )

        if (com.ptd.fpm_client.FeatureFlags.GOOGLE_LOGIN) { // an cho toi khi lam dang nhap Google that
            Spacer(Modifier.height(12.dp))
            AppButton(
                text = "Tiếp tục với Google",
                onClick = { viewModel.googleLogin("demo_google_token") },
                variant = AppButtonVariant.OUTLINED
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Chưa có tài khoản?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { navController.navigate(Screen.Register.route) }) { Text("Đăng ký") }
        }
    }

    LaunchedEffect(authState) {
        if (authState is AuthState.Success) {
            navController.navigate(Screen.Main.route) {
                popUpTo(Screen.Login.route) { inclusive = true }
            }
            viewModel.resetAuthState()
        }
    }
}
