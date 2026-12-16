package com.ptd.fpm_client.ui.ai

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ptd.fpm_client.ui.finance.FinanceViewModel
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    viewModel: FinanceViewModel,
    onBackClick: () -> Unit
) {
    // SỬA: Dùng TextFieldValue để hỗ trợ gõ tiếng Việt ổn định ( Telex / VNI )
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    val aiResult by viewModel.aiResult.collectAsState()
    val isAiLoading by viewModel.isAiLoading.collectAsState()
    
    var messages by remember { mutableStateOf(listOf(
        ChatMessage("Xin chào! Tôi là Gemini, trợ lý tài chính của bạn. Tôi có thể giúp gì cho bạn hôm nay?", false)
    )) }

    var showConfirmDialog by remember { mutableStateOf(false) }
    var detectedTx by remember { mutableStateOf<com.ptd.fpm_client.data.remote.models.AiResponse?>(null) }
    val wallets by viewModel.wallets.collectAsState()

    LaunchedEffect(aiResult) {
        aiResult?.let {
            val responseText = it.rawText ?: "Tôi đã nhận được yêu cầu của bạn."
            messages = messages + ChatMessage(responseText, false)
            if ((it.amount ?: 0.0) > 0) {
                detectedTx = it
                showConfirmDialog = true
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Trợ lý Tài chính AI", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)
            ) {
                items(messages) { message -> ChatBubble(message) }
                if (isAiLoading) { item { TypingIndicator() } }
            }

            Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Hỏi về chi tiêu, ngân sách...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            autoCorrectEnabled = true,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.text.isNotBlank()) {
                                    val textToSend = inputText.text
                                    messages = messages + ChatMessage(textToSend, true)
                                    viewModel.chatWithAssistant(textToSend)
                                    inputText = TextFieldValue("")
                                }
                            }
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FloatingActionButton(
                        onClick = {
                            if (inputText.text.isNotBlank()) {
                                val textToSend = inputText.text
                                messages = messages + ChatMessage(textToSend, true)
                                viewModel.chatWithAssistant(textToSend)
                                inputText = TextFieldValue("")
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = com.ptd.fpm_client.ui.theme.TextPrimary)
                    }
                }
            }
        }
    }
    
    // ... AlertDialog logic (giữ nguyên hoặc cập nhật tương tự)
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val color = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), contentAlignment = alignment) {
        Surface(color = color, shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp) {
            Text(text = message.text, modifier = Modifier.padding(12.dp), fontSize = 15.sp)
        }
    }
}

@Composable
fun TypingIndicator() {
    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Gemini đang suy nghĩ...", fontSize = 12.sp, color = Color.Gray)
    }
}
