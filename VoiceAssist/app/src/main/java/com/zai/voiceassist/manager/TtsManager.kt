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
                Log.d(TAG, "TTS init success, ready=$ready")
            } else {
                Log.e(TAG, "TTS init failed: $status")
                ready = false
            }
        }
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
     */
    fun speak(text: String) {
        if (text.isBlank()) return
        val utteranceId = UUID.randomUUID().toString()
        if (!ready) {
            // TTS 未就绪时缓存
            pendingQueue.add(text to utteranceId)
            return
        }
        doSpeak(text, utteranceId)
    }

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
