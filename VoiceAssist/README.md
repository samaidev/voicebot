# VoiceAssist — 悬浮球语音助手

一个 Android 工具型 APK：在任意界面常驻一个可拖动的悬浮圆圈，**长按说话识别并自动替换剪贴板**，**开启自动朗读后实时朗读屏幕新增文本**，**单击暂停朗读**。

> 最低支持：Android 10 (API 29)
> 目标版本：Android 14 (API 34)
> 语言：Kotlin + Jetpack Compose
> ASR / TTS：Android 原生 `SpeechRecognizer` + `TextToSpeech`（无需第三方 API Key）

---

## 一、功能总览

| 手势 / 操作 | 功能 |
|---|---|
| **拖动悬浮球** | 在屏幕上自由移动位置 |
| **单击悬浮球** | 若 TTS 正在朗读 → 暂停朗读；否则弹出快捷菜单 |
| **长按悬浮球** | 启动语音识别（松手结束），识别结果自动替换系统剪贴板 |
| **菜单 → 主界面** | 打开 App 主界面 |
| **菜单 → 开启/关闭自动朗读** | 切换屏幕文本朗读开关 |
| **菜单 → 暂停朗读** | 立即停止当前 TTS |
| **菜单 → 隐藏悬浮球** | 关闭悬浮球服务 |

主界面三个 Tab：
1. **功能**：悬浮球启停、ASR / 自动朗读 / 开机自启开关、权限检查
2. **历史**：最近 ASR 识别结果 + TTS 朗读记录
3. **设置**：TTS 语速 / 音调 / 悬浮球颜色 / 应用信息

---

## 二、项目结构

```
VoiceAssist/
├── build.gradle.kts                      # 根 Gradle 配置
├── settings.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
├── README.md
└── app/
    ├── build.gradle.kts                  # 应用模块 Gradle 配置
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/zai/voiceassist/
        │   ├── VoiceApp.kt               # Application 入口
        │   ├── MainActivity.kt           # 主界面 + 底部导航
        │   ├── service/
        │   │   ├── FloatingService.kt    # 悬浮球前台服务
        │   │   └── ScreenReaderService.kt# 无障碍服务（监听屏幕文本）
        │   ├── manager/
        │   │   ├── VoiceInputManager.kt  # 语音识别封装
        │   │   ├── TtsManager.kt         # TTS 封装
        │   │   ├── ClipboardHelper.kt    # 剪贴板操作
        │   │   └── PermissionHelper.kt   # 权限检查 / 跳转
        │   ├── ui/
        │   │   ├── theme/                # Color / Type / Theme
        │   │   ├── components/Components.kt
        │   │   └── screens/
        │   │       ├── HomeScreen.kt
        │   │       ├── HistoryScreen.kt
        │   │       └── SettingsScreen.kt
        │   ├── data/
        │   │   ├── PrefsManager.kt       # 偏好设置
        │   │   └── HistoryRecord.kt      # 历史记录数据 + 持久化
        │   └── util/Constants.kt
        └── res/
            ├── drawable/                 # 悬浮球图标、菜单背景、应用图标
            ├── mipmap-anydpi-v26/        # 自适应启动图标
            ├── values/                   # colors / strings / themes
            ├── values-night/
            └── xml/
                ├── accessibility_service_config.xml
                └── backup_rules.xml
```

---

## 三、导入与编译

### 1. 用 Android Studio 打开

1. 解压 `VoiceAssist.zip` 到任意目录
2. 启动 **Android Studio Hedgehog (2023.1.1) 或更高版本**
3. `File → Open` 选择解压后的 `VoiceAssist/` 目录
4. 等待 Gradle Sync 完成（首次会自动下载依赖，约 5-10 分钟）

> 推荐的 Android Studio 版本：**Hedgehog 2023.1.1 + JDK 17**，Gradle 8.7。

### 2. 编译 Debug APK

```bash
# 命令行编译（项目根目录执行）
./gradlew assembleDebug

# 产物路径
app/build/outputs/apk/debug/app-debug.apk
```

或在 Android Studio 中：
- `Build → Build Bundle(s)/APK(s) → Build APK(s)`
- 完成后点击通知栏 `locate` 找到 APK

### 3. 安装到设备

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

或直接将 APK 传到手机点击安装。

> ⚠️ 首次安装时 Android 会提示「未知来源」，请允许。

---

## 四、首次使用流程

1. 打开 VoiceAssist
2. App 会自动请求 **麦克风权限**，请允许
3. 主界面会显示三个权限状态徽章，请逐一点击授权：
   - **悬浮窗权限** → 跳转「显示在其他应用上层」开关页
   - **麦克风权限** → 跳转应用详情页
   - **无障碍服务** → 跳转「已安装服务」列表，找到 `VoiceAssist 屏幕朗读` 并开启
4. 三个权限都变绿后，点击 **「启动悬浮球」**
5. 桌面 / 任意 App 上会出现青蓝色圆球
   - 长按说话 → 自动识别 → 自动写入剪贴板（可在任意输入框长按粘贴）
   - 单击圆球 → 弹出菜单 → 「开启自动朗读」
   - 切到聊天 / 阅读类 App，新消息出现时会自动 TTS 朗读
   - 单击圆球 → 立即暂停朗读

---

## 五、关键技术点说明

### 5.1 悬浮球手势三态判定

`FloatingService.handleTouch()` 中实现：

| 阶段 | 处理 |
|---|---|
| `ACTION_DOWN` | 记录起点，启动 500ms 长按定时器 |
| `ACTION_MOVE` | 若位移 > 12px → 取消长按定时器，进入拖动 |
| `ACTION_UP` | 若长按未触发：TTS 在朗读则暂停，否则弹菜单；若长按已触发：停止语音识别 |

### 5.2 语音识别流程

`VoiceInputManager` 基于 `SpeechRecognizer`：

```
长按悬浮球
  → startListening() with EXTRA_LANGUAGE="zh-CN"
  → onPartialResults 实时部分结果
  → onResults 最终文本
    → historyStore.add("asr", text)
    → clipboard.replaceText(text)   ← 关键：替换剪贴板
    → onResult 回调通知 UI
```

松手时调用 `stopListening()` 让系统立即返回当前结果。

### 5.3 屏幕朗读流程

`ScreenReaderService` 继承 `AccessibilityService`：

```
autoReadEnabled = true
  → onAutoReadToggle(true) 时清空快照并对当前页面建立基线
  → 后续每次 TYPE_WINDOW_CONTENT_CHANGED 事件
    → scheduleExtract() 节流 400ms
    → rootInActiveWindow 递归收集所有节点文本
    → 与上次快照按行 diff，得出新增行
    → 跳过最近 200 条已朗读过的相同文本
    → app.tts.speak(newText)
```

### 5.4 TTS 单击暂停

`TtsManager.pause()` 直接调用 `TextToSpeech.stop()`，瞬间停止。

### 5.5 前台服务保活

`FloatingService` 通过 `startForeground` + 通知渠道保活，避免被系统回收。Android 14+ 在 Manifest 中声明了 `foregroundServiceType="mediaPlayback|microphone"`，对应 `FOREGROUND_SERVICE_MICROPHONE` 和 `FOREGROUND_SERVICE_MEDIA_PLAYBACK` 权限。

---

## 六、常见问题排查

### Q1：悬浮球不显示
- 检查主界面权限徽章：悬浮窗权限是否变绿
- 检查通知权限：Android 13+ 需要允许 VoiceAssist 通知
- 检查电池优化：将 VoiceAssist 加入「不受限」应用

### Q2：长按没反应 / 提示「缺少麦克风权限」
- 主界面 → 权限状态 → 授予麦克风权限
- 部分机型需在「应用详情 → 权限 → 麦克风」中设为「仅在使用时允许」

### Q3：语音识别无结果 / 报错
- Android 原生 `SpeechRecognizer` 依赖系统 ASR 引擎，国产 ROM 可能默认禁用
- 解决：在系统设置 → 语言和输入法 → 语音输入 → 启用 Google 语音输入（或其他引擎）
- 也可在 `VoiceInputManager` 中将 `EXTRA_LANGUAGE` 改为 `"en-US"` 测试英文

### Q4：自动朗读无效果
- 确认主界面「自动朗读」开关已打开
- 确认无障碍服务已开启（主界面徽章应为绿色）
- 部分应用（如微信、QQ）的聊天气泡使用了自定义 View，无障碍可能拿不到文本，需在系统设置中开启「使用服务」对应的「触摸探索」或「快捷启用」相关选项

### Q5：TTS 朗读不自然 / 中文发音奇怪
- 系统设置 → 语言和输入法 → 文字转语音输出 → 选择中文 TTS 引擎
- 设置页可调节语速 / 音调
- 推荐安装「搜狗语音」「讯飞语音」等第三方 TTS 引擎

---

## 七、自定义与扩展

### 7.1 切换 ASR 后端为云端

替换 `VoiceInputManager.kt` 中的 `SpeechRecognizer` 为 HTTP 调用即可，例如接入 Z.ai ASR：

```kotlin
// 伪代码
val audioBuffer = ... // 从 AudioRecord 录制 PCM
val text = zaiAsrClient.recognize(audioBuffer) // HTTP 上传
clipboard.replaceText(text)
```

### 7.2 切换 TTS 后端为云端

`TtsManager.speak()` 改为：

```kotlin
val audio = zaiTtsClient.synthesize(text) // 返回 MP3/PCM
audioPlayer.play(audio)
```

注意：云端 TTS 通常比系统 TTS 延迟高 200-500ms，不适合实时朗读。

### 7.3 增加开机自启

Manifest 已声明 `RECEIVE_BOOT_COMPLETED` 权限，只需新增一个 `BroadcastReceiver`：

```kotlin
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (VoiceApp.get().prefs.autoStartEnabled) {
                FloatingService.start(context)
            }
        }
    }
}
```

并在 Manifest 中注册：

```xml
<receiver android:name=".BootReceiver" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
    </intent-filter>
</receiver>
```

### 7.4 调整悬浮球大小 / 颜色

- 大小：修改 `Constants.FLOATING_BALL_SIZE_DP`
- 颜色：修改 `res/drawable/ball_bg.xml` 的 `startColor` / `centerColor` / `endColor`

---

## 八、隐私声明

- App **不上传任何数据到服务器**，所有语音识别 / 朗读均通过 Android 系统服务完成
- 历史记录仅保存在本机 SharedPreferences，可随时在「历史」Tab 清空
- 无障碍服务仅监听文本变化用于朗读，不记录也不上传
- 剪贴板写入仅由用户主动长按触发，App 不会主动修改剪贴板

---

## 九、版本记录

| 版本 | 日期 | 变更 |
|---|---|---|
| 1.0.0 | 2025-06-19 | 首版：悬浮球、语音输入、屏幕朗读、TTS 暂停 |
