package com.zai.voiceassist.util

/**
 * 全局常量。集中管理避免散落在各文件中。
 */
object Constants {

    /** 通知渠道 ID */
    const val CHANNEL_FLOATING = "channel_floating"

    /** 悬浮球前台服务通知 ID */
    const val NOTIFICATION_ID = 1001

    /** 长按触发阈值（毫秒）——超过此时长判定为「长按 = 启动语音输入」 */
    const val LONG_PRESS_THRESHOLD_MS = 500L

    /** 拖动距离阈值（像素），超过即认为用户在拖动而非点击 */
    const val TOUCH_SLOP_PX = 12f

    /** 悬浮球直径（dp） */
    const val FLOATING_BALL_SIZE_DP = 56

    /** 朗读服务轮询屏幕的间隔（毫秒） */
    const val SCREEN_POLL_INTERVAL_MS = 800L

    /** 屏幕文本快照缓存上限，超过自动清理最早记录 */
    const val SCREEN_SNAPSHOT_LIMIT = 200

    /** 历史记录最大条数 */
    const val HISTORY_MAX = 100

    /** Intent Action：通知 Activity 切换到指定 Tab */
    const val ACTION_OPEN_TAB = "com.zai.voiceassist.OPEN_TAB"
    const val EXTRA_TAB_INDEX = "tab_index"

    /** Intent Action：通知 Activity 刷新历史列表 */
    const val ACTION_HISTORY_CHANGED = "com.zai.voiceassist.HISTORY_CHANGED"
}
