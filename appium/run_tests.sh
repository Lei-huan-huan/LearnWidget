#!/bin/bash
set -e

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
FIXTURES="$ROOT/appium/fixtures"
DEVICE_DIR="/sdcard/Download/test_collage"
PKG="com.lhh.imagenvideoprocessingapp"
LOCAL_PROPS="$ROOT/local.properties"

if [ -f "$LOCAL_PROPS" ]; then
    SDK_DIR="$(grep '^sdk.dir=' "$LOCAL_PROPS" | cut -d= -f2-)"
    if [ -n "$SDK_DIR" ]; then
        export ANDROID_HOME="$SDK_DIR"
        export ANDROID_SDK_ROOT="$SDK_DIR"
        export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/tools:$PATH"
    fi
fi

if [ -z "$ANDROID_HOME" ] && [ -z "$ANDROID_SDK_ROOT" ]; then
    echo "❌ 未找到 ANDROID_HOME，请配置 local.properties 或环境变量"
    exit 1
fi

cd "$ROOT/appium"

echo "📱 检查 adb 设备..."
if ! adb devices | grep -qE 'device$'; then
    echo "❌ 未检测到已连接的 Android 设备"
    exit 1
fi

echo "📂 推送测试图片到设备..."
adb shell mkdir -p "$DEVICE_DIR"
adb push "$FIXTURES/." "$DEVICE_DIR/"

echo "📦 安装 npm 依赖..."
if [ ! -d node_modules ]; then
    npm install
fi

echo "🧪 运行 Appium 拼图测试..."
npm run test:collage

echo "✅ Appium 测试完成"
