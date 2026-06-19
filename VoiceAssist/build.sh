#!/usr/bin/env bash
# 一键编译 Debug APK 的脚本（macOS / Linux 通用）
# 使用方法：在项目根目录执行  bash build.sh
# 首次执行会自动下载 gradle-wrapper.jar

set -e

cd "$(dirname "$0")"

# 如果没有 gradle wrapper jar，先尝试用系统 gradle 生成
if [ ! -f "gradle/wrapper/gradle-wrapper.jar" ]; then
    echo "未检测到 gradle-wrapper.jar，尝试用系统 gradle 生成..."
    if command -v gradle > /dev/null 2>&1; then
        gradle wrapper --gradle-version 8.7
    else
        echo "❌ 未找到 gradle 命令，请先安装 gradle 或用 Android Studio 打开项目自动生成"
        exit 1
    fi
fi

# 给 gradlew 加可执行权限
chmod +x gradlew 2>/dev/null || true

# 编译 Debug APK
if [ -f "./gradlew" ]; then
    ./gradlew assembleDebug
else
    gradle assembleDebug
fi

APK=app/build/outputs/apk/debug/app-debug.apk
if [ -f "$APK" ]; then
    echo ""
    echo "✅ 编译成功！APK 路径："
    echo "   $(pwd)/$APK"
    echo ""
    echo "安装到设备："
    echo "   adb install -r $APK"
else
    echo "❌ 未找到产物 APK，请查看上面的编译输出"
    exit 1
fi
