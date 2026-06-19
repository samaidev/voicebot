package com.zai.voiceassist.manager

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * 权限统一管理。负责检查与跳转：
 *  1. RECORD_AUDIO — 普通运行时权限
 *  2. SYSTEM_ALERT_WINDOW — 悬浮窗（特殊权限，需跳「显示在其他应用上层」设置页）
 *  3. BIND_ACCESSIBILITY_SERVICE — 无障碍（特殊权限，需跳「无障碍服务」设置页）
 *
 * Android 10 (API 29) 起均无变化，逻辑稳定。
 */
object PermissionHelper {

    fun hasRecordAudio(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    fun hasOverlay(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            Settings.canDrawOverlays(ctx)
        else true

    /** 跳到「显示在其他应用上层」权限页 */
    fun requestOverlay(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${activity.packageName}")
            )
            activity.startActivity(intent)
        }
    }

    /** 跳到「无障碍服务」设置页 */
    fun requestAccessibility(ctx: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    }

    /**
     * 检查指定的无障碍服务是否已开启。
     * 需要知道目标服务的 ComponentName：com.zai.voiceassist/.service.ScreenReaderService
     */
    fun isAccessibilityEnabled(ctx: Context, serviceName: String): Boolean {
        val expected = serviceName
        val enabled = Settings.Secure.getString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(":").any { it.equals(expected, ignoreCase = true) }
    }
}
