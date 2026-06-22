cmake_minimum_required(VERSION 3.22.1)

project(MagicBeautify)

set(SRC_DIR ${CMAKE_CURRENT_SOURCE_DIR}/src/main/jni)

add_library(MagicBeautify SHARED
    ${SRC_DIR}/MagicJni.cpp
    ${SRC_DIR}/bitmap/BitmapOperation.cpp
    ${SRC_DIR}/bitmap/Conversion.cpp
    ${SRC_DIR}/beautify/MagicBeautify.cpp
)

target_include_directories(MagicBeautify PRIVATE ${SRC_DIR})

find_library(log-lib log)
find_library(jnigraphics-lib jnigraphics)

target_link_libraries(MagicBeautify ${log-lib} ${jnigraphics-lib})

set_target_properties(MagicBeautify PROPERTIES CXX_STANDARD 11 CXX_STANDARD_REQUIRED ON)
