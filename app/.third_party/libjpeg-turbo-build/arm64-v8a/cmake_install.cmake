# Install script for directory: /Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src

# Set the install prefix
if(NOT DEFINED CMAKE_INSTALL_PREFIX)
  set(CMAKE_INSTALL_PREFIX "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/src/main/cpp/third_party/libjpeg-turbo/prebuilt/arm64-v8a")
endif()
string(REGEX REPLACE "/$" "" CMAKE_INSTALL_PREFIX "${CMAKE_INSTALL_PREFIX}")

# Set the install configuration name.
if(NOT DEFINED CMAKE_INSTALL_CONFIG_NAME)
  if(BUILD_TYPE)
    string(REGEX REPLACE "^[^A-Za-z0-9_]+" ""
           CMAKE_INSTALL_CONFIG_NAME "${BUILD_TYPE}")
  else()
    set(CMAKE_INSTALL_CONFIG_NAME "Release")
  endif()
  message(STATUS "Install configuration: \"${CMAKE_INSTALL_CONFIG_NAME}\"")
endif()

# Set the component getting installed.
if(NOT CMAKE_INSTALL_COMPONENT)
  if(COMPONENT)
    message(STATUS "Install component: \"${COMPONENT}\"")
    set(CMAKE_INSTALL_COMPONENT "${COMPONENT}")
  else()
    set(CMAKE_INSTALL_COMPONENT)
  endif()
endif()

# Install shared libraries without execute permission?
if(NOT DEFINED CMAKE_INSTALL_SO_NO_EXE)
  set(CMAKE_INSTALL_SO_NO_EXE "0")
endif()

# Is this installation the result of a crosscompile?
if(NOT DEFINED CMAKE_CROSSCOMPILING)
  set(CMAKE_CROSSCOMPILING "TRUE")
endif()

# Set path to fallback-tool for dependency-resolution.
if(NOT DEFINED CMAKE_OBJDUMP)
  set(CMAKE_OBJDUMP "/Users/leihuanhuan/Library/Android/sdk/ndk/27.0.12077973/toolchains/llvm/prebuilt/darwin-x86_64/bin/llvm-objdump")
endif()

if(NOT CMAKE_INSTALL_LOCAL_ONLY)
  # Include the install script for the subdirectory.
  include("/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/simd/cmake_install.cmake")
endif()

if(NOT CMAKE_INSTALL_LOCAL_ONLY)
  # Include the install script for the subdirectory.
  include("/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/md5/cmake_install.cmake")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "lib" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib" TYPE STATIC_LIBRARY FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/libturbojpeg.a")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "bin" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/bin" TYPE PROGRAM RENAME "tjbench" FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/tjbench-static")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "include" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/include" TYPE FILE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/turbojpeg.h")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "lib" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib" TYPE STATIC_LIBRARY FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/libjpeg.a")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "bin" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/bin" TYPE PROGRAM RENAME "cjpeg" FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/cjpeg-static")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "bin" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/bin" TYPE PROGRAM RENAME "djpeg" FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/djpeg-static")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "bin" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/bin" TYPE PROGRAM RENAME "jpegtran" FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/jpegtran-static")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "bin" OR NOT CMAKE_INSTALL_COMPONENT)
  if(EXISTS "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/rdjpgcom" AND
     NOT IS_SYMLINK "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/rdjpgcom")
    file(RPATH_CHECK
         FILE "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/rdjpgcom"
         RPATH "")
  endif()
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/bin" TYPE EXECUTABLE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/rdjpgcom")
  if(EXISTS "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/rdjpgcom" AND
     NOT IS_SYMLINK "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/rdjpgcom")
    if(CMAKE_INSTALL_DO_STRIP)
      execute_process(COMMAND "/Users/leihuanhuan/Library/Android/sdk/ndk/27.0.12077973/toolchains/llvm/prebuilt/darwin-x86_64/bin/llvm-strip" "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/rdjpgcom")
    endif()
  endif()
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "bin" OR NOT CMAKE_INSTALL_COMPONENT)
  if(EXISTS "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/wrjpgcom" AND
     NOT IS_SYMLINK "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/wrjpgcom")
    file(RPATH_CHECK
         FILE "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/wrjpgcom"
         RPATH "")
  endif()
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/bin" TYPE EXECUTABLE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/wrjpgcom")
  if(EXISTS "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/wrjpgcom" AND
     NOT IS_SYMLINK "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/wrjpgcom")
    if(CMAKE_INSTALL_DO_STRIP)
      execute_process(COMMAND "/Users/leihuanhuan/Library/Android/sdk/ndk/27.0.12077973/toolchains/llvm/prebuilt/darwin-x86_64/bin/llvm-strip" "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/bin/wrjpgcom")
    endif()
  endif()
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "doc" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/share/doc/libjpeg-turbo" TYPE FILE FILES
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/README.ijg"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/README.md"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/example.c"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/tjexample.c"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/libjpeg.txt"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/structure.txt"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/usage.txt"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/wizard.txt"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/LICENSE.md"
    )
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "man" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/share/man/man1" TYPE FILE FILES
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/cjpeg.1"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/djpeg.1"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/jpegtran.1"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/rdjpgcom.1"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/wrjpgcom.1"
    )
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "lib" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/pkgconfig" TYPE FILE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/pkgscripts/libjpeg.pc")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "lib" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/pkgconfig" TYPE FILE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/pkgscripts/libturbojpeg.pc")
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "lib" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo" TYPE FILE FILES
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/pkgscripts/libjpeg-turboConfig.cmake"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/pkgscripts/libjpeg-turboConfigVersion.cmake"
    )
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "lib" OR NOT CMAKE_INSTALL_COMPONENT)
  if(EXISTS "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo/libjpeg-turboTargets.cmake")
    file(DIFFERENT _cmake_export_file_changed FILES
         "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo/libjpeg-turboTargets.cmake"
         "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/CMakeFiles/Export/f0d506f335508d6549928070f26fb787/libjpeg-turboTargets.cmake")
    if(_cmake_export_file_changed)
      file(GLOB _cmake_old_config_files "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo/libjpeg-turboTargets-*.cmake")
      if(_cmake_old_config_files)
        string(REPLACE ";" ", " _cmake_old_config_files_text "${_cmake_old_config_files}")
        message(STATUS "Old export file \"$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo/libjpeg-turboTargets.cmake\" will be replaced.  Removing files [${_cmake_old_config_files_text}].")
        unset(_cmake_old_config_files_text)
        file(REMOVE ${_cmake_old_config_files})
      endif()
      unset(_cmake_old_config_files)
    endif()
    unset(_cmake_export_file_changed)
  endif()
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo" TYPE FILE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/CMakeFiles/Export/f0d506f335508d6549928070f26fb787/libjpeg-turboTargets.cmake")
  if(CMAKE_INSTALL_CONFIG_NAME MATCHES "^([Rr][Ee][Ll][Ee][Aa][Ss][Ee])$")
    file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libjpeg-turbo" TYPE FILE FILES "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/CMakeFiles/Export/f0d506f335508d6549928070f26fb787/libjpeg-turboTargets-release.cmake")
  endif()
endif()

if(CMAKE_INSTALL_COMPONENT STREQUAL "include" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/include" TYPE FILE FILES
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/jconfig.h"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/jerror.h"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/jmorecfg.h"
    "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-src/jpeglib.h"
    )
endif()

string(REPLACE ";" "\n" CMAKE_INSTALL_MANIFEST_CONTENT
       "${CMAKE_INSTALL_MANIFEST_FILES}")
if(CMAKE_INSTALL_LOCAL_ONLY)
  file(WRITE "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/install_local_manifest.txt"
     "${CMAKE_INSTALL_MANIFEST_CONTENT}")
endif()
if(CMAKE_INSTALL_COMPONENT)
  if(CMAKE_INSTALL_COMPONENT MATCHES "^[a-zA-Z0-9_.+-]+$")
    set(CMAKE_INSTALL_MANIFEST "install_manifest_${CMAKE_INSTALL_COMPONENT}.txt")
  else()
    string(MD5 CMAKE_INST_COMP_HASH "${CMAKE_INSTALL_COMPONENT}")
    set(CMAKE_INSTALL_MANIFEST "install_manifest_${CMAKE_INST_COMP_HASH}.txt")
    unset(CMAKE_INST_COMP_HASH)
  endif()
else()
  set(CMAKE_INSTALL_MANIFEST "install_manifest.txt")
endif()

if(NOT CMAKE_INSTALL_LOCAL_ONLY)
  file(WRITE "/Users/leihuanhuan/AndroidStudio Projects/ImageNVideoProcessingApp/app/.third_party/libjpeg-turbo-build/arm64-v8a/${CMAKE_INSTALL_MANIFEST}"
     "${CMAKE_INSTALL_MANIFEST_CONTENT}")
endif()
