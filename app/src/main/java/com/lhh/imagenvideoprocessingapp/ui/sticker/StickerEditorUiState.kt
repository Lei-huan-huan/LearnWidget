package com.lhh.imagenvideoprocessingapp.ui.sticker

import com.lhh.imagenvideoprocessingapp.domain.model.StickerItem
import com.lhh.imagenvideoprocessingapp.domain.model.StickerScene

data class StickerEditorUiState(
    val scene: StickerScene = StickerScene(),
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val statusMessage: String? = null,
)

sealed interface StickerEditorEvent {
    data class ShowMessage(val message: String) : StickerEditorEvent
    data class ExportSuccess(val uri: android.net.Uri) : StickerEditorEvent
}
