package com.zai.voiceassist.manager

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

/**
 * 剪贴板工具。Android 10+ 通过 ClipboardManager.setPrimaryClip 即可写入，
 * 无需声明权限。该类封装了「替换剪贴板文本」这一动作。
 */
class ClipboardHelper(private val context: Context) {

    private val cm: ClipboardManager =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    /**
     * 用 [text] 替换系统剪贴板内容。
     * @return true 表示成功
     */
    fun replaceText(text: String): Boolean {
        return try {
            val clip = ClipData.newPlainText("voice_input", text)
            cm.setPrimaryClip(clip)
            Toast.makeText(context, "已替换剪贴板：$text", Toast.LENGTH_SHORT).show()
            true
        } catch (t: Throwable) {
            Toast.makeText(context, "剪贴板写入失败：${t.message}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    /** 读取当前剪贴板文本（可能为空） */
    fun getText(): String? {
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }
}
