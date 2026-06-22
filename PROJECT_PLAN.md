# ImageNVideoProcessingApp — 图片编辑 & 拼图 App 技术方案

> 版本：v1.2（MVVM + View 体系）  
> 日期：2026-06-18  
> 目标市场：**中国境内**（华为/小米/OPPO/vivo 等）+ **global** 海外 flavor  
> UI 方案：**View + ViewBinding**（非 Compose）  
> 架构：**MVVM + StateFlow + Coroutines**  
> 项目现状：Android 工程，CMake/NDK，多渠道 `china` / `global` flavor

---

## 目录

1. [产品定位与功能清单](#1-产品定位与功能清单)
2. [整体架构（性能优先）](#2-整体架构性能优先)
3. [NDK 层设计](#3-ndk-层设计)
4. [推荐集成库清单](#4-推荐集成库清单)
5. [Android 层技术栈](#5-android-层技术栈)
6. [人脸识别 / 检测方案（免费）](#6-人脸识别--检测方案免费)
7. [性能优化策略](#7-性能优化策略)
8. [模块划分与目录结构](#8-模块划分与目录结构)
9. [开发阶段规划](#9-开发阶段规划)
10. [风险与注意事项](#10-风险与注意事项)
11. [附录：依赖版本参考](#11-附录依赖版本参考)

> **v1.2 变更摘要**：确定 **MVVM + StateFlow + Coroutines + Glide**；UI 采用 **View/ViewBinding**（相机/GL 高性能场景）；Compose 暂不引入。

---

## 1. 产品定位与功能清单

### 1.1 产品定位

面向 **中国境内** C 端用户的轻量、高性能图片编辑与拼图工具，核心卖点：

- **全链路本地处理**，符合国内隐私合规预期（不上传原图、不依赖境外云服务）
- 大图/多图场景流畅（NDK + GPU 加速）
- **全机型覆盖**：华为、荣耀、小米、OPPO、vivo 等，不依赖 Google 服务
- 模板丰富、操作直观；分享对接系统分享（可扩展微信/QQ）

### 1.2 国内市场约束（架构前置条件）

| 约束 | 说明 | 技术决策 |
|------|------|----------|
| **无 GMS** | 华为 2019 年后新机、多数国行 ROM 无/弱 Google 框架 | ❌ 不依赖 ML Kit、Firebase、Play Services |
| **应用分发** | 华为、小米、OPPO、vivo、应用宝、酷安等 | 自行适配各商店审核规则；无 Play Store |
| **隐私合规** | 《个人信息保护法》《网络安全法》、App 备案 | 本地 AI、最小权限、隐私政策 + 首次告知 |
| **分享习惯** | 微信、QQ、微博、抖音 | 系统 `Intent.ACTION_SEND` 优先；SDK 按需接入 |
| **芯片多样** | 麒麟、骁龙、天玑、澎湃等 | NDK 走标准 ARM NEON；各芯片真机测试 |
| **HarmonyOS** | 华为鸿蒙可运行 Android APK（兼容层） | 保持 targetSdk 合规；重点测华为机型 |

**核心原则：默认代码路径只走「不依赖 GMS 的库」，避免运行时 fallback 增加复杂度。**

### 1.3 功能模块总览

| 模块 | 优先级 | 说明 |
|------|--------|------|
| 相册选图 / 拍照 | P0 | 多选、预览、权限管理 |
| 拼图（Collage） | P0 | 核心功能 |
| 基础图片编辑 | P0 | 裁剪、旋转、滤镜 |
| 导出与分享 | P0 | JPEG/PNG/WebP，质量与尺寸可选 |
| 人脸检测辅助 | P1 | 智能裁剪、人脸居中拼图 |
| 高级编辑 | P2 | 抠图、美颜、文字贴纸 |
| 项目管理 | P2 | 草稿保存、历史记录 |
| 视频封面/简单视频 | P3 | 后续扩展 |

### 1.4 拼图功能详细清单

#### 布局模板

- [ ] 2～9 宫格经典布局
- [ ] 不规则/杂志风模板（L 形、大图+小图组合）
- [ ] 长图拼接（竖向/横向）
- [ ] 自由拼图（画布上任意放置、缩放、旋转）
- [ ] 边框宽度、圆角、间距可调
- [ ] 背景：纯色 / 渐变 / 模糊背景 / 自定义图片

#### 单格编辑

- [ ] 拖拽调整显示区域（pan & zoom）
- [ ] 单格滤镜独立应用
- [ ] 单格替换图片
- [ ] 镜像翻转

#### 全局

- [ ] 实时预览（60fps 目标）
- [ ] 撤销 / 重做
- [ ] 导出分辨率：屏幕 / 2K / 4K / 自定义

### 1.5 图片编辑功能详细清单

#### 基础（P0）

- [ ] 裁剪（自由 / 1:1 / 4:3 / 16:9 / 9:16）
- [ ] 旋转（90° 步进 + 任意角度）
- [ ] 翻转（水平 / 垂直）
- [ ] 亮度 / 对比度 / 饱和度
- [ ] 预设滤镜（10～20 款）

#### 进阶（P1）

- [ ] 曲线 / 色温 / 色调
- [ ] 锐化 / 降噪
- [ ] 文字（字体、颜色、描边、阴影）
- [ ] 贴纸 / 表情
- [ ] 马赛克 / 模糊笔刷

#### 智能（P1～P2）

- [ ] 人脸检测 → 自动居中裁剪
- [ ] 人像抠图（背景替换）
- [ ] 美颜（磨皮、美白、瘦脸）— 需人脸关键点
- [ ] 智能调色（场景识别，可选）

#### 导出（P0）

- [ ] 格式：JPEG / PNG / WebP
- [ ] 质量滑块（JPEG 60～100）
- [ ] 保存到相册 / 系统分享

---

## 2. 整体架构（性能优先）

### 2.1 分层架构

```
┌─────────────────────────────────────────────────────────┐
│  View 层 (Activity / Fragment + ViewBinding)             │
│  拼图编辑器 CustomView / GLSurfaceView / PreviewView    │
├─────────────────────────────────────────────────────────┤
│  ViewModel 层 (MVVM)                                     │
│  StateFlow<UiState> · SharedFlow<UiEvent> · Coroutines  │
├─────────────────────────────────────────────────────────┤
│  Domain 层 (UseCase / 编辑命令 / Undo·Redo)              │
├─────────────────────────────────────────────────────────┤
│  Data 层 (Repository + Room/DataStore)                   │
│  Glide 加载 · 文件 I/O · ML 推理调度                     │
├─────────────────────────────────────────────────────────┤
│  Render 层 (OpenGL ES 3.x)                               │
│  GPU 滤镜链 · 拼图实时预览 · 离屏导出                     │
├─────────────────────────────────────────────────────────┤
│  Native 层 (C++17 NDK)                                   │
│  编解码 · 像素运算 · 拼图合成 · NEON                      │
├─────────────────────────────────────────────────────────┤
│  ML 层 (MediaPipe / ncnn)                                │
└─────────────────────────────────────────────────────────┘
```

### 2.2 MVVM + StateFlow 数据流

```
用户操作 (View)
    │  click / touch / seekbar
    ▼
ViewModel.onIntent(Action)
    │  viewModelScope.launch
    ▼
UseCase / Repository (Dispatchers.IO/Default)
    │  NDK / GL / MediaPipe
    ▼
_state.update { copy(...) }          // StateFlow 更新 UI 状态
_effect.emit(ShowToast)              // 一次性事件用 SharedFlow
    │
    ▼
View  collect lifecycleScope:
    lifecycleScope.launch {
        repeatOnLifecycle(STARTED) {
            viewModel.uiState.collect { render(it) }
        }
    }
```

**约定：**

| 类型 | 用途 | 示例 |
|------|------|------|
| `StateFlow<UiState>` | 持久 UI 状态，配置变更可恢复 | 滤镜强度、选中模板、导出进度 |
| `SharedFlow<UiEvent>` | 一次性事件 | Toast、导航、弹窗、权限请求 |
| `viewModelScope` | ViewModel 内协程 | 解码、导出、ML 推理 |
| `lifecycleScope` | View 内收集 Flow | `repeatOnLifecycle` 防泄漏 |

**UiState 示例（拼图页）：**

```kotlin
data class CollageUiState(
    val isLoading: Boolean = false,
    val layoutId: String = "grid_4",
    val cellImages: List<Uri?> = emptyList(),
    val exportProgress: Int = 0,
    val errorMessage: String? = null,
)
```

### 2.3 View vs Compose：本项目选 View 的原因

| 场景 | View + ViewBinding | Jetpack Compose | 本项目 |
|------|-------------------|-----------------|--------|
| **CameraX 预览** | `PreviewView` 原生支持，零包装 | 需 `AndroidView` 包一层 | ✅ View |
| **OpenGL 实时滤镜** | `GLSurfaceView` 成熟稳定 | `AndroidView` + 重组开销 | ✅ View |
| **拼图拖拽/缩放** | `CustomView` + `Matrix` 精细控制 | 手势+状态同步复杂 | ✅ View |
| **大图预览** | `PhotoView` / 自定义，不触发重组 | 大图 Composable 易重组 | ✅ View |
| **设置/列表页** | RecyclerView 够用 | 代码更简洁 | View 即可 |
| **开发团队熟悉度** | 资料多、调试直观 | 学习曲线 | View 优先 |

**结论：相机、GL 渲染、拼图编辑器这类高耗性能模块，View 比 Compose 更合适。** Google 官方 CameraX 文档示例也是 View 体系；Compose 适合表单/列表，但核心编辑器仍要 `AndroidView` 嵌入 GL/Camera，等于多一层间接，对 30～60fps 预览不划算。

**策略：全 App 统一 View + Fragment**，不混用 Compose，避免双 UI 栈维护成本。后续若设置页想迁移 Compose，可局部引入，与编辑器模块隔离。

### 2.4 性能核心原则

| 原则 | 做法 |
|------|------|
| **预览用 GPU，导出用 CPU/GPU 混合** | 交互时走 OpenGL 纹理管线；最终导出高分辨率时 Native 离屏渲染 |
| **解码降采样** | 预览用 `inSampleSize` / Native 解码到目标尺寸，避免全尺寸进内存 |
| **零拷贝尽量多** | `HardwareBuffer` / `AHardwareBuffer` + EGLImage 在 GPU 与 Native 间传递 |
| **大图分块** | 超过 4096px 的导出采用 tile-based 渲染 |
| **线程模型** | UI 主线程；解码/编码用 `Dispatchers.IO`；Native 用线程池；GL 单线程 |
| **内存预算** | 预览纹理缓存 ≤ 128MB；原图磁盘缓存；内存紧张时 LRU 淘汰 |

### 2.5 数据流（拼图场景）

```
用户选图 → 磁盘 URI
    ↓
解码线程：生成 Preview Bitmap (max 1080p) + 保存原图路径
    ↓
上传 GPU 纹理 (GlTextureCache)
    ↓
拼图布局引擎计算每格 MVP 矩阵
    ↓
GL Renderer 合成 → 屏幕预览
    ↓
用户点导出 → Native 高清合成 (原图重采样) → libjpeg-turbo/libwebp 编码 → MediaStore
```

---

## 3. NDK 层设计

### 3.1 为何使用 NDK

- JPEG/PNG/WebP 编解码比 Java `Bitmap` 快 **2～5 倍**（libjpeg-turbo、libpng、libwebp）
- 像素级滤镜、拼图合成可启用 **ARM NEON** SIMD
- 避免 GC 压力：大块内存分配在 Native 堆
- 与 OpenCV / TFLite C API 直接对接

### 3.2 Native 模块划分

```
app/src/main/cpp/
├── CMakeLists.txt
├── jni/                    # JNI 桥接
│   ├── image_decoder_jni.cpp
│   ├── image_encoder_jni.cpp
│   ├── collage_engine_jni.cpp
│   └── filter_jni.cpp
├── core/
│   ├── image_buffer.hpp    # 统一像素容器 (RGBA8888)
│   ├── thread_pool.hpp
│   └── math_utils.hpp
├── codec/
│   ├── jpeg_decoder.cpp    # libjpeg-turbo
│   ├── png_decoder.cpp
│   └── webp_encoder.cpp
├── collage/
│   ├── layout_engine.cpp   # 布局计算
│   └── compositor.cpp      # 多图层合成
├── filter/
│   ├── color_matrix.cpp
│   ├── gaussian_blur.cpp
│   └── resize.cpp          # 高质量缩放
└── third_party/            # 子模块或预编译 .so
    ├── libjpeg-turbo/
    ├── libpng/
    ├── libwebp/
    └── stb/                # stb_image 备选轻量解码
```

### 3.3 JNI 接口示例（Kotlin ↔ Native）

```kotlin
object NativeImageEngine {
    init { System.loadLibrary("imagenvideoprocessingapp") }

    /** 解码并缩放，返回 DirectByteBuffer (RGBA) */
    external fun decodeAndResize(path: String, maxWidth: Int, maxHeight: Int): ByteBuffer?

    /** 拼图合成，输出到文件 */
    external fun composeCollage(
        inputPaths: Array<String>,
        layoutJson: String,
        outputPath: String,
        outputWidth: Int,
        quality: Int
    ): Boolean

    /** 应用颜色矩阵滤镜 */
    external fun applyColorMatrix(buffer: ByteBuffer, width: Int, height: Int, matrix: FloatArray)

    /** 高质量导出编码 */
    external fun encodeJpeg(buffer: ByteBuffer, width: Int, height: Int, path: String, quality: Int): Boolean
}
```

### 3.4 CMake 关键配置

```cmake
cmake_minimum_required(VERSION 3.22.1)
project(imagenvideoprocessingapp)

set(CMAKE_CXX_STANDARD 17)

# 启用 NEON (armeabi-v7a)
if(ANDROID_ABI STREQUAL "armeabi-v7a")
    set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -mfpu=neon")
endif()

add_library(${CMAKE_PROJECT_NAME} SHARED
    jni/image_decoder_jni.cpp
    jni/collage_engine_jni.cpp
    codec/jpeg_decoder.cpp
    collage/compositor.cpp
)

find_package(jpeg-turbo CONFIG REQUIRED)

target_link_libraries(${CMAKE_PROJECT_NAME}
    android
    log
    jnigraphics    # AndroidBitmap_* API
    jpeg-turbo::jpeg
)
```

### 3.5 ABI 策略

| ABI | 建议 |
|-----|------|
| `arm64-v8a` | **必须**，主流设备 |
| `armeabi-v7a` | 建议保留，兼容老设备 |
| `x86_64` | 模拟器调试 |
| `x86` | 可选，老模拟器 |

Release 包可仅保留 `arm64-v8a` + `armeabi-v7a` 减小体积。

---

## 4. 推荐集成库清单

### 4.1 Native (C/C++) 库

| 库 | 用途 | License | 集成方式 | 优先级 |
|----|------|---------|----------|--------|
| **libjpeg-turbo** | JPEG 编解码，SIMD 加速 | BSD | prefab / 源码编译 | P0 |
| **libpng** | PNG 编解码 | libpng License | prefab / 源码 | P0 |
| **libwebp** | WebP 编解码，体积小 | BSD | prefab / 源码 | P0 |
| **OpenCV Mobile** | resize、滤镜、矩阵运算 | Apache 2.0 | 官方 Android SDK 精简版 | P0 |
| **KleidiCV** | Arm CPU 视觉加速（OpenCV 4.11+ 默认启用） | Apache 2.0 | 随 OpenCV Maven 包 | P0 |
| **stb_image / stb_image_write** | 轻量备选解码 | MIT | header-only | P1 |
| **Eigen** | 矩阵运算（透视变换） | MPL2 | header-only | P1 |
| **libyuv** | YUV↔RGB、缩放（Google） | BSD | 源码 | P1 |
| **Freetype** | 文字渲染到 Bitmap | FTL/GPL | 源码 | P2 |
| **Exiv2** | EXIF 读写（方向校正） | GPL/commercial | 源码 | P2 |
| **ncnn** | 移动端神经网络推理 | BSD | 预编译 .so | P1 |
| **TensorFlow Lite C API** | ML 推理 | Apache 2.0 | AAR + libtensorflowlite.so | P1 |

> **OpenCV 建议**：优先使用 Maven 官方包（4.11+ 已默认启用 KleidiCV），或 Mobile 精简包（~15MB），仅保留 `imgproc`、`core`、`imgcodecs`。

### 4.2 GPU 渲染

| 库 | 用途 | License | 优先级 |
|----|------|---------|--------|
| **OpenGL ES 3.0+** | 实时滤镜、拼图预览 | 系统自带 | P0 |
| **自研 Shader 链** | 颜色矩阵、LUT、模糊 | — | P0 |
| **Filament** (Google) | 可选高级渲染引擎 | Apache 2.0 | P3 |
| **Vulkan** | 极致性能，复杂度高 | 系统自带 | P3 |

推荐：**OpenGL ES 3.0 + 自研 Filter Shader**，成熟稳定，资料多。

### 4.3 Android 层库（Google Jetpack 推荐）

| 库 | 用途 | 版本建议 | 优先级 |
|----|------|----------|--------|
| **View + ViewBinding** | UI（已启用） | — | P0 |
| **Fragment + Navigation** | 单 Activity 多 Fragment 导航 | 2.8+ | P0 |
| **ViewModel + Lifecycle** | MVVM 生命周期 | 2.8+ | P0 |
| **Kotlin Coroutines** | 异步 | 1.8+ | P0 |
| **StateFlow / SharedFlow** | UI 状态与事件 | kotlinx.coroutines | P0 |
| **Glide** | 图片加载、缩略图、相册列表 | 4.16+ | P0 |
| **CameraX** | 相机预览/拍照 | 1.4+ | P1 |
| **Room** | 草稿/项目持久化 | 2.6+ | P2 |
| **DataStore** | 用户偏好 | 1.1+ | P1 |
| **Hilt** | 依赖注入 | 2.51+ | P1 |
| **Paging 3** | 相册分页（可选） | 3.3+ | P2 |
| **Media3** | 视频扩展 | 1.2+ | P3 |
| ~~Jetpack Compose~~ | — | — | ❌ 暂不引入 |
| ~~Coil~~ | — | — | ❌ 用 Glide 替代 |

### 4.4 ML / AI 库（国内版选型）

| 库 | 用途 | License | 离线 | GMS | 优先级 |
|----|------|---------|------|-----|--------|
| **MediaPipe Tasks Vision** | 人脸检测、关键点、人像分割 | Apache 2.0 | ✅ | 不需要 | **P0** |
| **ncnn**（腾讯） | 轻量推理、InsightFace 等 | BSD | ✅ | 不需要 | P1 |
| **TFLite** | 自定义模型推理 | Apache 2.0 | ✅ | 不需要 | P1 |
| **PaddleLite**（百度） | 国内文档丰富的备选推理框架 | Apache 2.0 | ✅ | 不需要 | P2 |
| ~~Google ML Kit~~ | 人脸检测/分割 | — | — | **需要 GMS** | ❌ **不集成** |

> **国内版不集成 ML Kit 的原因**：覆盖不了华为等大量目标用户；引入 GMS 检测与双轨代码增加维护成本；MediaPipe 同源 BlazeFace 模型，能力等价且完全离线。

---

## 5. Android 层技术栈

### 5.1 UI：View + ViewBinding + Fragment

- **单 Activity**（`MainActivity`）+ **Navigation Component** 管理 Fragment
- 布局 XML + ViewBinding，不使用 Compose
- 高性能模块用专用 View：
  - 相机：`androidx.camera.view.PreviewView`
  - 滤镜/拼图预览：`GLSurfaceView` 或 `TextureView`
  - 拼图手势：`CollageEditorView`（自定义 View，继承 `View`）

### 5.2 MVVM 包结构与职责

```
ui/
├── home/           HomeFragment + HomeViewModel
├── gallery/        GalleryFragment + GalleryViewModel
├── collage/        CollageFragment + CollageViewModel + CollageEditorView
├── editor/         EditorFragment + EditorViewModel + GlFilterView
└── camera/         CameraFragment + CameraViewModel + PreviewView

domain/
├── usecase/        ExportCollageUseCase, ApplyFilterUseCase
└── model/          CollageProject, EditCommand

data/
├── repository/     ImageRepository, CollageRepository
└── local/          Room DAO, DataStore
```

**ViewModel 模板：**

```kotlin
class CollageViewModel(
    private val exportUseCase: ExportCollageUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollageUiState())
    val uiState: StateFlow<CollageUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CollageEvent>()
    val events: SharedFlow<CollageEvent> = _events.asSharedFlow()

    fun onSelectLayout(layoutId: String) {
        _uiState.update { it.copy(layoutId = layoutId) }
    }

    fun export(outputUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            exportUseCase(outputUri)
                .onSuccess { _events.emit(CollageEvent.ExportDone) }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
```

**Fragment 收集状态：**

```kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        launch { viewModel.uiState.collect(::renderState) }
        launch { viewModel.events.collect(::handleEvent) }
    }
}
```

### 5.3 Glide 图片加载

```kotlin
Glide.with(this)
    .load(uri)
    .override(1080, 1080)       // 预览最大边，避免 OOM
    .centerCrop()
    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
    .into(imageView)
```

相册列表 / 缩略图用 Glide；**编辑器内实时预览走 GL 纹理**，不走 Glide（避免 Bitmap 来回转换）。

分层缓存：

1. **Glide 内存/磁盘缓存**：列表缩略图、静态预览 ImageView
2. **GL 纹理缓存**：拼图/滤镜实时预览
3. **不缓存**：导出时临时读原图文件

### 5.4 CameraX 与 View 配合

```kotlin
// CameraFragment — PreviewView 直接绑定 CameraX
val preview = Preview.Builder().build().also {
    it.surfaceProvider = binding.previewView.surfaceProvider
}
```

- 分析帧（人脸检测）：`ImageAnalysis` + `Dispatchers.Default`，结果通过 `StateFlow` 回 ViewModel
- 拍照：`ImageCapture` → 保存 URI → Navigation 跳转编辑器
- **不要用 Compose** 包 PreviewView，除非仅做简单展示

### 5.5 权限（Android 13+）

```xml
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="28" />
<uses-permission android:name="android.permission.CAMERA" />
```

国内应用商店审核提示：仅在用户触发选图/拍照/保存时申请权限，拒绝后给出引导说明，避免启动即弹窗。

### 5.6 分享与统计（国内）

| 能力 | 推荐 | 不推荐 |
|------|------|--------|
| 图片分享 | 系统分享 `Intent.ACTION_SEND` | — |
| 微信/QQ 分享 | 官方 SDK（Phase 2+ 按需接入） | — |
| 崩溃收集 | Bugly（腾讯）、Sentry 自建 | Firebase Crashlytics |
| 数据统计 | 友盟+、神策（需隐私告知） | Google Analytics |
| 推送 | 各厂商通道（华为/小米/OPPO/vivo） | FCM |

---

## 6. 人脸识别 / 检测方案（免费）

### 6.1 概念区分

| 能力 | 说明 | 典型用途 |
|------|------|----------|
| **人脸检测** | 找到脸的位置框 | 智能裁剪、拼图人脸居中 |
| **人脸关键点** | 106/468 个特征点 | 美颜、瘦脸、贴纸对齐 |
| **人脸比对 / 识别** | 提取特征向量，比对相似度 | 相册聚类、同一人筛选 |
| **人脸分割** | 抠出发际线区域 | 换背景 |

### 6.2 国内版选型结论

> **结论**：面向中国境内，**统一使用 MediaPipe** 承担人脸检测、关键点、人像分割，**不集成 ML Kit**。  
> ML Kit 在海外市场接入更简单，但国内华为/多数国行机无 GMS，无法作为主力；MediaPipe 底层同为 BlazeFace 系，能力等价且完全离线。

#### 6.2.1 为什么不集成 ML Kit？

| 维度 | ML Kit | MediaPipe（国内推荐） |
|------|--------|----------------------|
| **GMS 依赖** | ✅ 必须 | ❌ 不需要 |
| **华为/荣耀新机** | ❌ 不可用 | ✅ 可用 |
| **国行小米/OPPO/vivo** | ⚠️ 不稳定 | ✅ 可用 |
| **模型来源** | Play Services 下发 | APK 内置 assets |
| **审核风险** | 依赖境外 Google 服务 | 纯本地开源库 |
| **维护成本** | 需 GMS 检测 + fallback 双轨 | 单一代码路径 |

海外版若将来需要，可通过 `productFlavor` 单独加 `global` 变体集成 ML Kit；**国内版（`china`）默认不包含**。

#### 6.2.2 推荐方案（国内生产可用）

| 方案 | 类型 | 离线 | 性能 | 特点 | 国内推荐场景 |
|------|------|------|------|------|-------------|
| **MediaPipe Face Detector** | 开源 SDK | ✅ | 很快 | BlazeFace、GPU 可选 | **人脸检测（P0）** |
| **MediaPipe Face Landmarker** | 开源 SDK | ✅ | 快 | 478 点 3D 关键点 | 美颜、AR 贴纸（P1） |
| **MediaPipe Image Segmenter** | 开源 SDK | ✅ | 中 | 人像分割 | 抠图换背景（P1） |
| **ncnn + InsightFace** | 开源（腾讯 ncnn） | ✅ | 中 | 512 维特征向量 | 相册人物聚类（P2） |
| **OpenCV YuNet** | 开源 | ✅ | 快 | ~230KB 极小模型 | Native 层备选检测 |
| ~~ML Kit~~ | — | — | — | 需 GMS | ❌ **国内版不集成** |

**MediaPipe 集成（国内唯一主路径）：**

```kotlin
implementation("com.google.mediapipe:tasks-vision:0.10.14")

// 人脸检测
val faceDetector = FaceDetector.createFromOptions(
    context,
    FaceDetector.FaceDetectorOptions.builder()
        .setBaseOptions(
            BaseOptions.builder()
                .setModelAssetPath("blaze_face_short_range.tflite")
                .build()
        )
        .setRunningMode(RunningMode.IMAGE)
        .build()
)

// 人像分割（抠图）
val segmenter = ImageSegmenter.createFromOptions(
    context,
    ImageSegmenter.ImageSegmenterOptions.builder()
        .setBaseOptions(
            BaseOptions.builder()
                .setModelAssetPath("selfie_segmenter.tflite")
                .build()
        )
        .setRunningMode(RunningMode.IMAGE)
        .setOutputCategoryMask(true)
        .build()
)
```

- **费用**：完全免费（Apache 2.0）
- **模型体积**：检测 ~200KB + 分割 ~250KB + 关键点 ~3.6MB（按需加载，可延迟下载）
- **GPU 加速**：`BaseOptions.Builder.setDelegate(GpuDelegate)` 在骁龙/天玑/麒麟上启用

#### 第二梯队：进阶 / 备选

| 方案 | License | 模型大小 | 说明 |
|------|---------|----------|------|
| **ncnn + RetinaFace / UltraFace** | BSD + MIT | ~1-2MB | 极轻量，只要检测框 |
| **ncnn + InsightFace mobile** | MIT | ~5-10MB | 检测 + 512 维特征，相册人物聚类 |
| **TFLite + FaceNet / MobileFaceNet** | Apache 2.0 | ~4MB | embedding + ObjectBox 向量搜索 |
| **OpenCV YuNet** | Apache 2.0 | ~230KB | Native 层 DNN 检测 |
| **PaddleLite + PaddleDetection** | Apache 2.0 | 可变 | 百度系，国内文档丰富 |

#### 第三梯队：功能更强但需注意授权

| 方案 | License | 说明 |
|------|---------|------|
| **InsightFace** | MIT（代码）/ 模型需看来源 | 学术界主流，识别精度高 |
| **百度/腾讯 SDK** | 商业授权 | 国内可用但有调用限制，非完全免费 |

### 6.3 国内版 ML 架构（单一路径）

```
                    ┌─────────────────────────┐
                    │   core-ml 统一封装层     │
                    └────────────┬────────────┘
                                 │
         ┌───────────────────────┼───────────────────────┐
         ▼                       ▼                       ▼
┌─────────────────┐   ┌─────────────────────┐   ┌─────────────────┐
│ Face Detector   │   │ Face Landmarker     │   │ Image Segmenter │
│ (BlazeFace)     │   │ (478 点)            │   │ (人像抠图)       │
│ 拼图居中/裁剪   │   │ 美颜/贴纸           │   │ 换背景           │
└─────────────────┘   └─────────────────────┘   └─────────────────┘
                                 │
                    可选 P2：ncnn + InsightFace
                         （相册人物聚类）
```

| 功能 | 国内推荐方案 |
|------|-------------|
| 拼图人脸居中 / 智能裁剪 | MediaPipe Face Detector |
| 美颜 / 瘦脸 / AR 贴纸 | MediaPipe Face Landmarker |
| 人像抠图 | MediaPipe Image Segmenter |
| 相册按人物分组 | ncnn + InsightFace（Phase 4+） |

**封装示例（无 GMS 分支，单实现）：**

```kotlin
interface FaceDetector {
    suspend fun detect(bitmap: Bitmap, rotation: Int): List<FaceResult>
}

class MediaPipeFaceDetector(context: Context) : FaceDetector {
    private val detector = FaceDetector.createFromOptions(/* ... */)

    override suspend fun detect(bitmap: Bitmap, rotation: Int): List<FaceResult> =
        withContext(Dispatchers.Default) {
            val mpImage = BitmapImageBuilder(bitmap).build()
            detector.detect(mpImage).detections().map { /* → FaceResult */ }
        }
}
```

### 6.4 端侧人脸识别完整链路（可选 P2 功能）

若需要「识别是谁」而不仅是「检测到脸」：

1. **MediaPipe** 检测并裁剪人脸区域
2. **TFLite FaceNet / MobileFaceNet** 生成 128/512 维 embedding
3. **ObjectBox** 或 **SQLite + 向量索引** 存储 embedding，做最近邻搜索
4. 全程本地，不上传

参考开源项目：`FaceNet-Android`、`InsightFace-Android`。

### 6.5 性能参考与国内真机测试

| 方案 | 1080p 检测耗时 | 模型大小 | 备注 |
|------|----------------|----------|------|
| MediaPipe BlazeFace | ~15-30ms | ~200KB | 国内主路径 |
| MediaPipe Face Landmarker | ~40-80ms | ~3.6MB | 美颜场景 |
| ncnn RetinaFace | ~50-100ms | ~1.7MB | 备选 |
| InsightFace mobile | ~80-150ms | ~5MB | 人物聚类 |

**国内必测真机清单（Phase 4 前至少覆盖）：**

| 品牌 | 建议机型 | 芯片 | 测试重点 |
|------|----------|------|----------|
| 华为 | Mate / P 系列 | 麒麟 | 无 GMS、HarmonyOS 兼容 |
| 荣耀 | Magic 系列 | 骁龙/麒麟 | 同华为生态 |
| 小米 | Redmi / 小米数字系 | 骁龙/澎湃 | MIUI 权限、后台杀进程 |
| OPPO | Find / Reno | 骁龙/天玑 | ColorOS 相册 URI |
| vivo | X / S 系列 | 骁龙/天玑 | OriginOS 权限 |
| 三星 | 国行 Galaxy（可选） | 骁龙 | 有 GMS 对照组 |

---

## 7. 性能优化策略

### 7.1 解码优化

- 预览：`inJustDecodeBounds` + `inSampleSize` 或 Native 一步解码+缩放
- 大图：Native libjpeg-turbo 解码时直接 scale，避免 48MB+ 中间 Bitmap
- EXIF 方向：解码后立即根据 Orientation 旋转，避免后续重复处理

### 7.2 内存管理

- 12MP 原图 decoded ≈ **48MB**；9 张全尺寸 ≈ 432MB → **必须分级加载**
- 预览最大边 1080px，导出时才读原图
- 监听 `ComponentCallbacks2.onTrimMemory` 清理缓存
- Debug 阶段接入 **LeakCanary**

### 7.3 GPU 预览

- 滤镜参数通过 Fragment Shader `uniform` 传入
- 滤镜链用 **FBO ping-pong**
- 拼图每格一个纹理 + MVP 矩阵，减少 draw call

### 7.4 导出优化

- 后台线程 + Native 执行，UI 显示进度
- JPEG quality 85 为体积与质量 sweet spot
- 4K 导出：tile-based 或 RGB565 中间缓冲

### 7.5 OpenCV / KleidiCV 注意

- OpenCV 4.11+ Android 包默认启用 **KleidiCV**（Arm NEON/SVE 加速）
- 集成后务必在目标设备做 benchmark（resize、blur、color convert）
- 若性能不如预期，检查 NDK 版本匹配、线程数配置

### 7.6 性能指标目标

| 指标 | 目标 |
|------|------|
| 冷启动 | < 1.5s |
| 9 图拼图预览首帧 | < 500ms |
| 滤镜滑动实时预览 | ≥ 30fps |
| 1080p 导出 | < 2s |
| 4K 导出 | < 8s |
| 内存峰值（预览） | < 256MB |

---

## 8. 模块划分与目录结构

### 8.1 Gradle 多模块（推荐后期拆分）

```
ImageNVideoProcessingApp/
├── app/                        # 壳工程、Navigation
├── feature-collage/            # 拼图 UI + ViewModel
├── feature-editor/             # 图片编辑
├── feature-gallery/            # 相册选择
├── core-image/                 # 图片加载、缓存、Native 桥接
├── core-render/                # OpenGL 渲染引擎
├── core-ml/                    # MediaPipe / ncnn 封装
└── core-common/                # 工具类、主题、权限
```

当前阶段可先在单模块 `app/` 内按包划分，稳定后再拆。

### 8.2 单模块包结构（MVVM）

```
com.lhh.imagenvideoprocessingapp/
├── ui/
│   ├── home/       Fragment + ViewModel + UiState
│   ├── gallery/
│   ├── collage/    + CollageEditorView (CustomView)
│   ├── editor/     + GlFilterSurfaceView
│   └── camera/     + PreviewView
├── domain/
│   ├── model/
│   └── usecase/
├── data/
│   ├── repository/
│   └── local/
├── render/gl/
├── native/
└── ml/
```

### 8.3 多渠道打包（china / global）

使用 Gradle `productFlavors` 按市场拆分，**同一套代码库**产出国内包与海外包。

#### 变体矩阵

| Variant | applicationId | ML 方案 | 目标商店 |
|---------|---------------|---------|----------|
| `chinaRelease` | `com.lhh.imagenvideoprocessingapp` | 仅 MediaPipe | 华为/小米/OPPO/vivo/应用宝 |
| `globalRelease` | `com.lhh.imagenvideoprocessingapp.global` | ML Kit + MediaPipe fallback | Google Play |

#### 目录结构

```
app/src/
├── main/          # 共享：UI、NDK、Domain、ML 接口
├── china/         # 国内专属：MediaPipe 实现、中文字符串、Bugly（可选）
└── global/        # 海外专属：ML Kit 实现、英文字符串、Firebase（可选）
```

#### build.gradle.kts 核心配置（已接入项目）

```kotlin
flavorDimensions += "market"
productFlavors {
    create("china") {
        dimension = "market"
        buildConfigField("String", "MARKET", "\"china\"")
        buildConfigField("boolean", "USE_ML_KIT", "false")
    }
    create("global") {
        dimension = "market"
        applicationIdSuffix = ".global"
        versionNameSuffix = "-global"
        buildConfigField("String", "MARKET", "\"global\"")
        buildConfigField("boolean", "USE_ML_KIT", "true")
    }
}

dependencies {
    "chinaImplementation"(libs.mediapipe.tasks.vision)
    "globalImplementation"(libs.mediapipe.tasks.vision)
    "globalImplementation"(libs.mlkit.face.detection)   // 仅 global
    "globalImplementation"(libs.play.services.base)     // 仅 global
}
```

#### 打包命令

```bash
# 国内 Release 包
./gradlew assembleChinaRelease

# 海外 Release 包
./gradlew assembleGlobalRelease

# 同时打两个渠道
./gradlew assembleChinaRelease assembleGlobalRelease
```

Android Studio：**Build Variants** 面板选择 `chinaDebug` / `globalDebug` 切换运行。

#### 代码隔离原则

| 内容 | 放哪里 |
|------|--------|
| `FaceDetector` 接口、业务逻辑 | `src/main/` |
| MediaPipe 国内实现 | `src/china/` |
| ML Kit + MediaPipe 海外实现 | `src/global/` |
| 国内/海外字符串、图标 | `src/china/res`、`src/global/res` |
| 国内隐私弹窗 / 海外 GDPR 文案 | 各 flavor `res/values` |

运行时读取：`MarketConfig.isChina` / `MarketConfig.useMlKit`（来自 `BuildConfig`）。

#### 后续可扩展

- 按商店再拆 `productFlavors`（huawei、xiaomi…）→ 维度变 `market` + `store`
- 国内各商店仅换渠道号，共用 `china` flavor + `manifestPlaceholders`
- CI：`matrix` 并行打 `chinaRelease` + `globalRelease`

---

## 9. 开发阶段规划

### Phase 1 — 基础框架（2～3 周）

- [ ] MVVM 骨架：Navigation + Fragment + ViewModel + StateFlow
- [ ] 接入 Glide、Coroutines、Lifecycle KTX
- [ ] Native 解码/编码 JNI（libjpeg-turbo）
- [ ] 相册多选 Fragment + 权限
- [ ] 简单 2～4 宫格拼图 + 导出

### Phase 2 — 核心拼图（3～4 周）

- [ ] 布局模板引擎（JSON 配置驱动）
- [ ] OpenGL 实时预览
- [ ] 单格 pan/zoom/替换
- [ ] 边框、间距、背景色
- [ ] Undo/Redo

### Phase 3 — 图片编辑（3～4 周）

- [ ] 裁剪、旋转、滤镜 Shader 链
- [ ] 亮度/对比度/饱和度
- [ ] 文字、贴纸
- [ ] 导出格式与质量控制

### Phase 4 — 智能能力（2～3 周）

- [ ] MediaPipe 人脸检测（BlazeFace）
- [ ] 人脸居中智能裁剪
- [ ] MediaPipe 人像分割抠图
- [ ] Face Landmarker 美颜基础（磨皮/美白）
- [ ] 华为/小米/OPPO/vivo 真机回归

### Phase 5 — 打磨上线（2 周）

- [ ] Profiler / Perfetto 性能分析
- [ ] LeakCanary 内存检测
- [ ] 隐私政策、App 备案材料
- [ ] 华为/小米/OPPO/vivo/应用宝 上架适配
- [ ] R8 混淆、APK 体积优化

**预估总工期：12～16 周（1 人全职）**

---

## 10. 风险与注意事项

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| 国内无 GMS | ML Kit / Firebase 不可用 | 不集成，统一 MediaPipe |
| 各厂商 ROM 差异 | 权限/相册 URI/后台行为不一致 | 主流品牌真机矩阵测试 |
| 应用商店审核 | 隐私/权限描述不合规被拒 | 最小权限 + 隐私政策 + 备案 |
| 大图 OOM | Crash | 严格分级加载 + Native 内存管理 |
| OpenCV 体积大 | APK 增大 | Mobile 精简版或 libyuv + 自研 |
| GPL 库（Exiv2/Freetype） | 授权污染 | 用 MIT/BSD 替代 |
| 拼图复杂布局性能 | 卡顿 | GPU 合成、减少 overdraw |
| 人脸模型精度 | 美颜效果差 | MediaPipe Face Landmarker 478 点 |

### 隐私与国内合规

- 所有图片处理 **默认本地完成**，人脸特征不上传云端
- 首次启动展示 **隐私政策** 与用户同意（国内商店硬性要求）
- 完成 **App 备案**（ICP 主体下的移动互联网应用程序备案）
- 相册/相机权限：**用时申请**，说明用途（「用于图片编辑与拼图」）
- 若接入友盟/Bugly 等 SDK，需在隐私政策中 **逐项列明** 第三方 SDK
- 人脸特征向量（若做相册聚类）：仅本地加密存储，提供用户删除入口
- 不默认集成境外云服务（Firebase、Google Analytics 等）

---

## 11. 附录：依赖版本参考

### Gradle 依赖片段（规划）

```kotlin
dependencies {
    // MVVM + Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.5")
    implementation("androidx.navigation:navigation-ui-ktx:2.8.5")
    implementation("androidx.activity:activity-ktx:1.9.3")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Image — Glide（非 Compose）
    implementation("com.github.bumptech.glide:glide:4.16.0")
    kapt("com.github.bumptech.glide:compiler:4.16.0")

    // CameraX（View：PreviewView）
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // ML — flavor 隔离见 app/build.gradle.kts
    // DI（可选 Phase 1+）
    // implementation("com.google.dagger:hilt-android:2.51.1")
    // kapt("com.google.dagger:hilt-compiler:2.51.1")

    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")
}
```

### Native 第三方库获取

| 库 | 获取方式 |
|----|----------|
| libjpeg-turbo | https://github.com/libjpeg-turbo/libjpeg-turbo |
| libwebp | https://github.com/webmproject/libwebp |
| OpenCV Mobile | https://github.com/nihui/opencv-mobile |
| OpenCV Maven (KleidiCV) | https://opencv.org/android/ |
| ncnn | https://github.com/Tencent/ncnn/releases |
| MediaPipe models | https://developers.google.com/mediapipe/solutions/vision |

### 模型文件（放 `assets/`）

```
app/src/main/assets/
├── ml/
│   ├── face_landmarker.task          # MediaPipe ~3.6MB
│   ├── blaze_face_short_range.tflite # ~200KB
│   └── selfie_segmenter.tflite       # 抠图 ~250KB
└── filters/
    └── lut/                          # 滤镜 LUT 文件
```

---

## 总结

| 维度 | 推荐选择 |
|------|----------|
| **架构** | MVVM + StateFlow + SharedFlow + Coroutines |
| **UI** | View + ViewBinding + Fragment + Navigation（不用 Compose） |
| **图片加载** | Glide（列表/缩略图）；GL 纹理（实时预览） |
| **相机** | CameraX + PreviewView |
| **目标市场** | china / global 多渠道 flavor |
| **性能核心** | NDK + OpenGL ES 预览 |
| **人脸 AI** | MediaPipe（china）/ ML Kit + MediaPipe（global） |

**View 更适合本项目**：相机预览、OpenGL 滤镜、拼图手势编辑都是高频、低延迟场景，View + CustomView 链路更短；Compose 可在后期仅用于简单页面，核心编辑器不建议上 Compose。

---

*文档维护：v1.2 MVVM + View 体系。*
