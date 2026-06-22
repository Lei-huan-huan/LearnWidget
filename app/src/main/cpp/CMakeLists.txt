cmake_minimum_required(VERSION 3.22.1)
project(imagenvideoprocessingapp)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(JPEG_TURBO_ROOT ${CMAKE_CURRENT_SOURCE_DIR}/third_party/libjpeg-turbo/prebuilt/${ANDROID_ABI})
set(JPEG_TURBO_INCLUDE ${JPEG_TURBO_ROOT}/include)
set(JPEG_TURBO_LIB ${JPEG_TURBO_ROOT}/lib/libturbojpeg.a)

if(NOT EXISTS ${JPEG_TURBO_LIB})
    message(FATAL_ERROR
        "libjpeg-turbo prebuilt not found: ${JPEG_TURBO_LIB}\n"
        "Run: bash app/scripts/build_libjpeg_turbo_arm64.sh")
endif()

add_library(turbojpeg STATIC IMPORTED)
set_target_properties(turbojpeg PROPERTIES IMPORTED_LOCATION ${JPEG_TURBO_LIB})

add_library(${CMAKE_PROJECT_NAME} SHARED
    jni/image_engine_jni.cpp
    codec/jpeg_decoder.cpp
)

target_include_directories(${CMAKE_PROJECT_NAME} PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${JPEG_TURBO_INCLUDE}
)

target_link_libraries(${CMAKE_PROJECT_NAME}
    android
    log
    jnigraphics
    turbojpeg
)
