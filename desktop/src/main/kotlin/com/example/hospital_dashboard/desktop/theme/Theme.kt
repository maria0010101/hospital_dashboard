package com.example.hospital_dashboard.desktop.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun positiveTextColor(): Color = if (MaterialTheme.colorScheme.surface.luminance() < 0.4f)
    Color(0xFF6FD9A0) else Color(0xFF16804A)

@Composable
fun negativeTextColor(): Color = MaterialTheme.colorScheme.error

/** 財務類 KPI 的強調色(琥珀)，深淺色模式各自調整對比。 */
@Composable
fun financeAccentColor(): Color = if (MaterialTheme.colorScheme.surface.luminance() < 0.4f)
    Color(0xFFF2C46D) else Color(0xFFB7791F)

// ── 中性色：冷灰背景 + 白色卡片(淺色)／深藍灰(深色)，以細框線取代重陰影 ──
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFC4B8FF),
    onPrimary = Color(0xFF2A1C7A),
    primaryContainer = Color(0xFF3D2F9A),
    onPrimaryContainer = Color(0xFFE6E1FF),
    secondary = Color(0xFFC7C2DD),
    onSecondary = Color(0xFF302C42),
    secondaryContainer = Color(0xFF3D2F9A),
    onSecondaryContainer = Color(0xFFE6E1FF),
    tertiary = Color(0xFF7FD3E8),
    onTertiary = Color(0xFF00363F),
    tertiaryContainer = Color(0xFF0D4D5A),
    onTertiaryContainer = Color(0xFFB6EBF7),
    error = Color(0xFFFF8A80),
    background = Color(0xFF0F1218),
    onBackground = Color(0xFFE4E7EE),
    surface = Color(0xFF161A22),
    onSurface = Color(0xFFE4E7EE),
    surfaceVariant = Color(0xFF232935),
    onSurfaceVariant = Color(0xFFB4BCCB),
    surfaceContainerLowest = Color(0xFF0B0E13),
    surfaceContainerLow = Color(0xFF1A1F28),
    surfaceContainer = Color(0xFF1E2430),
    surfaceContainerHigh = Color(0xFF262D3A),
    surfaceContainerHighest = Color(0xFF2E3644),
    outline = Color(0xFF8792A3),
    outlineVariant = Color(0xFF303846)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF5B4BC4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E1FF),
    onPrimaryContainer = Color(0xFF1C1060),
    secondary = Color(0xFF5E5A73),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E1FF),
    onSecondaryContainer = Color(0xFF1C1060),
    tertiary = Color(0xFF00788F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3F1F8),
    onTertiaryContainer = Color(0xFF002A33),
    error = Color(0xFFC62828),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF181C24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181C24),
    surfaceVariant = Color(0xFFEDF0F5),
    onSurfaceVariant = Color(0xFF4A5263),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FC),
    surfaceContainer = Color(0xFFF1F3F8),
    surfaceContainerHigh = Color(0xFFEBEEF4),
    surfaceContainerHighest = Color(0xFFE4E8EF),
    outline = Color(0xFF8A92A1),
    outlineVariant = Color(0xFFDDE2EA)
)

/** 三種主色(典雅紫／專業藍／清新青)，只替換主色系，中性色共用。 */
private fun ColorScheme.withPalette(index: Int, dark: Boolean): ColorScheme = when (index) {
    1 -> copy(
        primary = Color(if (dark) 0xFF9EC1FF else 0xFF1F5FD1),
        onPrimary = Color(if (dark) 0xFF00306E else 0xFFFFFFFF),
        primaryContainer = Color(if (dark) 0xFF16408F else 0xFFDCE7FF),
        onPrimaryContainer = Color(if (dark) 0xFFDCE7FF else 0xFF001A43),
        secondary = Color(if (dark) 0xFFB6C6E4 else 0xFF4A5D7E),
        secondaryContainer = Color(if (dark) 0xFF16408F else 0xFFDCE7FF),
        onSecondaryContainer = Color(if (dark) 0xFFDCE7FF else 0xFF001A43),
        tertiary = Color(if (dark) 0xFF7FD3E8 else 0xFF00788F)
    )
    2 -> copy(
        primary = Color(if (dark) 0xFF6FD6C6 else 0xFF00796B),
        onPrimary = Color(if (dark) 0xFF003731 else 0xFFFFFFFF),
        primaryContainer = Color(if (dark) 0xFF00544A else 0xFFCDEFEA),
        onPrimaryContainer = Color(if (dark) 0xFFCDEFEA else 0xFF00201C),
        secondary = Color(if (dark) 0xFFA9CEC6 else 0xFF4A635E),
        secondaryContainer = Color(if (dark) 0xFF00544A else 0xFFCDEFEA),
        onSecondaryContainer = Color(if (dark) 0xFFCDEFEA else 0xFF00201C),
        tertiary = Color(if (dark) 0xFFFFC58A else 0xFF9A5B00)
    )
    else -> this
}

/** 標題與標籤使用較重字重，建立清楚的資訊層級；字級沿用 Material 預設以配合字體縮放設定。 */
private val BaseTypography = Typography()
val AppTypography = BaseTypography.copy(
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = BaseTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = BaseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = BaseTypography.labelMedium.copy(fontWeight = FontWeight.Medium),
    bodyLarge = BaseTypography.bodyLarge.copy(lineHeight = 24.sp, letterSpacing = 0.3.sp)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

/** 保留舊名稱供既有程式引用。 */
val DesktopTypography = AppTypography

@Composable
fun HospitalDashboardDesktopTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    paletteIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val base = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = base.withPalette(paletteIndex, darkTheme),
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
