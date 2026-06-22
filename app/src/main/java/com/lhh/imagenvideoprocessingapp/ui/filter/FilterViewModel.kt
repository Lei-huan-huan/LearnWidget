package com.lhh.imagenvideoprocessingapp.ui.filter

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lhh.imagenvideoprocessingapp.data.repository.ImageRepository
import com.lhh.imagenvideoprocessingapp.domain.usecase.ExportStickerUseCase
import com.seu.magicfilter.filter.helper.MagicFilterType
import com.seu.magicfilter.utils.MagicBitmapFilter
import java.util.concurrent.Executors
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FilterUiState(
    val currentFilter: MagicFilterType = MagicFilterType.NONE,
    val previewBitmap: Bitmap? = null,
    val hasImage: Boolean = false,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
)

sealed class FilterEvent {
    data class ShowMessage(val message: String) : FilterEvent()
    data class ExportSuccess(val message: String) : FilterEvent()
}

class FilterViewModel(application: Application) : AndroidViewModel(application) {

    private val imageRepository = ImageRepository(application)
    private val exportUseCase = ExportStickerUseCase(application)

    private val filterDispatcher: ExecutorCoroutineDispatcher =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "MagicFilter")
        }.asCoroutineDispatcher()

    private var sourceBitmap: Bitmap? = null
    private var previewBitmap: Bitmap? = null
    private var applyGeneration = 0

    private val _uiState = MutableStateFlow(FilterUiState())
    val uiState: StateFlow<FilterUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FilterEvent>()
    val events: SharedFlow<FilterEvent> = _events.asSharedFlow()

    fun loadImage(uri: Uri) {
        viewModelScope.launch {
            applyGeneration++
            _uiState.update { it.copy(isLoading = true) }
            val decoded = withContext(filterDispatcher) {
                imageRepository.decodePreview(uri, maxSize = 2048)
            }
            if (decoded == null) {
                _uiState.update { it.copy(isLoading = false) }
                emitEvent(FilterEvent.ShowMessage("无法加载图片"))
                return@launch
            }
            replaceSourceBitmap(decoded)
            applyFilterInternal(MagicFilterType.NONE)
        }
    }

    fun selectFilter(filter: MagicFilterType) {
        if (sourceBitmap == null) return
        applyFilterInternal(filter)
    }

    fun exportCurrent() {
        val bitmap = previewBitmap ?: return
        if (bitmap.isRecycled) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val copy = withContext(filterDispatcher) {
                bitmap.copy(Bitmap.Config.ARGB_8888, true)
            }
            exportUseCase.saveBitmap(copy)
                .onSuccess {
                    emitEvent(FilterEvent.ExportSuccess("已保存到相册"))
                }
                .onFailure {
                    emitEvent(FilterEvent.ShowMessage("保存失败"))
                }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    private fun applyFilterInternal(filter: MagicFilterType) {
        val source = sourceBitmap ?: return
        val generation = ++applyGeneration

        if (filter == MagicFilterType.NONE) {
            val previous = previewBitmap
            previewBitmap = source
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasImage = true,
                    currentFilter = filter,
                    previewBitmap = source,
                )
            }
            recyclePreview(previous, source)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, currentFilter = filter) }
            val rendered = try {
                withContext(filterDispatcher) {
                    MagicBitmapFilter.apply(getApplication(), source, filter)
                }
            } catch (_: Exception) {
                null
            }

            if (generation != applyGeneration) {
                rendered?.let { bitmap ->
                    if (bitmap !== source && !bitmap.isRecycled) bitmap.recycle()
                }
                return@launch
            }

            val output = when {
                rendered == null || rendered.isRecycled -> source.copy(Bitmap.Config.ARGB_8888, true)
                else -> rendered
            }

            val previous = previewBitmap
            previewBitmap = output
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasImage = true,
                    currentFilter = filter,
                    previewBitmap = output,
                )
            }
            recyclePreview(previous, source)
        }
    }

    private fun recyclePreview(candidate: Bitmap?, source: Bitmap) {
        if (candidate != null && candidate !== source && !candidate.isRecycled) {
            candidate.recycle()
        }
    }

    private fun replaceSourceBitmap(bitmap: Bitmap) {
        sourceBitmap?.let { old ->
            if (old !== bitmap && !old.isRecycled) old.recycle()
        }
        previewBitmap?.let { old ->
            if (old !== bitmap && old !== sourceBitmap && !old.isRecycled) old.recycle()
        }
        sourceBitmap = bitmap
        previewBitmap = null
    }

    private fun emitEvent(event: FilterEvent) {
        viewModelScope.launch { _events.emit(event) }
    }

    override fun onCleared() {
        applyGeneration++
        filterDispatcher.close()
        previewBitmap?.let { bitmap ->
            if (bitmap !== sourceBitmap && !bitmap.isRecycled) bitmap.recycle()
        }
        sourceBitmap?.let { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        sourceBitmap = null
        previewBitmap = null
        super.onCleared()
    }
}
