package com.ptd.fpm_client.ui.components

import java.util.Locale

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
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
import com.ptd.fpm_client.ui.theme.AccentPink

@Composable
fun CalculatorPad(
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit
) {
    var expression by remember { mutableStateOf("") }

    val buttons = listOf(
        "7", "8", "9", "÷",
        "4", "5", "6", "×",
        "1", "2", "3", "-",
        "C", "0", ".", "+",
        "⌫", "OK"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Output display inside glass
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = expression.ifEmpty { "0" },
                color = if (expression.isEmpty()) com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.3f) else PrimaryTeal,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Calculator Buttons Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().height(260.dp)
        ) {
            items(buttons) { btn ->
                val isOperator = btn in listOf("÷", "×", "-", "+")
                val isAction = btn in listOf("C", "⌫", "OK")
                val buttonColor = when {
                    btn == "OK" -> AccentPink
                    isOperator -> PrimaryTeal.copy(alpha = 0.15f)
                    isAction -> com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.1f)
                    else -> com.ptd.fpm_client.ui.theme.TextPrimary.copy(alpha = 0.05f)
                }
                val textColor = when {
                    btn == "OK" -> com.ptd.fpm_client.ui.theme.TextPrimary
                    isOperator -> PrimaryTeal
                    else -> com.ptd.fpm_client.ui.theme.TextPrimary
                }

                if (btn == "⌫") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(buttonColor)
                            .clickable {
                                if (expression.isNotEmpty()) {
                                    expression = expression.dropLast(1)
                                    onValueChange(expression)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backspace,
                            contentDescription = "Backspace",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (btn == "OK") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(buttonColor)
                            .clickable {
                                // Evaluate expression simple simulation (or just emit numeric value)
                                val finalVal = evaluateSimple(expression)
                                expression = finalVal
                                onValueChange(finalVal)
                                onConfirm()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Confirm",
                            tint = com.ptd.fpm_client.ui.theme.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(buttonColor)
                            .clickable {
                                if (btn == "C") {
                                    expression = ""
                                } else {
                                    expression += btn
                                }
                                onValueChange(expression)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = btn,
                            color = textColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// Simple evaluator for manual entries like "150000+50000"
private fun evaluateSimple(expr: String): String {
    if (expr.isEmpty()) return "0"
    return try {
        // Strip operations to keep safe or simple eval
        val clean = expr.replace("×", "*").replace("÷", "/")
        val tokens = clean.split("(?=[+\\-*/])|(?<=[+\\-*/])".toRegex())
        if (tokens.size < 3) return expr
        
        var result = tokens[0].toDoubleOrNull() ?: 0.0
        var i = 1
        while (i < tokens.size - 1) {
            val op = tokens[i]
            val nextVal = tokens[i+1].toDoubleOrNull() ?: 0.0
            when (op) {
                "+" -> result += nextVal
                "-" -> result -= nextVal
                "*" -> result *= nextVal
                "/" -> if (nextVal != 0.0) result /= nextVal
            }
            i += 2
        }
        
        if (result % 1.0 == 0.0) {
            result.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", result)
        }
    } catch (e: Exception) {
        expr
    }
}
