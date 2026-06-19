package com.zai.voiceassist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zai.voiceassist.ui.theme.Colors

/**
 * 一个通用卡片容器，用于承载设置项 / 信息块。
 * 视觉：深色背景 + 圆角 + 极淡边框 + 可选标题
 */
@Composable
fun CardBlock(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Colors.BgCard, RoundedCornerShape(16.dp))
            .border(1.dp, Colors.Border, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = 13.sp,
                color = Colors.TextMuted,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
        }
        content()
    }
}

/**
 * 设置行：左图标 + 标题 + 描述 + 右侧开关
 */
@Composable
fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    if (checked) Colors.AccentCyan.copy(alpha = 0.18f)
                    else Colors.BgElevated,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) Colors.AccentCyan else Colors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 15.sp, color = Colors.TextPrimary)
            Text(text = desc, fontSize = 12.sp, color = Colors.TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Colors.BgPrimary,
                checkedTrackColor = Colors.AccentCyan,
                uncheckedThumbColor = Colors.TextSecondary,
                uncheckedTrackColor = Colors.BgElevated
            )
        )
    }
}

/**
 * 渐变按钮（青蓝→紫）
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val brush = if (enabled) Brush.linearGradient(
        colors = listOf(Colors.AccentCyan, Colors.AccentBlue)
    ) else Brush.linearGradient(
        colors = listOf(Colors.BgElevated, Colors.BgElevated)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(brush, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) Colors.BgPrimary else Colors.TextMuted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}

/**
 * 描边按钮（次要操作）
 * 注意：签名不包含 Modifier 参数，避免 Compose 编译器把尾随 lambda 重排到 modifier 位置
 */
@Composable
fun OutlinedButton(
    text: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Colors.BgCardAlt, RoundedCornerShape(14.dp))
            .border(1.dp, Colors.Border, RoundedCornerShape(14.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Colors.TextPrimary,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}
/**
 * 状态徽章：圆点 + 文本
 */
@Composable
fun StatusBadge(text: String, color: Color = Colors.AccentGreen) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.height(28.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(color, CircleShape)
            )
            Text(text = text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}
