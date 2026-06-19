package com.zai.voiceassist.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.zai.voiceassist.VoiceApp
import com.zai.voiceassist.util.Constants
import java.util.LinkedList

/**
 * 无障碍服务。负责监听屏幕上的文本变化：
 *
 * - 自动朗读总开关在 PrefsManager.autoReadEnabled
 * - 当屏幕任何区域产生新增文本时（聊天消息、AI 回答、滚动加载内容等），
 *   将新增文本通过 TtsManager 朗读出来
 * - 单击悬浮球时由 FloatingService 调用 [app.tts.pause] 立即停止
 *
 * 实现：
 * 1. [onAccessibilityEvent] 接收事件
 * 2. 对 CONTENT_CHANGED / WINDOW_CONTENT_CHANGED 事件，dump 当前页面所有文本
 * 3. 与上次快照对比，得出「新增文本」
 * 4. 新增文本不为空且开关开启 → 调用 TTS 朗读
 *
 * 注意：使用最近文本快照避免重复朗读（同一个文本节点可能反复上报）。
 */
class ScreenReaderService : AccessibilityService() {

    companion object {
        private const val TAG = "ScreenReader"
        @Volatile
        var instance: ScreenReaderService? = null
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private val recentSnapshots = LinkedList<String>()  // 用于去重的最近 N 条已朗读文本
    private var lastFullText: String = ""

    private val app: VoiceApp
        get() = VoiceApp.get()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.i(TAG, "无障碍服务已连接")
    }

    override fun onInterrupt() {
        Log.w(TAG, "无障碍服务被中断")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (!app.prefs.autoReadEnabled) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                scheduleExtract()
            }
        }
    }

    /** 节流：避免短时间大量事件触发重复 dump */
    private val extractRunnable = Runnable { extractAndSpeak() }

    private fun scheduleExtract() {
        handler.removeCallbacks(extractRunnable)
        handler.postDelayed(extractRunnable, Constants.SCREEN_POLL_INTERVAL_MS / 2)
    }

    /**
     * 遍历当前活动窗口的所有节点，提取可见文本，
     * 与上次快照对比，得出新增部分交由 TTS 朗读。
     */
    private fun extractAndSpeak() {
        if (!app.prefs.autoReadEnabled) return
        val root = rootInActiveWindow ?: return

        val sb = StringBuilder()
        collectText(root, sb)
        val current = sb.toString().trim()
        if (current.isEmpty()) return

        // 简单 diff：找出当前文本中存在、上次文本中不存在的「新段落」
        val newParts = findNewParts(lastFullText, current)
        lastFullText = current

        if (newParts.isEmpty()) return

        for (part in newParts) {
            if (part.isBlank()) continue
            if (recentSnapshots.contains(part)) continue
            recentSnapshots.addFirst(part)
            while (recentSnapshots.size > Constants.SCREEN_SNAPSHOT_LIMIT) {
                recentSnapshots.removeLast()
            }
            Log.d(TAG, "新增文本：${part.take(80)}…")
            app.tts.speak(part)
        }
    }

    /** 递归收集节点的所有可见文本 */
    private fun collectText(node: AccessibilityNodeInfo?, out: StringBuilder) {
        node ?: return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            out.append(text).append('\n')
        }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), out)
        }
    }

    /**
     * 简单 diff：
     * - 将新旧文本按行切分
     * - 新文本中存在但旧文本中不存在的行视为「新增」
     * - 适合聊天 / AI 对话场景（新消息通常单独成行）
     */
    private fun findNewParts(old: String, new: String): List<String> {
        val oldLines = old.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        return new.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it !in oldLines }
    }

    /** 由 FloatingService 调用：开关切换时重置快照 */
    fun onAutoReadToggle(enabled: Boolean) {
        if (enabled) {
            // 开启时清空快照，避免朗读当前已存在的大量历史文本
            lastFullText = ""
            recentSnapshots.clear()
            // 立刻对当前页面做一次基线快照
            val root = rootInActiveWindow
            if (root != null) {
                val sb = StringBuilder()
                collectText(root, sb)
                lastFullText = sb.toString().trim()
            }
        } else {
            app.tts.pause()
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }
}
