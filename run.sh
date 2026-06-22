#!/bin/bash
set -e

PKG="com.lhh.imagenvideoprocessingapp"
ACT=".MainActivity"

echo "🧹 执行 clean..."
./gradlew clean

echo "🔧 开始编译 china Debug APK..."
./gradlew assembleChinaDebug

APK=app/build/outputs/apk/china/debug/app-china-debug.apk

if [ ! -f "$APK" ]; then
    echo "❌ APK 未找到：$APK"
    exit 1
fi

echo "📦 APK 编译完成：$APK"

echo "🗑 卸载旧版本 APK..."
adb uninstall "$PKG" || true

echo "📲 安装 APK 到真机..."
adb install -r "$APK"

echo "🚀 启动 MainActivity..."
adb shell am start -n "$PKG/$ACT"

if [ -n "$SKIP_LOGCAT" ]; then
    echo "✅ 安装完成（SKIP_LOGCAT=1，跳过 logcat）"
else
    echo "📜 打印日志（Ctrl + C 退出）"
    adb logcat
fi
