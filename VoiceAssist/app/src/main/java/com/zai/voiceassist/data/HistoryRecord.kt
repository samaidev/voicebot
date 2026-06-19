package com.zai.voiceassist.data

import android.content.Context
import com.zai.voiceassist.util.Constants
import org.json.JSONArray
import org.json.JSONObject

/**
 * 历史记录数据类。
 * @param type   "asr" 表示语音识别结果，"tts" 表示朗读过的文本
 * @param text   文本内容
 * @param time   时间戳（毫秒）
 */
data class HistoryRecord(
    val type: String,
    val text: String,
    val time: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("type", type)
        put("text", text)
        put("time", time)
    }

    companion object {
        fun fromJson(obj: JSONObject): HistoryRecord = HistoryRecord(
            type = obj.getString("type"),
            text = obj.getString("text"),
            time = obj.getLong("time")
        )
    }
}

/**
 * 历史记录持久化（基于 SharedPreferences + JSON）。
 * 数据量较小，无需引入 Room。
 */
class HistoryStore(context: Context) {

    private val sp = context.getSharedPreferences("voice_assist_history", Context.MODE_PRIVATE)

    /** 追加一条记录，自动保留最近 [Constants.HISTORY_MAX] 条 */
    fun add(record: HistoryRecord) {
        val list = getAll().toMutableList()
        list.add(0, record)
        if (list.size > Constants.HISTORY_MAX) {
            list.subList(Constants.HISTORY_MAX, list.size).clear()
        }
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        sp.edit().putString(KEY_LIST, arr.toString()).apply()
    }

    fun getAll(): List<HistoryRecord> {
        val raw = sp.getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { HistoryRecord.fromJson(arr.getJSONObject(it)) }
        }.getOrElse { emptyList() }
    }

    fun clear() = sp.edit().remove(KEY_LIST).apply()

    companion object {
        private const val KEY_LIST = "history_list"
    }
}
