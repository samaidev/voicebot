package com.zai.voiceassist.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.zai.voiceassist.MainActivity
import com.zai.voiceassist.R
import com.zai.voiceassist.VoiceApp
import com.zai.voiceassist.manager.ClipboardHelper
import com.zai.voiceassist.manager.PermissionHelper
import com.zai.voiceassist.manager.VoiceInputManager
import com.zai.voiceassist.util.Constants
import kotlin.math.abs

/**
 * 悬浮球前台服务。负责：
 *
 * 1. 用 WindowManager 在屏幕上添加一个可拖动的圆圈 View
 * 2. 处理三种手势：
 *    - 单击：若 TTS 正在朗读则暂停；否则弹出菜单
 *    - 长按：启动语音输入（松手即停止）
 *    - 拖动：移动悬浮球位置
 * 3. 弹出菜单包含：主界面 / 自动朗读开关 / 退出悬浮球
 *
 * 该 Service 启动后通过 [START_STICKY] 保活，并被用户在通知栏看到。
 */
class FloatingService : Service() {

    companion object {
        private const val TAG = "FloatingService"

        fun start(ctx: Context) {
            val intent = Intent(ctx, FloatingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FloatingService::class.java))
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var app: VoiceApp
    private lateinit var voiceInput: VoiceInputManager
    private lateinit var clipboard: ClipboardHelper

    private var ballView: View? = null
    private var ballImageView: ImageView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())
    private var longPressTriggered = false
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f

    private val longPressRunnable = Runnable {
        if (!longPressTriggered) {
            longPressTriggered = true
            triggerVoiceInput()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        app = VoiceApp.get()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        clipboard = ClipboardHelper(this)
        voiceInput = VoiceInputManager(this, app.history, clipboard).apply {
            onStateChange = { state ->
                handler.post { updateBallState(state) }
            }
            onResult = { text ->
                handler.post {
                    Toast.makeText(
                        this@FloatingService,
                        "识别结果：$text\n（已写入剪贴板）",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        createNotificationChannel()
        // 关键：Android 10+ 使用麦克风的前台服务必须显式声明 serviceType
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Constants.NOTIFICATION_ID,
                buildNotification(),
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(Constants.NOTIFICATION_ID, buildNotification())
        }
        if (PermissionHelper.hasOverlay(this)) {
            attachFloatingBall()
        } else {
            Toast.makeText(this, "缺少悬浮窗权限，请前往设置开启", Toast.LENGTH_LONG).show()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceInput.destroy()
        ballView?.let { v ->
            try { windowManager.removeView(v) } catch (_: Throwable) {}
        }
        ballView = null
    }

    // ================= 悬浮球 =================

    private fun attachFloatingBall() {
        val sizePx = dpToPx(Constants.FLOATING_BALL_SIZE_DP)

        val ball = ImageView(this@FloatingService).apply {
            setImageResource(R.drawable.floating_ball_cyan)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundResource(R.drawable.ball_bg)
            // 关键修复：禁止 ImageView 自己消费触摸事件，让事件冒泡到 container 的 OnTouchListener
            isClickable = false
            isFocusable = false
            isLongClickable = false
        }
        ballImageView = ball

        val container = FrameLayout(this).apply {
            addView(ball, FrameLayout.LayoutParams(sizePx, sizePx).apply {
                gravity = Gravity.CENTER
            })
            // 关键：让 container 自身处理触摸，而不是子 View
            isClickable = true
            isFocusable = false
            isLongClickable = false
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = Resources.getSystem().displayMetrics.widthPixels - sizePx - dpToPx(16)
            y = dpToPx(180)
        }

        layoutParams = params

        container.setOnTouchListener { _, event -> handleTouch(event) }

        try {
            windowManager.addView(container, params)
            ballView = container
        } catch (t: Throwable) {
            Log.e(TAG, "addView failed", t)
            Toast.makeText(this, "悬浮窗创建失败：${t.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * 触摸事件处理：单击 / 长按 / 拖动 三态判定。
     *
     * 判定逻辑：
     * - ACTION_DOWN：记录起点，500ms 后触发长按
     * - ACTION_MOVE：若移动距离 > 阈值，取消长按计时，进入拖动模式
     * - ACTION_UP：
     *   - 若长按已触发 → 啥也不做（语音识别已结束或继续）
     *   - 若拖动过 → 仅更新位置
     *   - 否则 → 单击：TTS 正在朗读则暂停，否则弹菜单
     */
    private fun handleTouch(event: MotionEvent): Boolean {
        Log.d(TAG, "handleTouch action=${event.actionMasked} rawX=${event.rawX} rawY=${event.rawY}")
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = layoutParams?.x ?: 0
                initialY = layoutParams?.y ?: 0
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                longPressTriggered = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, Constants.LONG_PRESS_THRESHOLD_MS)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - initialTouchX
                val dy = event.rawY - initialTouchY
                if (abs(dx) > Constants.TOUCH_SLOP_PX || abs(dy) > Constants.TOUCH_SLOP_PX) {
                    if (!longPressTriggered) {
                        handler.removeCallbacks(longPressRunnable)
                    }
                    layoutParams?.let { lp ->
                        lp.x = initialX + dx.toInt()
                        lp.y = initialY + dy.toInt()
                        try { windowManager.updateViewLayout(ballView, lp) } catch (_: Throwable) {}
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (!longPressTriggered) {
                    // 单击：TTS 在朗读 → 暂停；否则 → 弹菜单
                    if (app.tts.isSpeaking) {
                        app.tts.pause()
                        Toast.makeText(this, "已暂停朗读", Toast.LENGTH_SHORT).show()
                    } else {
                        showMenu()
                    }
                } else {
                    // 长按已触发 → 主动结束识别
                    voiceInput.stopListening()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (longPressTriggered) voiceInput.stopListening()
                return true
            }
        }
        return false
    }

    /** 长按触发：开始语音输入 */
    private fun triggerVoiceInput() {
        ballView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        Log.i(TAG, "triggerVoiceInput 被触发")

        // 1. 检查麦克风权限
        if (!PermissionHelper.hasRecordAudio(this)) {
            Log.w(TAG, "缺少麦克风权限")
            Toast.makeText(this, "缺少麦克风权限，正在跳转授权", Toast.LENGTH_LONG).show()
            val i = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
            return
        }

        // 2. 检查开关
        if (!app.prefs.voiceInputEnabled) {
            Log.w(TAG, "语音输入开关已关闭")
            Toast.makeText(this, "语音输入已被关闭，请到主界面打开", Toast.LENGTH_SHORT).show()
            return
        }

        // 3. 检查设备是否支持语音识别
        if (!VoiceInputManager.isAvailable(this)) {
            Log.e(TAG, "设备不支持 SpeechRecognizer")
            Toast.makeText(
                this,
                "设备未配置语音识别引擎\n请到「系统设置 → 语言和输入法 → 语音输入」开启 Google 语音输入",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // 4. 若 TTS 正在朗读 → 先暂停再听音
        if (app.tts.isSpeaking) {
            Log.d(TAG, "TTS 正在朗读，先暂停")
            app.tts.pause()
        }

        // 5. 视觉反馈：悬浮球变红
        ballImageView?.setImageResource(R.drawable.floating_ball_red)

        Log.i(TAG, "开始语音识别...")
        Toast.makeText(this, "🎤 请说话…", Toast.LENGTH_SHORT).show()
        voiceInput.startListening()
    }

    /** 根据语音输入状态更新悬浮球视觉 */
    private fun updateBallState(state: VoiceInputManager.State) {
        when (state) {
            VoiceInputManager.State.LISTENING -> {
                ballImageView?.setImageResource(R.drawable.floating_ball_red)
                Toast.makeText(this, "聆听中…", Toast.LENGTH_SHORT).show()
            }
            VoiceInputManager.State.ERROR -> {
                ballImageView?.setImageResource(R.drawable.floating_ball_cyan)
                Toast.makeText(this, "识别出错", Toast.LENGTH_SHORT).show()
            }
            VoiceInputManager.State.IDLE -> {
                ballImageView?.setImageResource(R.drawable.floating_ball_cyan)
            }
        }
    }

    // ================= 菜单 =================

    private fun showMenu() {
        val menuContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12))
            setBackgroundResource(R.drawable.menu_bg)
            elevation = dpToPx(8).toFloat()
        }

        val items = listOf(
            "主界面" to { openMainActivity() },
            if (app.prefs.autoReadEnabled) "关闭自动朗读" to { toggleAutoRead(false) }
            else "开启自动朗读" to { toggleAutoRead(true) },
            "暂停朗读" to { app.tts.pause(); Toast.makeText(this, "已暂停", Toast.LENGTH_SHORT).show() },
            "隐藏悬浮球" to { hideFloating() }
        )

        items.forEach { (label, action) ->
            val tv = TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(0xFFE6EDF3.toInt())
                setPadding(dpToPx(8), dpToPx(10), dpToPx(8), dpToPx(10))
                isClickable = true
                setOnClickListener {
                    popup?.dismiss()
                    action()
                }
            }
            menuContainer.addView(tv)
        }

        val popup = PopupWindow(menuContainer,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            true).apply {
            isOutsideTouchable = true
            elevation = dpToPx(8).toFloat()
        }
        popup.showAtLocation(ballView, Gravity.NO_GRAVITY,
            (layoutParams?.x ?: 0) + dpToPx(Constants.FLOATING_BALL_SIZE_DP) + dpToPx(8),
            (layoutParams?.y ?: 0))
        this.popup = popup
    }

    private var popup: PopupWindow? = null

    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    private fun toggleAutoRead(enable: Boolean) {
        app.prefs.autoReadEnabled = enable
        Toast.makeText(
            this,
            if (enable) "自动朗读已开启，将朗读屏幕新增文本" else "自动朗读已关闭",
            Toast.LENGTH_SHORT
        ).show()
        // 通知无障碍服务感知变化
        ScreenReaderService.instance?.onAutoReadToggle(enable)
    }

    private fun hideFloating() {
        app.prefs.floatingEnabled = false
        stopSelf()
    }

    // ================= 通知 =================

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.CHANNEL_FLOATING,
                "悬浮球服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持悬浮球常驻显示"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, Constants.CHANNEL_FLOATING)
            .setContentTitle("VoiceAssist 运行中")
            .setContentText("悬浮球已显示，长按说话，单击打开菜单")
            .setSmallIcon(R.drawable.ic_mic)
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    // ================= 工具 =================

    private fun dpToPx(dp: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            Resources.getSystem().displayMetrics
        ).toInt()
}
