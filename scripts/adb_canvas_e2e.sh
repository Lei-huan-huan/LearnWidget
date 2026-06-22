#!/usr/bin/env bash
# adb 截图 + tap 自动化（不依赖 Appium / UiAutomator2）
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PKG="com.lhh.imagenvideoprocessingapp"
ACTIVITY="${PKG}/.ui.canvas.CanvasEditorActivity"
SCREEN_DIR="${ROOT}/scripts/screenshots"
TEST_IMAGE_DIR="/sdcard/Download/test_collage"

mkdir -p "$SCREEN_DIR"

log() { echo "[adb-e2e] $*"; }

require_device() {
  if ! adb get-state >/dev/null 2>&1; then
    echo "未检测到 adb 设备" >&2
    exit 1
  fi
}

screencap() {
  local name="$1"
  local path="${SCREEN_DIR}/${name}.png"
  adb exec-out screencap -p > "$path"
  log "截图已保存: $path"
}

tap() {
  local x="$1"
  local y="$2"
  log "tap ($x, $y)"
  adb shell input tap "$x" "$y"
}

swipe_rotate() {
  # 在画布中心附近模拟拖动旋转/缩放手柄
  local cx="${1:-540}"
  local cy="${2:-1200}"
  log "swipe 缩放/旋转手势"
  adb shell input swipe "$cx" "$cy" "$((cx + 180))" "$((cy + 180))" 400
}

push_fixtures() {
  if [[ -d "${ROOT}/appium/fixtures" ]]; then
    adb shell mkdir -p "$TEST_IMAGE_DIR"
    adb push "${ROOT}/appium/fixtures/." "$TEST_IMAGE_DIR/"
    log "测试图片已推送到 $TEST_IMAGE_DIR"
  fi
}

launch_canvas_test_mode() {
  adb shell am force-stop "$PKG"
  adb shell am start -n "$ACTIVITY" --es test_image_dir "$TEST_IMAGE_DIR"
  sleep 3
}

launch_from_home() {
  adb shell am force-stop "$PKG"
  adb shell am start -n "${PKG}/.MainActivity"
  sleep 2
  screencap "01_home"
  # 首页「画布贴图」按钮大致位置（1080p 竖屏参考，可按截图微调）
  tap 540 980
  sleep 2
}

save_canvas() {
  screencap "02_canvas"
  # 右上角「保存」大致位置（1080p 参考）
  tap 980 120
  sleep 2
  screencap "03_after_save"
}

check_logcat_success() {
  if adb logcat -d | grep -q "CanvasE2E.*export_success"; then
    log "logcat 检测到导出成功"
    return 0
  fi
  log "未在 logcat 中找到 export_success（可改用 AI 看截图判断）"
  return 1
}

usage() {
  cat <<EOF
用法:
  $0 test        # 推送测试图 → 直达画布 Activity → 截图 → 点保存
  $0 home        # 从首页点按钮进入画布（需按分辨率调整 tap 坐标）
  $0 cap [name]  # 仅截图，默认名称 screen

环境变量:
  SAVE_TAP_X / SAVE_TAP_Y   保存按钮坐标
  CANVAS_TAP_X / CANVAS_TAP_Y  首页画布按钮坐标

示例:
  SAVE_TAP_X=980 SAVE_TAP_Y=120 $0 test
  adb exec-out screencap -p > screen.png   # 手动截图给 AI 识别坐标
EOF
}

cmd="${1:-test}"
require_device

case "$cmd" in
  test)
    push_fixtures
    launch_canvas_test_mode
    screencap "canvas_loaded"
    swipe_rotate 540 1300
    sleep 1
    screencap "canvas_transformed"
    tap "${SAVE_TAP_X:-980}" "${SAVE_TAP_Y:-120}"
    sleep 2
    screencap "saved"
    ;;
  home)
    launch_from_home
    tap "${CANVAS_TAP_X:-540}" "${CANVAS_TAP_Y:-980}"
    sleep 2
    screencap "canvas_opened"
    tap "${SAVE_TAP_X:-980}" "${SAVE_TAP_Y:-120}"
    screencap "saved"
    ;;
  cap)
    screencap "${2:-screen}"
    ;;
  *)
    usage
    exit 1
    ;;
esac

log "完成。把 ${SCREEN_DIR} 里的截图发给 AI 可自动识别下一步 tap 坐标。"
