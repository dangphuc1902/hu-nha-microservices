package com.ptd.fpm_client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PRIMARY: nut chinh (xanh dac) — moi man toi da mot nut nay.
 * SECONDARY / GLASS: nut tonal cho hanh dong phu.
 * OUTLINED: hanh dong thu ba.
 * DESTRUCTIVE: xoa, dang xuat.
 */
enum class AppButtonVariant {
    PRIMARY,
    SECONDARY,
    GLASS,
    OUTLINED,
    DESTRUCTIVE
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppButtonVariant = AppButtonVariant.PRIMARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 12.dp,
    height: Dp = 52.dp
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (variant) {
        AppButtonVariant.PRIMARY -> scheme.primary to scheme.onPrimary
        AppButtonVariant.SECONDARY -> scheme.secondaryContainer to scheme.onSecondaryContainer
        AppButtonVariant.GLASS -> scheme.surfaceContainerHigh to scheme.onSurface
        AppButtonVariant.OUTLINED -> Color.Transparent to scheme.primary
        AppButtonVariant.DESTRUCTIVE -> scheme.error to scheme.onError
    }
    val border = if (variant == AppButtonVariant.OUTLINED) {
        BorderStroke(1.dp, if (enabled) scheme.outline else scheme.onSurface.copy(alpha = 0.12f))
    } else null

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.fillMaxWidth().heightIn(min = height),
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = scheme.onSurface.copy(alpha = 0.12f),
            disabledContentColor = scheme.onSurface.copy(alpha = 0.38f)
        ),
        border = border,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = if (enabled) content else scheme.onSurface.copy(alpha = 0.38f),
                strokeWidth = 2.5.dp
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    icon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(text = text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
