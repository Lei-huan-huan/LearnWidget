#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace codec {

struct DecodedImage {
    int width = 0;
    int height = 0;
    std::vector<uint8_t> rgba;
};

/** 解码 JPEG 并按 max 边缩放，输出 RGBA8888 */
bool decodeJpegFile(
    const std::string& path,
    int maxWidth,
    int maxHeight,
    DecodedImage& out,
    std::string& error);

const char* engineVersion();

}  // namespace codec
