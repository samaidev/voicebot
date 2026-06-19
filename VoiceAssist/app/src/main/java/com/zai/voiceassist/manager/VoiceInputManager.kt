package com.zai.voiceassist.manager

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.zai.voiceassist.data.HistoryRecord
import com.zai.voiceassist.data.HistoryStore
import java.util.Locale

/**
 * 语音输入管理器，封装了 Android 原生 [SpeechRecognizer]。
 *
 * 流程：
 * 1. [startListening] 启动一次识别会话
 * 2. RecognitionListener 接收识别结果
 * 3. 结果回调给 [onResult] 闭包
 * 4. 由调用方（FloatingService）决定是否写入剪贴板
 *
 * 注意：SpeechRecognizer 必须在主线程创建。
 */
class VoiceInputManager(
    private val context: Context,
    private val historyStore: HistoryStore,
    private val clipboard: ClipboardHelper
) {

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    /** 识别状态回调，主线程回调 */
    var onStateChange: ((State) -> Unit)? = null

    /** 识别结果回调（最终文本，主线程回调） */
    var onResult: ((String) -> Unit)? = null

    enum class State { IDLE, LISTENING, ERROR }

    fun create() {
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(listener)
            }
        }
    }

    /** 启动一次语音识别 */
    fun startListening() {
        Log.d(TAG, "startListening, listening=$listening")
        if (listening) return
        create()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")          // 中文优先
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-CN")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        try {
            recognizer?.startListening(intent)
            listening = true
            onStateChange?.invoke(State.LISTENING)
        } catch (t: Throwable) {
            Log.e(TAG, "startListening failed", t)
            onStateChange?.invoke(State.ERROR)
        }
    }

    /** 主动停止识别 */
    fun stopListening() {
        if (!listening) return
        try { recognizer?.stopListening() } catch (_: Throwable) {}
        listening = false
        onStateChange?.invoke(State.IDLE)
    }

    fun destroy() {
        try { recognizer?.destroy() } catch (_: Throwable) {}
        recognizer = null
        listening = false
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "onReadyForSpeech")
        }

        override fun onBeginningOfSpeech() {
            Log.d(TAG, "onBeginningOfSpeech")
        }

        override fun onRmsChanged(rmsdB: Float) {}

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            Log.d(TAG, "onEndOfSpeech")
        }

        override fun onError(error: Int) {
            val msg = errorCodeToString(error)
            Log.w(TAG, "onError: $error ($msg)")
            listening = false
            onStateChange?.invoke(State.ERROR)
            handler.postDelayed({ onStateChange?.invoke(State.IDLE) }, 600)
        }

        override fun onResults(results: Bundle?) {
            Log.d(TAG, "onResults")
            listening = false
            val list = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.filterNotNull().orEmpty()
            val text = list.firstOrNull().orEmpty()
            onStateChange?.invoke(State.IDLE)
            if (text.isNotBlank()) {
                // 1. 写入历史
                historyStore.add(HistoryRecord("asr", text, System.currentTimeMillis()))
                // 2. 替换剪贴板
                clipboard.replaceText(text)
                // 3. 通知外部
                onResult?.invoke(text)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty()
            if (text.isNotBlank()) {
                Log.d(TAG, "partial: $text")
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun errorCodeToString(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "网络超时"
        SpeechRecognizer.ERROR_NETWORK -> "网络异常"
        SpeechRecognizer.ERROR_AUDIO -> "录音错误"
        SpeechRecognizer.ERROR_SERVER -> "服务端错误"
        SpeechRecognizer.ERROR_CLIENT -> "客户端错误"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "未检测到语音"
        SpeechRecognizer.ERROR_NO_MATCH -> "未识别到内容"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "识别器忙碌"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "缺少麦克风权限"
        else -> "未知错误($code)"
    }

    companion object {
        private const val TAG = "VoiceInputMgr"

        /** 设备是否支持语音识别 */
        fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(null) ||
                try {
                    SpeechRecognizer::class.java.methods.isNotEmpty()
                } catch (_: Throwable) { false }
    }
}
