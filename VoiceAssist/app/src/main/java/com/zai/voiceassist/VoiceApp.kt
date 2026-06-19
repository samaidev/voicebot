package com.zai.voiceassist

import android.app.Application
import com.zai.voiceassist.data.HistoryStore
import com.zai.voiceassist.data.PrefsManager
import com.zai.voiceassist.manager.TtsManager

/**
 * 应用入口。负责全局单例初始化：
 * - PrefsManager：偏好设置（朗读开关、悬浮球颜色等）
 * - HistoryStore：历史记录持久化
 * - TtsManager：全局 TTS 实例，避免重复创建
 */
class VoiceApp : Application() {

    lateinit var prefs: PrefsManager
        private set

    lateinit var history: HistoryStore
        private set

    lateinit var tts: TtsManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = PrefsManager(this)
        history = HistoryStore(this)
        tts = TtsManager(this).apply {
            attachHistory(history)
            attachPrefs(prefs)
            init()
        }
    }

    companion object {
        @Volatile
        private var instance: VoiceApp? = null

        fun get(): VoiceApp =
            instance ?: throw IllegalStateException("VoiceApp not initialized")
    }
}
