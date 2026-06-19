package com.zai.voiceassist.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** 深色主题色板 - 始终深色（极简科技风 App 默认深色） */
private val DarkColorScheme = darkColorScheme(
    primary = Colors.AccentCyan,
    onPrimary = Colors.BgPrimary,
    primaryContainer = Colors.AccentCyan.copy(alpha = 0.15f),
    onPrimaryContainer = Colors.AccentCyan,
    secondary = Colors.AccentBlue,
    onSecondary = Colors.TextPrimary,
    tertiary = Colors.AccentPurple,
    background = Colors.BgPrimary,
    onBackground = Colors.TextPrimary,
    surface = Colors.BgCard,
    onSurface = Colors.TextPrimary,
    surfaceVariant = Colors.BgCardAlt,
    onSurfaceVariant = Colors.TextSecondary,
    error = Colors.AccentRed,
    outline = Colors.Border,
    outlineVariant = Colors.BgElevated
)

@Composable
fun VoiceAssistTheme(
    darkTheme: Boolean = true,    // 始终深色
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            dynamicDarkColorScheme(context)
        }
        else -> DarkColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Colors.BgPrimary.toArgb()
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
