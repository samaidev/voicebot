package com.zai.voiceassist.manager

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.zai.voiceassist.data.HistoryRecord
import com.zai.voiceassist.data.HistoryStore
import java.util.Locale
import java.util.UUID

/**
 * 全局 TTS 管理器，封装 Android 原生 [TextToSpeech]。
 *
 * 关键能力：
 * - speak(text) 朗读一段文本（自动加入队列尾部）
 * - pause() 立即停止当前朗读
 * - isSpeaking 当前是否正在朗读
 *
 * 朗读状态通过 [onState] 回调，便于 UI 层更新悬浮球状态。
 */
class TtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingQueue: MutableList<Pair<String, String>> = mutableListOf()
    private var historyStore: HistoryStore? = null

    /** 当前是否正在朗读 */
    @Volatile var isSpeaking: Boolean = false
        private set

    /** 状态变化回调 */
    var onState: ((Boolean) -> Unit)? = null

    /** 由 VoiceApp 注入历史记录存储 */
    fun attachHistory(store: HistoryStore) {
        historyStore = store
    }

    /** 必须在主线程调用 */
    fun init() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.CHINA) ?: TextToSpeech.LANG_NOT_SUPPORTED
                ready = res != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ready) {
                    // 中文不可用则回退默认
                    tts?.setLanguage(Locale.getDefault())
                    ready = true
                }
                tts?.setOnUtteranceProgressListener(progressListener)
                // 应用持久化的语速 / 音调
                appPrefs?.let {
                    tts?.setSpeechRate(it.ttsSpeed)
                    tts?.setPitch(it.ttsPitch)
                }
                Log.d(TAG, "TTS init success, ready=$ready, draining ${pendingQueue.size} pending")
                // 关键修复：init 完成后立即排空所有缓存的待朗读文本
                val queue = ArrayList(pendingQueue)
                pendingQueue.clear()
                queue.forEach { (text, id) -> doSpeak(text, id) }
            } else {
                Log.e(TAG, "TTS init failed: $status")
                ready = false
                initError = status
            }
        }
    }

    /** TTS 初始化失败码，供 UI 层提示用户 */
    var initError: Int = 0
        private set

    private var appPrefs: com.zai.voiceassist.data.PrefsManager? = null

    /** 注入偏好设置以便在 init 完成后应用语速 / 音调 */
    fun attachPrefs(prefs: com.zai.voiceassist.data.PrefsManager) {
        appPrefs = prefs
    }

    /** 设置语速（0.5 ~ 2.0） */
    fun setSpeed(rate: Float) {
        tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
    }

    /** 设置音调（0.5 ~ 2.0） */
    fun setPitch(pitch: Float) {
        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
    }

    /**
     * 朗读文本。自动加入队列。
     * 若 TTS 还未就绪，会缓存到 pendingQueue，init 完成后会自动朗读。
     */
    fun speak(text: String) {
        if (text.isBlank()) return
        val utteranceId = UUID.randomUUID().toString()
        if (!ready) {
            // TTS 未就绪时缓存（最多 20 条，防止用户狂点）
            if (pendingQueue.size < 20) {
                pendingQueue.add(text to utteranceId)
                Log.d(TAG, "TTS 未就绪，缓存待朗读：${text.take(30)}… (队列长度=${pendingQueue.size})")
            }
            return
        }
        doSpeak(text, utteranceId)
    }

    /** TTS 是否已就绪 */
    fun isReady(): Boolean = ready

    private fun doSpeak(text: String, utteranceId: String) {
        tts?.let {
            // 简单分句，避免过长一次性朗读
            val chunks = splitSentences(text)
            chunks.forEachIndexed { idx, chunk ->
                val id = if (idx == chunks.lastIndex) utteranceId else "$utteranceId-$idx"
                it.speak(chunk, TextToSpeech.QUEUE_ADD, null, id)
            }
            // 朗读文本写入历史
            historyStore?.add(HistoryRecord("tts", text, System.currentTimeMillis()))
        }
    }

    /** 立即停止所有朗读 */
    fun pause() {
        tts?.stop()
        isSpeaking = false
        onState?.invoke(false)
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            isSpeaking = true
            onState?.invoke(true)
        }

        override fun onDone(utteranceId: String?) {
            isSpeaking = false
            onState?.invoke(false)
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            isSpeaking = false
            onState?.invoke(false)
        }
    }

    /**
     * 把长文本按中英文标点切分为短句，避免 TTS 单次合成过长导致卡顿。
     */
    private fun splitSentences(text: String): List<String> {
        val regex = Regex("[。！？!?；;\n]+")
        val parts = regex.split(text).filter { it.isNotBlank() }
        return if (parts.isEmpty()) listOf(text) else parts
    }

    companion object {
        private const val TAG = "TtsManager"
    }
}
