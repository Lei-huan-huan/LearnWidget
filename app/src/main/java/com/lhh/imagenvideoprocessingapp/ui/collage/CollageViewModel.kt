package com.lhh.imagenvideoprocessingapp.ui.collage

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lhh.imagenvideoprocessingapp.BuildConfig
import com.lhh.imagenvideoprocessingapp.data.repository.CollageLayoutRepository
import com.lhh.imagenvideoprocessingapp.data.repository.ImageRepository
import com.lhh.imagenvideoprocessingapp.domain.model.CellTransform
import com.lhh.imagenvideoprocessingapp.domain.model.CollageLayoutTemplate
import com.lhh.imagenvideoprocessingapp.domain.model.CollageRenderData
import com.lhh.imagenvideoprocessingapp.domain.usecase.ExportCollageUseCase
import com.lhh.imagenvideoprocessingapp.ui.canvas.CanvasAspect
import com.lhh.imagenvideoprocessingapp.core.session.CollageSession
import com.lhh.imagenvideoprocessingapp.core.session.FilterSession
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CollageViewModel(application: Application) : AndroidViewModel(application) {

    private val layoutRepository = CollageLayoutRepository(application)
    private val imageRepository = ImageRepository(application)
    private val exportUseCase = ExportCollageUseCase(application)

    private val _uiState = MutableStateFlow(CollageUiState())
    val uiState: StateFlow<CollageUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CollageEvent>()
    val events: SharedFlow<CollageEvent> = _events.asSharedFlow()

    private var cellBitmaps: MutableList<Bitmap?> = mutableListOf()
    private var cellTransforms: List<CellTransform> = emptyList()

    init {
        val templates = layoutRepository.loadTemplates()
        val defaultLayout = layoutRepository.findTemplate("grid_4", templates)
        ensureCellCapacity(defaultLayout.cellCount)
        _uiState.update {
            it.copy(
                layouts = templates,
                selectedLayoutId = defaultLayout.id,
            )
        }
        val pending = CollageSession.pendingUris
        CollageSession.pendingUris = emptyList()
        if (pending.isNotEmpty()) {
            importImagesBulk(pending)
        }
    }

    fun getRenderData(gapPx: Float): CollageRenderData {
        val state = _uiState.value
        val layout = layoutRepository.findTemplate(state.selectedLayoutId, state.layouts)
        return CollageRenderData(
            layout = layout,
            bitmaps = cellBitmaps,
            transforms = cellTransforms,
            gapPx = gapPx,
            backgroundColor = state.backgroundColor,
            selectedCellIndex = state.selectedCellIndex,
        )
    }

    fun importImagesBulk(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, imageUris = uris) }
            recycleBitmaps()

            val layoutId = suggestLayoutId(uris.size)
            val layout = layoutRepository.findTemplate(layoutId, _uiState.value.layouts)
            val loaded = uris.map { uri ->
                imageRepository.decodePreview(uri, maxSize = 1080)
            }
            cellBitmaps = normalizeBitmaps(loaded, layout.cellCount).toMutableList()
            cellTransforms = List(layout.cellCount) { CellTransform() }

            val loadedCount = loaded.count { it != null }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    selectedLayoutId = layout.id,
                    selectedCellIndex = 0,
                    contentRevision = it.contentRevision + 1,
                    statusMessage = "已加载 $loadedCount/${uris.size} 张，布局 ${layout.name}",
                )
            }
        }
    }

    /**
     * 从当前选中格起顺序填图；超出格子数时停止。
     * 每格替换时回收旧 Bitmap 并重置平移缩放。
     */
    fun assignImagesFromSelectedCell(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val state = _uiState.value
            val layout = currentLayout()
            ensureCellCapacity(layout.cellCount)

            val startIndex = state.selectedCellIndex.coerceIn(0, layout.cellCount - 1)
            _uiState.update { it.copy(isLoading = true) }

            val mutableBitmaps = cellBitmaps.toMutableList()
            val mutableTransforms = cellTransforms.toMutableList()
            var assigned = 0

            uris.forEachIndexed { offset, uri ->
                val cellIndex = startIndex + offset
                if (cellIndex >= layout.cellCount) return@forEachIndexed
                val bitmap = imageRepository.decodePreview(uri, maxSize = 1080) ?: return@forEachIndexed
                mutableBitmaps[cellIndex]?.recycle()
                mutableBitmaps[cellIndex] = bitmap
                mutableTransforms[cellIndex] = CellTransform()
                assigned++
            }

            cellBitmaps = mutableBitmaps
            cellTransforms = mutableTransforms

            _uiState.update {
                it.copy(
                    isLoading = false,
                    imageUris = it.imageUris + uris,
                    contentRevision = it.contentRevision + 1,
                    statusMessage = if (assigned == 1) {
                        "已填入第 ${startIndex + 1} 格"
                    } else {
                        "已从第 ${startIndex + 1} 格起填入 $assigned 张"
                    },
                )
            }
        }
    }

    private fun suggestLayoutId(imageCount: Int): String {
        return when {
            imageCount <= 1 -> "grid_2"
            imageCount == 2 -> "grid_2"
            imageCount == 3 -> "grid_3"
            imageCount <= 4 -> "grid_4"
            imageCount <= 6 -> "grid_6"
            else -> "grid_9"
        }
    }

    fun selectLayout(layoutId: String) {
        val layout = layoutRepository.findTemplate(layoutId, _uiState.value.layouts)
        cellBitmaps = normalizeBitmaps(cellBitmaps, layout.cellCount).toMutableList()
        cellTransforms = List(layout.cellCount) { index ->
            cellTransforms.getOrNull(index) ?: CellTransform()
        }
        _uiState.update {
            it.copy(
                selectedLayoutId = layoutId,
                selectedCellIndex = it.selectedCellIndex.coerceIn(0, layout.cellCount - 1),
                contentRevision = it.contentRevision + 1,
            )
        }
    }

    fun setGap(gapDp: Int) {
        _uiState.update {
            it.copy(gapDp = gapDp, contentRevision = it.contentRevision + 1)
        }
    }

    fun selectCanvasAspect(aspect: CanvasAspect) {
        if (aspect == _uiState.value.canvasAspect) return
        _uiState.update {
            it.copy(canvasAspect = aspect, contentRevision = it.contentRevision + 1)
        }
    }

    fun selectCell(index: Int) {
        _uiState.update {
            it.copy(selectedCellIndex = index, contentRevision = it.contentRevision + 1)
        }
    }

    fun updateCellTransform(index: Int, transform: CellTransform) {
        if (index !in cellTransforms.indices) return
        cellTransforms = cellTransforms.toMutableList().also { it[index] = transform }
        _uiState.update {
            it.copy(contentRevision = it.contentRevision + 1)
        }
    }

    fun export(gapPx: Float) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            runExport(gapPx) { uri ->
                if (BuildConfig.DEBUG) {
                    Log.i("CollageE2E", "export_success uri=$uri")
                }
                _uiState.update { it.copy(isExporting = false, statusMessage = "导出成功") }
                _events.emit(CollageEvent.ExportSuccess(uri))
                _events.emit(CollageEvent.ShowMessage("已保存到相册"))
            }
        }
    }

    /**
     * 离屏渲染拼图为 JPEG 缓存文件，写入 [FilterSession] 后跳转滤镜页。
     * 不写入相册，避免用户未确认滤镜就产生成品。
     */
    fun exportForFilter(gapPx: Float) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            runCatching {
                val rendered = renderCollage(gapPx)
                try {
                    val cacheFile = File(
                        getApplication<Application>().cacheDir,
                        "collage_filter_${System.currentTimeMillis()}.jpg",
                    )
                    cacheFile.outputStream().use { output ->
                        check(rendered.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                            "JPEG 压缩失败"
                        }
                    }
                    FilterSession.pendingUri = cacheFile.toUri()
                } finally {
                    rendered.recycle()
                }
            }.onSuccess {
                _uiState.update { it.copy(isExporting = false) }
                _events.emit(CollageEvent.NavigateToFilter)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isExporting = false, statusMessage = error.message)
                }
                _events.emit(CollageEvent.ShowMessage(error.message ?: "导出失败"))
            }
        }
    }

    private suspend fun runExport(gapPx: Float, onSuccess: suspend (Uri) -> Unit) {
        val state = _uiState.value
        val layout = currentLayout()
        val (outW, outH) = exportDimensions(state.canvasAspect)
        exportUseCase(
            layout = layout,
            bitmaps = cellBitmaps,
            transforms = cellTransforms,
            gapPx = gapPx,
            backgroundColor = state.backgroundColor,
            outputWidth = outW,
            outputHeight = outH,
        ).onSuccess { uri -> onSuccess(uri) }
            .onFailure { error ->
                _uiState.update {
                    it.copy(isExporting = false, statusMessage = error.message)
                }
                _events.emit(CollageEvent.ShowMessage(error.message ?: "导出失败"))
            }
    }

    private suspend fun renderCollage(gapPx: Float): Bitmap {
        val state = _uiState.value
        val layout = currentLayout()
        val (outW, outH) = exportDimensions(state.canvasAspect)
        return exportUseCase.render(
            layout = layout,
            bitmaps = cellBitmaps,
            transforms = cellTransforms,
            gapPx = gapPx,
            backgroundColor = state.backgroundColor,
            outputWidth = outW,
            outputHeight = outH,
        )
    }

    private fun exportDimensions(aspect: CanvasAspect): Pair<Int, Int> {
        val longEdge = if (BuildConfig.DEBUG) {
            CanvasAspect.EXPORT_LONG_EDGE
        } else {
            CanvasAspect.EXPORT_LONG_EDGE_HD
        }
        return aspect.scaledExportSize(longEdge)
    }

    fun hasAnyImage(): Boolean = cellBitmaps.any { it != null }

    private fun currentLayout(): CollageLayoutTemplate {
        val state = _uiState.value
        return layoutRepository.findTemplate(state.selectedLayoutId, state.layouts)
    }

    private fun ensureCellCapacity(cellCount: Int) {
        when {
            cellBitmaps.size < cellCount -> {
                cellBitmaps = (cellBitmaps + List(cellCount - cellBitmaps.size) { null }).toMutableList()
            }
            cellBitmaps.size > cellCount -> {
                for (i in cellCount until cellBitmaps.size) {
                    cellBitmaps[i]?.recycle()
                }
                cellBitmaps = cellBitmaps.take(cellCount).toMutableList()
            }
        }
        if (cellTransforms.size != cellCount) {
            cellTransforms = List(cellCount) { index ->
                cellTransforms.getOrNull(index) ?: CellTransform()
            }
        }
    }

    private fun normalizeBitmaps(source: List<Bitmap?>, cellCount: Int): List<Bitmap?> {
        if (source.isEmpty()) return List(cellCount) { null }
        return List(cellCount) { index -> source.getOrNull(index) }
    }

    private fun recycleBitmaps() {
        cellBitmaps.forEach { it?.recycle() }
        cellBitmaps = mutableListOf()
    }

    override fun onCleared() {
        recycleBitmaps()
        super.onCleared()
    }
}
