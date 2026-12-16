package com.ptd.fpm_client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Hũ Nhà — chuẩn của ngành (Money Lover / MISA / Cake làm thước đo).
// Một màu thương hiệu xanh cho hành động chính; xanh/đỏ thu chi CHỈ dùng cho số tiền,
// luôn kèm dấu +/−. Sáng là mặc định, tối là một scheme đầy đủ cùng vai trò.
// ─────────────────────────────────────────────────────────────────────────────

// Light scheme ---------------------------------------------------------------
internal val BrandGreen = Color(0xFF12804A)          // 4.9:1 với chữ trắng
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFD3F2DF)
internal val LightOnPrimaryContainer = Color(0xFF00210F)
internal val LightSecondary = Color(0xFF4D6356)
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFE2EDE5)
internal val LightOnSecondaryContainer = Color(0xFF0A1F14)
internal val LightBackground = Color(0xFFF4F6F5)
internal val LightOnBackground = Color(0xFF191C1A)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightOnSurface = Color(0xFF191C1A)
internal val LightSurfaceVariant = Color(0xFFEBEFEC)
internal val LightOnSurfaceVariant = Color(0xFF555F59)  // 6.6:1 trên trắng
internal val LightOutline = Color(0xFF7A847E)
internal val LightOutlineVariant = Color(0xFFDDE3DF)
internal val LightError = Color(0xFFC62D33)
internal val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
internal val LightSurfaceContainerLow = Color(0xFFF9FAF9)
internal val LightSurfaceContainer = Color(0xFFF1F4F2)
internal val LightSurfaceContainerHigh = Color(0xFFEBEFEC)
internal val LightSurfaceContainerHighest = Color(0xFFE4E9E6)

// Dark scheme ----------------------------------------------------------------
internal val DarkPrimary = Color(0xFF7BD8A2)
internal val DarkOnPrimary = Color(0xFF00391D)
internal val DarkPrimaryContainer = Color(0xFF0B5A33)
internal val DarkOnPrimaryContainer = Color(0xFFB6F1CB)
internal val DarkSecondary = Color(0xFFB4CCBC)
internal val DarkOnSecondary = Color(0xFF203529)
internal val DarkSecondaryContainer = Color(0xFF364B3F)
internal val DarkOnSecondaryContainer = Color(0xFFD0E8D8)
internal val DarkBackground = Color(0xFF101412)
internal val DarkOnBackground = Color(0xFFE1E3E0)
internal val DarkSurface = Color(0xFF101412)
internal val DarkOnSurface = Color(0xFFE1E3E0)
internal val DarkSurfaceVariant = Color(0xFF3F4943)
internal val DarkOnSurfaceVariant = Color(0xFFBFC9C2)
internal val DarkOutline = Color(0xFF89938C)
internal val DarkOutlineVariant = Color(0xFF3F4943)
internal val DarkError = Color(0xFFFFB3AD)
internal val DarkSurfaceContainerLowest = Color(0xFF0B0F0D)
internal val DarkSurfaceContainerLow = Color(0xFF181D1A)
internal val DarkSurfaceContainer = Color(0xFF1C211E)
internal val DarkSurfaceContainerHigh = Color(0xFF262B28)
internal val DarkSurfaceContainerHighest = Color(0xFF313633)

// Màu tài chính (thu / chi / chuyển / cảnh báo) theo từng scheme ------------
@Immutable
data class FinanceColors(
    val income: Color,
    val expense: Color,
    val transfer: Color,
    val warning: Color
)

internal val LightFinanceColors = FinanceColors(
    income = Color(0xFF12804A),
    expense = Color(0xFFC62D33),
    transfer = Color(0xFF2E5FB8),
    warning = Color(0xFF9A5B00)
)

internal val DarkFinanceColors = FinanceColors(
    income = Color(0xFF7BD8A2),
    expense = Color(0xFFFF9C96),
    transfer = Color(0xFF9DBBFF),
    warning = Color(0xFFFFC266)
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

val ColorIncome: Color @Composable @ReadOnlyComposable get() = LocalFinanceColors.current.income
val ColorExpense: Color @Composable @ReadOnlyComposable get() = LocalFinanceColors.current.expense
val ColorTransfer: Color @Composable @ReadOnlyComposable get() = LocalFinanceColors.current.transfer
val ColorWarning: Color @Composable @ReadOnlyComposable get() = LocalFinanceColors.current.warning

/** Bang mau phan loai cho bieu do danh muc (tach biet ve sac do, du tuong phan tren nen sang va toi). */
val chartPalette: List<Color>
    @Composable @ReadOnlyComposable get() = if (LocalFinanceColors.current === DarkFinanceColors) listOf(
        Color(0xFF7BD8A2), Color(0xFF9DBBFF), Color(0xFFFFC266), Color(0xFFFF9C96), Color(0xFF7FD3DC)
    ) else listOf(
        Color(0xFF12804A), Color(0xFF2E5FB8), Color(0xFFD08A00), Color(0xFFC62D33), Color(0xFF00838F)
    )

// ─────────────────────────────────────────────────────────────────────────────
// Bí danh cho tên màu cũ (giao diện kính tối teal/hồng): nay đọc từ vai trò Material
// của theme hiện tại, để mọi màn hình tự theo sáng/tối. Code mới dùng thẳng
// MaterialTheme.colorScheme.* thay vì các tên này.
// ─────────────────────────────────────────────────────────────────────────────
val PrimaryTeal: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary
val AccentPink: Color @Composable @ReadOnlyComposable get() = LocalFinanceColors.current.expense
val DarkBackgroundStart: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background
val DarkBackgroundEnd: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background
val GlassBackground: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface
val GlassBorder: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant
val SurfaceDark: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface
val ErrorLight: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.error
val TextPrimary: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
val TextSecondary: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
val TextMuted: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
val TextSubtle: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline
