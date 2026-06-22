#include "jpeg_decoder.hpp"

#include <algorithm>
#include <cstdio>
#include <string>
#include <vector>

#include <turbojpeg.h>

namespace codec {

namespace {

std::string readFileToString(const std::string& path) {
    FILE* file = fopen(path.c_str(), "rb");
    if (file == nullptr) {
        return {};
    }
    if (fseek(file, 0, SEEK_END) != 0) {
        fclose(file);
        return {};
    }
    const long size = ftell(file);
    if (size <= 0) {
        fclose(file);
        return {};
    }
    if (fseek(file, 0, SEEK_SET) != 0) {
        fclose(file);
        return {};
    }
    std::string buffer(static_cast<size_t>(size), '\0');
    const size_t read = fread(buffer.data(), 1, buffer.size(), file);
    fclose(file);
    if (read != buffer.size()) {
        return {};
    }
    return buffer;
}

// 在 turbojpeg 支持的缩放因子中，选取不超过 max 尺寸且面积最大的组合。
tjscalingfactor chooseScalingFactor(int srcWidth, int srcHeight, int maxWidth, int maxHeight) {
    int numScalingFactors = 0;
    const tjscalingfactor* scalingFactors = tjGetScalingFactors(&numScalingFactors);

    tjscalingfactor chosen {1, 1};
    int bestArea = 0;
    for (int i = 0; i < numScalingFactors; ++i) {
        const int w = TJSCALED(srcWidth, scalingFactors[i]);
        const int h = TJSCALED(srcHeight, scalingFactors[i]);
        if (w <= maxWidth && h <= maxHeight) {
            const int area = w * h;
            if (area > bestArea) {
                bestArea = area;
                chosen = scalingFactors[i];
            }
        }
    }
    return chosen;
}

}  // namespace

bool decodeJpegFile(
    const std::string& path,
    int maxWidth,
    int maxHeight,
    DecodedImage& out,
    std::string& error) {
    out = {};
    if (maxWidth <= 0 || maxHeight <= 0) {
        error = "invalid max dimensions";
        return false;
    }

    const std::string jpegBytes = readFileToString(path);
    if (jpegBytes.empty()) {
        error = "failed to read file: " + path;
        return false;
    }

    tjhandle handle = tjInitDecompress();
    if (handle == nullptr) {
        error = "tjInitDecompress failed";
        return false;
    }

    int srcWidth = 0;
    int srcHeight = 0;
    int subsample = 0;
    int colorspace = 0;
    if (tjDecompressHeader3(
            handle,
            reinterpret_cast<const unsigned char*>(jpegBytes.data()),
            jpegBytes.size(),
            &srcWidth,
            &srcHeight,
            &subsample,
            &colorspace) != 0) {
        error = tjGetErrorStr2(handle);
        tjDestroy(handle);
        return false;
    }

    if (srcWidth <= 0 || srcHeight <= 0) {
        error = "invalid jpeg dimensions";
        tjDestroy(handle);
        return false;
    }

    const tjscalingfactor scalingFactor = chooseScalingFactor(
        srcWidth, srcHeight, maxWidth, maxHeight);
    const int dstWidth = TJSCALED(srcWidth, scalingFactor);
    const int dstHeight = TJSCALED(srcHeight, scalingFactor);

    std::vector<unsigned char> rgba(
        static_cast<size_t>(dstWidth) * static_cast<size_t>(dstHeight) * 4U);

    if (tjDecompress2(
            handle,
            reinterpret_cast<const unsigned char*>(jpegBytes.data()),
            jpegBytes.size(),
            rgba.data(),
            dstWidth,
            0,
            dstHeight,
            TJPF_RGBA,
            TJFLAG_FASTDCT | TJFLAG_FASTUPSAMPLE) != 0) {
        error = tjGetErrorStr2(handle);
        tjDestroy(handle);
        return false;
    }

    tjDestroy(handle);

    out.width = dstWidth;
    out.height = dstHeight;
    out.rgba.assign(rgba.begin(), rgba.end());
    return true;
}

const char* engineVersion() {
    return "libjpeg-turbo/3.0.4 arm64-v8a";
}

}  // namespace codec
