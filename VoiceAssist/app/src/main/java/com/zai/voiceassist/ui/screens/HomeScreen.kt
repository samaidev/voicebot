package com.zai.voiceassist.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zai.voiceassist.VoiceApp
import com.zai.voiceassist.manager.PermissionHelper
import com.zai.voiceassist.service.FloatingService
import com.zai.voiceassist.service.ScreenReaderService
import com.zai.voiceassist.ui.components.CardBlock
import com.zai.voiceassist.ui.components.GradientButton
import com.zai.voiceassist.ui.components.OutlinedButton
import com.zai.voiceassist.ui.components.SettingToggleRow
import com.zai.voiceassist.ui.components.StatusBadge
import com.zai.voiceassist.ui.theme.Colors

/**
 * 主界面：功能开关面板 + 权限检查 + 启停悬浮球
 */
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val app = VoiceApp.get()
    val sp = app.prefs

    // 局部 UI state（实时反映开关）
    var floatingEnabled by remember { mutableStateOf(sp.floatingEnabled) }
    var voiceInputEnabled by remember { mutableStateOf(sp.voiceInputEnabled) }
    var autoReadEnabled by remember { mutableStateOf(sp.autoReadEnabled) }
    var autoStartEnabled by remember { mutableStateOf(sp.autoStartEnabled) }

    val hasOverlay = PermissionHelper.hasOverlay(context)
    val hasMic = PermissionHelper.hasRecordAudio(context)
    val hasAccessibility = PermissionHelper.isAccessibilityEnabled(
        context,
        "com.zai.voiceassist/com.zai.voiceassist.service.ScreenReaderService"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ============ 顶部 Hero 区 ============
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Colors.AccentCyan.copy(alpha = 0.18f),
                            Colors.AccentBlue.copy(alpha = 0.08f),
                            Colors.BgCard
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Colors.AccentCyan, Colors.AccentBlue)
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Mic,
                        contentDescription = null,
                        tint = Colors.BgPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("VoiceAssist", color = Colors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "悬浮球 · 语音输入 · 屏幕朗读",
                        color = Colors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(
                    text = if (hasOverlay) "悬浮窗✓" else "悬浮窗✗",
                    color = if (hasOverlay) Colors.AccentGreen else Colors.AccentRed
                )
                StatusBadge(
                    text = if (hasMic) "麦克风✓" else "麦克风✗",
                    color = if (hasMic) Colors.AccentGreen else Colors.AccentRed
                )
                StatusBadge(
                    text = if (hasAccessibility) "无障碍✓" else "无障碍✗",
                    color = if (hasAccessibility) Colors.AccentGreen else Colors.AccentRed
                )
            }
        }

        // ============ 权限引导 ============
        CardBlock(title = "权限状态") {
            if (!hasOverlay) {
                OutlinedButton("授予悬浮窗权限") {
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                    Unit
                }
                Spacer(Modifier.height(8.dp))
            }
            if (!hasMic) {
                OutlinedButton("授予麦克风权限") {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            }
                        )
                    }
                    Unit
                }
                Spacer(Modifier.height(8.dp))
            }
            if (!hasAccessibility) {
                OutlinedButton("开启无障碍服务") {
                    PermissionHelper.requestAccessibility(context)
                    Unit
                }
            }
            if (hasOverlay && hasMic && hasAccessibility) {
                Text("所有权限已就绪 ✓", color = Colors.AccentGreen, fontSize = 14.sp)
            }
        }

        // ============ 悬浮球启停 ============
        CardBlock(title = "悬浮球") {
            GradientButton(
                text = if (floatingEnabled) "停止悬浮球" else "启动悬浮球",
                onClick = {
                    val newState = !floatingEnabled
                    floatingEnabled = newState
                    sp.floatingEnabled = newState
                    if (newState) {
                        FloatingService.start(context)
                    } else {
                        FloatingService.stop(context)
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "手势：单击打开菜单 / 长按开始语音输入 / 拖动移动位置",
                color = Colors.TextMuted,
                fontSize = 12.sp
            )
        }

        // ============ 功能开关 ============
        CardBlock(title = "功能开关") {
            SettingToggleRow(
                icon = Icons.Filled.Mic,
                title = "语音输入",
                desc = "长按悬浮球识别语音并替换剪贴板",
                checked = voiceInputEnabled,
                onCheckedChange = {
                    voiceInputEnabled = it
                    sp.voiceInputEnabled = it
                }
            )
            SettingToggleRow(
                icon = Icons.Filled.GraphicEq,
                title = "自动朗读",
                desc = "检测屏幕新增文本时自动用 TTS 朗读",
                checked = autoReadEnabled,
                onCheckedChange = {
                    autoReadEnabled = it
                    sp.autoReadEnabled = it
                    ScreenReaderService.instance?.onAutoReadToggle(it)
                }
            )
            SettingToggleRow(
                icon = Icons.Filled.NotificationsActive,
                title = "开机自启",
                desc = "设备开机后自动启动悬浮球",
                checked = autoStartEnabled,
                onCheckedChange = {
                    autoStartEnabled = it
                    sp.autoStartEnabled = it
                }
            )
        }

        // ============ 当前状态 ============
        CardBlock(title = "实时状态") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (VoiceApp.get().tts.isSpeaking) Icons.Filled.PlayArrow else Icons.Filled.Stop,
                    contentDescription = null,
                    tint = if (VoiceApp.get().tts.isSpeaking) Colors.AccentCyan else Colors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (VoiceApp.get().tts.isSpeaking) "TTS 正在朗读…" else "TTS 空闲",
                    color = Colors.TextPrimary,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(Modifier.height(40.dp))
    }
}
