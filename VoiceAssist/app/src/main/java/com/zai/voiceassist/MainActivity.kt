package com.zai.voiceassist

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zai.voiceassist.service.FloatingService
import com.zai.voiceassist.ui.screens.HistoryScreen
import com.zai.voiceassist.ui.screens.HomeScreen
import com.zai.voiceassist.ui.screens.SettingsScreen
import com.zai.voiceassist.ui.theme.Colors
import com.zai.voiceassist.ui.theme.VoiceAssistTheme
import com.zai.voiceassist.util.Constants

/**
 * 主 Activity。承载：
 * 1. 三个 Tab 的切换（功能开关 / 历史 / 设置）
 * 2. 麦克风运行时权限申请
 * 3. 首次启动自动尝试启动悬浮球（前提：用户已授予悬浮窗权限）
 */
class MainActivity : ComponentActivity() {

    private val requestMic = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // 拿到麦克风后尝试启动悬浮球
            tryStartFloating()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VoiceAssistTheme {
                MainScreen()
            }
        }
        ensureMicPermission()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // 悬浮球菜单跳转主界面时通过 extra 指定 tab
        if (intent.action == Constants.ACTION_OPEN_TAB) {
            // 可在此扩展 tab 切换逻辑，这里默认留在首页
        }
    }

    private fun ensureMicPermission() {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestMic.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            tryStartFloating()
        }
    }

    private fun tryStartFloating() {
        val app = VoiceApp.get()
        if (app.prefs.floatingEnabled &&
            com.zai.voiceassist.manager.PermissionHelper.hasOverlay(this)
        ) {
            FloatingService.start(this)
        }
    }
}

@Composable
private fun MainScreen() {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        TabItem("功能", Icons.Filled.Home),
        TabItem("历史", Icons.Filled.History),
        TabItem("设置", Icons.Filled.Settings)
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Colors.BgCard,
                contentColor = Colors.TextPrimary
            ) {
                tabs.forEachIndexed { i, tab ->
                    NavigationBarItem(
                        selected = tabIndex == i,
                        onClick = { tabIndex = i },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Colors.AccentCyan,
                            selectedTextColor = Colors.AccentCyan,
                            unselectedIconColor = Colors.TextSecondary,
                            unselectedTextColor = Colors.TextSecondary,
                            indicatorColor = Colors.AccentCyan.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Colors.BgPrimary)
                .padding(inner)
        ) {
            when (tabIndex) {
                0 -> HomeScreen()
                1 -> HistoryScreen()
                2 -> SettingsScreen()
            }
        }
    }
}

private data class TabItem(val label: String, val icon: ImageVector)
