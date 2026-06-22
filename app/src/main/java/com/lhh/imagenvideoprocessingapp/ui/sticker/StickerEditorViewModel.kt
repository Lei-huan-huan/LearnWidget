package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.core.session.StickerSession
import com.lhh.imagenvideoprocessingapp.data.repository.ImageRepository
import com.lhh.imagenvideoprocessingapp.domain.model.StickerContentRect
import com.lhh.imagenvideoprocessingapp.domain.model.StickerFilter
import com.lhh.imagenvideoprocessingapp.domain.model.StickerItem
import com.lhh.imagenvideoprocessingapp.domain.model.StickerScene
import com.lhh.imagenvideoprocessingapp.domain.model.StickerTransform
import com.lhh.imagenvideoprocessingapp.ui.canvas.TextStickerBitmapFactory
import com.lhh.imagenvideoprocessingapp.ui.canvas.TextStickerColorPalette
import com.lhh.imagenvideoprocessingapp.ui.canvas.TextStickerOrientation
import kotlin.math.ceil
import kotlin.math.sqrt
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StickerEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val imageRepository = ImageRepository(application)

    private val _uiState = MutableStateFlow(StickerEditorUiState())
    val uiState: StateFlow<StickerEditorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<StickerEditorEvent>()
    val events: SharedFlow<StickerEditorEvent> = _events.asSharedFlow()

    fun consumePendingUris() {
        val uris = StickerSession.pendingUris
        StickerSession.pendingUris = emptyList()
        if (uris.isEmpty()) return
        loadStickers(uris)
    }

    fun setBackgroundColor(color: Int) {
        val opaque = color or 0xFF000000.toInt()
        updateScene { it.copy(backgroundColor = opaque) }
    }

    fun loadStickers(
        uris: List<Uri>,
        maxCount: Int = 9,
        preserveTransparency: Boolean = false,
        scaleMultiplier: Float = 1f,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val limited = uris.take(maxCount)
            val stickers = mutableListOf<StickerItem>()
            limited.forEachIndexed { index, uri ->
                val bitmap = imageRepository.decodePreview(uri, maxSize = 1080) ?: return@forEachIndexed
                stickers += buildStickerItem(
                    bitmap = bitmap,
                    transform = gridTransform(index, limited.size, scaleMultiplier),
                    zIndex = index,
                    preserveTransparency = preserveTransparency,
                )
            }
            if (stickers.isEmpty()) {
                emitEvent(StickerEditorEvent.ShowMessage("无法加载图片"))
            }
            val backgroundColor = _uiState.value.scene.backgroundColor
            _uiState.update {
                it.copy(
                    isLoading = false,
                    scene = StickerScene(
                        stickers = stickers,
                        selectedId = stickers.lastOrNull()?.id,
                        backgroundColor = backgroundColor,
                    ),
                )
            }
        }
    }

    fun appendStickers(
        uris: List<Uri>,
        maxTotal: Int = 9,
        preserveTransparency: Boolean = false,
        scaleMultiplier: Float = 1f,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val current = _uiState.value.scene.stickers
            val room = (maxTotal - current.size).coerceAtLeast(0)
            if (room == 0) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val newItems = mutableListOf<StickerItem>()
            val limited = uris.take(room)
            var nextZIndex = nextTopZIndex(current)
            limited.forEachIndexed { index, uri ->
                val bitmap = imageRepository.decodePreview(uri, maxSize = 1080) ?: return@forEachIndexed
                val order = current.size + index
                newItems += buildStickerItem(
                    bitmap = bitmap,
                    transform = gridTransform(order, current.size + limited.size, scaleMultiplier),
                    zIndex = nextZIndex++,
                    preserveTransparency = preserveTransparency,
                )
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    scene = it.scene.copy(
                        stickers = current + newItems,
                        selectedId = newItems.lastOrNull()?.id ?: it.scene.selectedId,
                    ),
                )
            }
        }
    }

    fun addSticker(
        uri: Uri,
        preserveTransparency: Boolean = false,
        scaleMultiplier: Float = 1f,
    ) {
        viewModelScope.launch {
            val bitmap = imageRepository.decodePreview(uri, maxSize = 1080) ?: run {
                emitEvent(StickerEditorEvent.ShowMessage("无法加载图片"))
                return@launch
            }
            appendStickerBitmap(bitmap, preserveTransparency, scaleMultiplier)
        }
    }

    fun addTextSticker(
        text: String,
        orientation: TextStickerOrientation,
        textColor: Int = TextStickerColorPalette.defaultColor,
        maxTotal: Int = 9,
        canvasWidthPx: Int,
    ) {
        viewModelScope.launch {
            if (_uiState.value.scene.stickers.size >= maxTotal) {
                emitEvent(StickerEditorEvent.ShowMessage("最多添加 $maxTotal 个贴图"))
                return@launch
            }
            val bitmap = withContext(Dispatchers.Default) {
                TextStickerBitmapFactory.create(getApplication(), text, orientation, textColor)
            } ?: run {
                emitEvent(StickerEditorEvent.ShowMessage("请输入文字"))
                return@launch
            }
            appendStickerBitmap(
                bitmap = bitmap,
                preserveTransparency = true,
                transform = textStickerTransform(bitmap, canvasWidthPx),
            )
        }
    }

    private suspend fun appendStickerBitmap(
        bitmap: Bitmap,
        preserveTransparency: Boolean,
        scaleMultiplier: Float = 1f,
        transform: StickerTransform? = null,
    ) {
        val stickers = _uiState.value.scene.stickers
        val order = stickers.size
        val zIndex = nextTopZIndex(stickers)
        val stickerTransform = transform ?: gridTransform(order, order + 1, scaleMultiplier)
        val newItem = buildStickerItem(
            bitmap = bitmap,
            transform = stickerTransform,
            zIndex = zIndex,
            preserveTransparency = preserveTransparency,
        )
        updateScene { scene ->
            scene.copy(
                stickers = scene.stickers + newItem,
                selectedId = newItem.id,
            )
        }
    }

    fun selectSticker(id: String?) {
        updateScene { scene ->
            if (id == null) {
                scene.copy(selectedId = null)
            } else {
                val topZ = scene.stickers.maxOfOrNull { it.zIndex } ?: 0
                scene.copy(
                    selectedId = id,
                    stickers = scene.stickers.map { item ->
                        if (item.id == id) item.copy(zIndex = topZ + 1) else item
                    },
                )
            }
        }
    }

    fun updateTransform(id: String, transform: StickerTransform) {
        updateScene { scene ->
            scene.copy(
                stickers = scene.stickers.map { item ->
                    if (item.id == id) item.copy(transform = transform) else item
                },
            )
        }
    }

    fun deleteSelected() {
        val selectedId = _uiState.value.scene.selectedId ?: return
        deleteSticker(selectedId)
    }

    fun deleteSticker(id: String) {
        updateScene { scene ->
            val removed = scene.stickers.find { it.id == id }
            removed?.bitmap?.let { bitmap ->
                if (bitmap !== removed.sourceBitmap) {
                    StickerImageOps.recycleIfDifferent(removed.sourceBitmap, bitmap)
                }
            }
            val remaining = scene.stickers.filterNot { it.id == id }
            scene.copy(
                stickers = remaining,
                selectedId = if (scene.selectedId == id) remaining.lastOrNull()?.id else scene.selectedId,
            )
        }
    }

    fun flipHorizontal() = transformSelected { it.copy(flipHorizontal = !it.flipHorizontal) }

    fun flipVertical() = transformSelected { it.copy(flipVertical = !it.flipVertical) }

    fun rotate90() = transformSelected { it.copy(rotation = (it.rotation + 90f) % 360f) }

    fun removeBackground() = mutateSelectedBitmap("去背完成", updateSource = true) {
        StickerImageOps.removeBackground(it)
    }

    fun toggleBorder() {
        val selected = selectedItem() ?: return
        if (selected.hasBorder) {
            viewModelScope.launch {
                replaceSelectedBitmap(
                    renderFromSource(selected),
                    hasBorder = false,
                    filter = selected.filter,
                    updateSource = false,
                )
                emitEvent(StickerEditorEvent.ShowMessage("边框已移除"))
            }
        } else {
            mutateSelectedBitmap("边框已添加") { StickerImageOps.addBorder(it) }
            updateSelected { it.copy(hasBorder = true) }
        }
    }

    fun cropSelected() = mutateSelectedBitmap("裁剪完成", updateSource = true) {
        StickerImageOps.centerSquareCrop(it)
    }

    fun cycleFilter() {
        val selected = selectedItem() ?: return
        val next = StickerImageOps.nextFilter(selected.filter)
        val message = getApplication<Application>().getString(
            R.string.sticker_filter_applied,
            StickerImageOps.filterLabel(next),
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = withContext(Dispatchers.Default) {
                runCatching { StickerImageOps.applyFilter(selected.sourceBitmap, next) }
            }
            result.onSuccess { newBitmap ->
                replaceSelectedBitmap(
                    newBitmap,
                    hasBorder = false,
                    filter = next,
                    updateSource = false,
                )
                emitEvent(StickerEditorEvent.ShowMessage(message))
            }.onFailure {
                emitEvent(StickerEditorEvent.ShowMessage("处理失败"))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun renderFromSource(item: StickerItem): Bitmap {
        val filtered = StickerImageOps.applyFilter(item.sourceBitmap, item.filter)
        return if (item.hasBorder) StickerImageOps.addBorder(filtered) else filtered
    }

    private fun mutateSelectedBitmap(
        successMessage: String,
        updateSource: Boolean = false,
        transform: (Bitmap) -> Bitmap,
    ) {
        val selected = selectedItem() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = withContext(Dispatchers.Default) {
                runCatching { transform(selected.bitmap) }
            }
            result.onSuccess { newBitmap ->
                replaceSelectedBitmap(
                    newBitmap,
                    hasBorder = selected.hasBorder,
                    filter = selected.filter,
                    updateSource = updateSource,
                )
                emitEvent(StickerEditorEvent.ShowMessage(successMessage))
            }.onFailure {
                emitEvent(StickerEditorEvent.ShowMessage("处理失败"))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /**
     * 替换选中贴纸位图：裁掉透明边、递增 [StickerItem.textureRevision] 触发 GL 纹理重建。
     * [updateSource] 为 true 时同步更新 sourceBitmap（去背/滤镜等不可逆操作）。
     */
    private suspend fun replaceSelectedBitmap(
        newBitmap: Bitmap,
        hasBorder: Boolean,
        filter: StickerFilter,
        updateSource: Boolean,
    ) {
        val selectedId = _uiState.value.scene.selectedId ?: return
        val finalBitmap = withContext(Dispatchers.Default) {
            val trimmed = StickerBitmapAnalyzer.trimToContent(newBitmap)
            if (trimmed !== newBitmap) {
                if (!newBitmap.isRecycled) newBitmap.recycle()
                trimmed
            } else {
                newBitmap
            }
        }
        updateScene { scene ->
            scene.copy(
                stickers = scene.stickers.map { item ->
                    if (item.id != selectedId) return@map item
                    StickerImageOps.recycleIfDifferent(item.bitmap, finalBitmap)
                    item.copy(
                        bitmap = finalBitmap,
                        sourceBitmap = if (updateSource) finalBitmap else item.sourceBitmap,
                        hasBorder = hasBorder,
                        filter = filter,
                        contentRect = StickerContentRect(),
                        textureRevision = item.textureRevision + 1,
                    )
                },
            )
        }
    }

    private fun transformSelected(block: (StickerTransform) -> StickerTransform) {
        val selectedId = _uiState.value.scene.selectedId ?: return
        updateScene { scene ->
            scene.copy(
                stickers = scene.stickers.map { item ->
                    if (item.id == selectedId) item.copy(transform = block(item.transform)) else item
                },
            )
        }
    }

    private fun updateSelected(block: (StickerItem) -> StickerItem) {
        val selectedId = _uiState.value.scene.selectedId ?: return
        updateScene { scene ->
            scene.copy(
                stickers = scene.stickers.map { item ->
                    if (item.id == selectedId) block(item) else item
                },
            )
        }
    }

    private fun selectedItem(): StickerItem? {
        val id = _uiState.value.scene.selectedId ?: return null
        return _uiState.value.scene.stickers.find { it.id == id }
    }

    private fun updateScene(block: (StickerScene) -> StickerScene) {
        _uiState.update { it.copy(scene = block(it.scene)) }
    }

    private fun emitEvent(event: StickerEditorEvent) {
        viewModelScope.launch { _events.emit(event) }
    }

    /**
     * 新建贴纸项：普通图片裁透明边；文字/PNG 保留 alpha 并确保 ARGB_8888。
     */
    private suspend fun buildStickerItem(
        bitmap: Bitmap,
        transform: StickerTransform,
        zIndex: Int,
        preserveTransparency: Boolean = false,
    ): StickerItem {
        val hasAlpha = bitmap.hasAlpha()
        val finalBitmap = if (preserveTransparency && hasAlpha) {
            ensureArgb8888(bitmap)
        } else {
            val trimmed = withContext(Dispatchers.Default) {
                StickerBitmapAnalyzer.trimToContent(bitmap)
            }
            if (trimmed !== bitmap) {
                bitmap.recycle()
            }
            trimmed
        }
        return StickerItem(
            id = UUID.randomUUID().toString(),
            bitmap = finalBitmap,
            sourceBitmap = finalBitmap,
            transform = transform,
            zIndex = zIndex,
            contentRect = StickerContentRect(),
        )
    }

    private fun ensureArgb8888(bitmap: Bitmap): Bitmap {
        if (bitmap.config == Bitmap.Config.ARGB_8888 && bitmap.isMutable) {
            return bitmap
        }
        return bitmap.copy(Bitmap.Config.ARGB_8888, true).also { copy ->
            if (copy !== bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun nextTopZIndex(stickers: List<StickerItem>): Int =
        (stickers.maxOfOrNull { it.zIndex } ?: -1) + 1

    private fun textStickerTransform(bitmap: Bitmap, canvasWidthPx: Int): StickerTransform {
        val scale = StickerLayoutEngine.intrinsicDisplayScale(
            bitmapWidth = bitmap.width,
            canvasWidth = canvasWidthPx.toFloat().coerceAtLeast(1f),
        )
        return StickerTransform(centerX = 0.5f, centerY = 0.5f, scale = scale)
    }

    private fun gridTransform(index: Int, total: Int, scaleMultiplier: Float = 1f): StickerTransform {
        if (total <= 1) {
            return StickerTransform(
                centerX = 0.5f,
                centerY = 0.5f,
                scale = 0.85f * scaleMultiplier,
            )
        }
        val columns = ceil(sqrt(total.toDouble())).toInt().coerceAtLeast(1)
        val rows = ceil(total.toDouble() / columns).toInt().coerceAtLeast(1)
        val col = index % columns
        val row = index / columns
        return StickerTransform(
            centerX = (col + 0.5f) / columns,
            centerY = (row + 0.5f) / rows,
            scale = (0.9f / maxOf(columns, rows)).coerceIn(0.35f, 0.85f) * scaleMultiplier,
        )
    }
}
