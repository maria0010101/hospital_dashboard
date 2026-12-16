package com.example.hospital_dashboard.desktop.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.hospital_dashboard.desktop.theme.negativeTextColor
import com.example.hospital_dashboard.desktop.theme.positiveTextColor
import kotlin.math.abs

/**
 * 與去年同期比較的漲跌徽章。
 * @param pp true 時 delta 為百分點差(比率型指標)，否則為成長率(%)。
 */
@Composable
fun DeltaPill(delta: Double?, pp: Boolean, modifier: Modifier = Modifier) {
    if (delta == null) {
        Text("—", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline, modifier = modifier)
        return
    }
    val up = delta >= 0
    val color = if (up) positiveTextColor() else negativeTextColor()
    Surface(modifier = modifier, shape = CircleShape, color = color.copy(alpha = 0.12f)) {
        Text(
            (if (up) "▲ " else "▼ ") + String.format(if (pp) "%.1fpp" else "%.1f%%", abs(delta)),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/** 標題列使用的小型資訊標籤；highlighted 用於提示目前套用的特殊口徑。 */
@Composable
fun InfoChip(text: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val (bg: Color, fg: Color) = if (highlighted) scheme.tertiaryContainer to scheme.onTertiaryContainer
        else scheme.surfaceContainerHigh to scheme.onSurfaceVariant
    Surface(modifier = modifier, shape = CircleShape, color = bg) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
