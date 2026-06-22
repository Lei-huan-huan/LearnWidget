#!/usr/bin/env bash
# 使用 Android NDK 交叉编译 libjpeg-turbo（arm64-v8a）
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK" ]]; then
  NDK="${HOME}/Library/Android/sdk/ndk/27.0.12077973"
fi

if [[ ! -d "$NDK" ]]; then
  echo "未找到 NDK，请设置 ANDROID_NDK_HOME" >&2
  exit 1
fi

VERSION="3.0.4"
ABI="arm64-v8a"
SRC_DIR="${ROOT_DIR}/app/.third_party/libjpeg-turbo-src"
BUILD_DIR="${ROOT_DIR}/app/.third_party/libjpeg-turbo-build/${ABI}"
INSTALL_DIR="${ROOT_DIR}/app/src/main/cpp/third_party/libjpeg-turbo/prebuilt/${ABI}"

mkdir -p "${BUILD_DIR}" "${INSTALL_DIR}"

if [[ ! -d "${SRC_DIR}/.git" ]]; then
  echo ">> 拉取 libjpeg-turbo ${VERSION}"
  rm -rf "${SRC_DIR}"
  git clone --depth 1 --branch "${VERSION}" \
    https://github.com/libjpeg-turbo/libjpeg-turbo.git "${SRC_DIR}"
fi

echo ">> 配置 CMake (ABI=${ABI})"
cmake -S "${SRC_DIR}" -B "${BUILD_DIR}" \
  -DCMAKE_TOOLCHAIN_FILE="${NDK}/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI="${ABI}" \
  -DANDROID_PLATFORM=android-24 \
  -DCMAKE_BUILD_TYPE=Release \
  -DENABLE_SHARED=OFF \
  -DENABLE_STATIC=ON \
  -DWITH_TURBOJPEG=ON \
  -DWITH_JAVA=OFF \
  -DWITH_SIMD=ON \
  -DCMAKE_INSTALL_PREFIX="${INSTALL_DIR}"

echo ">> 编译并安装"
cmake --build "${BUILD_DIR}" --target install -j"$(sysctl -n hw.ncpu 2>/dev/null || nproc)"

echo ">> 精简 prebuilt（仅保留头文件 + libturbojpeg.a）"
LICENSE_SRC="${INSTALL_DIR}/share/doc/libjpeg-turbo/LICENSE.md"
if [[ -f "${LICENSE_SRC}" ]]; then
  cp "${LICENSE_SRC}" "${INSTALL_DIR}/../LICENSE.md"
fi
rm -rf \
  "${INSTALL_DIR}/bin" \
  "${INSTALL_DIR}/share" \
  "${INSTALL_DIR}/lib/cmake" \
  "${INSTALL_DIR}/lib/pkgconfig" \
  "${INSTALL_DIR}/lib/libjpeg.a"

echo ">> 完成: ${INSTALL_DIR}"
ls -la "${INSTALL_DIR}/include" "${INSTALL_DIR}/lib" || true
