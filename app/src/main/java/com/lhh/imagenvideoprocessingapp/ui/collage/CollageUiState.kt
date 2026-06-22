package com.lhh.imagenvideoprocessingapp.ui.collage

import android.net.Uri
import com.lhh.imagenvideoprocessingapp.domain.model.CollageLayoutTemplate
import com.lhh.imagenvideoprocessingapp.ui.canvas.CanvasAspect

data class CollageUiState(
    val layouts: List<CollageLayoutTemplate> = emptyList(),
    val selectedLayoutId: String = "grid_4",
    val canvasAspect: CanvasAspect = CanvasAspect.SQUARE,
    val imageUris: List<Uri> = emptyList(),
    val gapDp: Int = 4,
    val backgroundColor: Int = android.graphics.Color.WHITE,
    val selectedCellIndex: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val contentRevision: Long = 0L,
    val statusMessage: String? = null,
)

sealed interface CollageEvent {
    data class ShowMessage(val message: String) : CollageEvent
    data class ExportSuccess(val uri: Uri) : CollageEvent
    data object NavigateToFilter : CollageEvent
}
