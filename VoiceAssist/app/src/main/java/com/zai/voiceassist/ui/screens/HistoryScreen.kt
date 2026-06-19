package com.zai.voiceassist.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zai.voiceassist.VoiceApp
import com.zai.voiceassist.data.HistoryRecord
import com.zai.voiceassist.ui.components.CardBlock
import com.zai.voiceassist.ui.components.OutlinedButton
import com.zai.voiceassist.ui.theme.Colors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 历史记录页：列出最近 ASR / TTS 记录
 */
@Composable
fun HistoryScreen() {
    val app = VoiceApp.get()
    val records = remember { mutableStateListOf<HistoryRecord>() }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        records.clear()
        records.addAll(app.history.getAll())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "历史记录",
                color = Colors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                app.history.clear()
                refreshKey++
            }) {
                Icon(Icons.Filled.Delete, contentDescription = "清空", tint = Colors.TextSecondary)
            }
        }
        Spacer(Modifier.height(8.dp))

        if (records.isEmpty()) {
            CardBlock {
                Text(
                    "暂无历史记录\n\n长按悬浮球进行语音输入后，识别结果会出现在这里；\n开启自动朗读后，朗读过的屏幕文本也会自动记录。",
                    color = Colors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(records, key = { it.time.toString() + it.text }) { record ->
                    HistoryItem(record)
                }
                item {
                    Spacer(Modifier.height(20.dp))
                    OutlinedButton("刷新") {
                        refreshKey++
                        Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItem(record: HistoryRecord) {
    val isAsr = record.type == "asr"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Colors.BgCard, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    if (isAsr) Colors.AccentCyan.copy(alpha = 0.18f)
                    else Colors.AccentPurple.copy(alpha = 0.18f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isAsr) Icons.Filled.Mic else Icons.Filled.VolumeUp,
                contentDescription = null,
                tint = if (isAsr) Colors.AccentCyan else Colors.AccentPurple,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(
                    if (isAsr) "语音输入" else "朗读内容",
                    color = if (isAsr) Colors.AccentCyan else Colors.AccentPurple,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    formatTime(record.time),
                    color = Colors.TextMuted,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                record.text,
                color = Colors.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

private fun formatTime(ts: Long): String {
    return SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(ts))
}
