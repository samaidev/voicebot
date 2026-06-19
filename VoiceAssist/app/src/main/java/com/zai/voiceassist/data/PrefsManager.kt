package com.zai.voiceassist.data

import android.content.Context
import android.content.SharedPreferences

/**
 * 偏好设置封装。所有持久化开关 / 配置项集中在此，
 * 任何模块读取 / 修改都通过 PrefsManager，避免散乱。
 */
class PrefsManager(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences("voice_assist_prefs", Context.MODE_PRIVATE)

    /** 悬浮球是否显示 */
    var floatingEnabled: Boolean
        get() = sp.getBoolean(KEY_FLOATING_ENABLED, true)
        set(value) = sp.edit().putBoolean(KEY_FLOATING_ENABLED, value).apply()

    /** 自动朗读总开关 */
    var autoReadEnabled: Boolean
        get() = sp.getBoolean(KEY_AUTO_READ, false)
        set(value) = sp.edit().putBoolean(KEY_AUTO_READ, value).apply()

    /** 语音输入开关 */
    var voiceInputEnabled: Boolean
        get() = sp.getBoolean(KEY_VOICE_INPUT, true)
        set(value) = sp.edit().putBoolean(KEY_VOICE_INPUT, value).apply()

    /** 开机自启 */
    var autoStartEnabled: Boolean
        get() = sp.getBoolean(KEY_AUTO_START, false)
        set(value) = sp.edit().putBoolean(KEY_AUTO_START, value).apply()

    /** TTS 语速（1.0 为正常语速） */
    var ttsSpeed: Float
        get() = sp.getFloat(KEY_TTS_SPEED, 1.0f)
        set(value) = sp.edit().putFloat(KEY_TTS_SPEED, value.coerceIn(0.5f, 2.0f)).apply()

    /** TTS 音调（1.0 为正常音调） */
    var ttsPitch: Float
        get() = sp.getFloat(KEY_TTS_PITCH, 1.0f)
        set(value) = sp.edit().putFloat(KEY_TTS_PITCH, value.coerceIn(0.5f, 2.0f)).apply()

    /** 悬浮球颜色（0=青蓝 1=紫 2=绿） */
    var ballColorIndex: Int
        get() = sp.getInt(KEY_BALL_COLOR, 0)
        set(value) = sp.edit().putInt(KEY_BALL_COLOR, value).apply()

    companion object {
        private const val KEY_FLOATING_ENABLED = "floating_enabled"
        private const val KEY_AUTO_READ = "auto_read"
        private const val KEY_VOICE_INPUT = "voice_input"
        private const val KEY_AUTO_START = "auto_start"
        private const val KEY_TTS_SPEED = "tts_speed"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_BALL_COLOR = "ball_color"
    }
}
