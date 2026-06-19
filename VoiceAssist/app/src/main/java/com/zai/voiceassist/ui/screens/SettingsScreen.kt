package com.zai.voiceassist.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zai.voiceassist.VoiceApp
import com.zai.voiceassist.ui.components.CardBlock
import com.zai.voiceassist.ui.components.OutlinedButton
import com.zai.voiceassist.ui.theme.Colors

/**
 * 设置页：TTS 语速/音调 / 悬浮球颜色 / 关于
 */
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = VoiceApp.get()
    val sp = app.prefs

    var speed by remember { mutableFloatStateOf(sp.ttsSpeed) }
    var pitch by remember { mutableFloatStateOf(sp.ttsPitch) }
    var ballColor by remember { mutableStateOf(sp.ballColorIndex) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // TTS 朗读设置
        CardBlock(title = "TTS 朗读") {
            Text("语速：${"%.1f".format(speed)}x", color = Colors.TextPrimary, fontSize = 14.sp)
            Slider(
                value = speed,
                onValueChange = { speed = it },
                onValueChangeFinished = {
                    sp.ttsSpeed = speed
                    VoiceApp.get().tts.setSpeed(speed)
                },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Colors.AccentCyan,
                    activeTrackColor = Colors.AccentCyan,
                    inactiveTrackColor = Colors.BgElevated
                )
            )
            Spacer(Modifier.height(8.dp))
            Text("音调：${"%.1f".format(pitch)}x", color = Colors.TextPrimary, fontSize = 14.sp)
            Slider(
                value = pitch,
                onValueChange = { pitch = it },
                onValueChangeFinished = {
                    sp.ttsPitch = pitch
                    VoiceApp.get().tts.setPitch(pitch)
                },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Colors.AccentPurple,
                    activeTrackColor = Colors.AccentPurple,
                    inactiveTrackColor = Colors.BgElevated
                )
            )
            Spacer(Modifier.height(4.dp))
            val context = LocalContext.current
            Row {
                OutlinedButton("测试朗读", onClick = {
                    val tts = VoiceApp.get().tts
                    if (!tts.isReady()) {
                        android.widget.Toast.makeText(
                            context,
                            "TTS 引擎尚未初始化完成，请稍后再试",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        return@OutlinedButton
                    }
                    tts.speak("您好，这是 VoiceAssist 的朗读测试。当前语速 ${"%.1f".format(speed)} 倍。")
                    android.widget.Toast.makeText(
                        context,
                        "已加入朗读队列",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                })
            }
        }

        // 悬浮球颜色
        CardBlock(title = "悬浮球颜色") {
            val colors = listOf("青蓝" to Colors.AccentCyan, "紫色" to Colors.AccentPurple, "绿色" to Colors.AccentGreen)
            colors.forEachIndexed { index, (name, color) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(20.dp)
                            .background(color, RoundedCornerShape(50))
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(name, color = Colors.TextPrimary, fontSize = 14.sp,
                        modifier = Modifier.weight(1f))
                    Text(
                        if (ballColor == index) "已选" else "",
                        color = Colors.AccentCyan,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        text = "选择",
                        onClick = {
                            ballColor = index
                            sp.ballColorIndex = index
                        }
                    )
                }
            }
        }

        // 关于
        CardBlock(title = "关于") {
            AboutRow("应用名称", "VoiceAssist")
            AboutRow("版本", "1.0.0")
            AboutRow("最低系统", "Android 10 (API 29)")
            AboutRow("ASR 方案", "Android SpeechRecognizer")
            AboutRow("TTS 方案", "Android TextToSpeech")
            Spacer(Modifier.height(8.dp))
            OutlinedButton("打开应用详情", onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                    )
                }
                Unit
            })
        }

        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun AboutRow(key: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, color = Colors.TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Colors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
