package com.lhh.imagenvideoprocessingapp.ui.filter

import android.graphics.Bitmap
import com.seu.magicfilter.filter.helper.MagicFilterType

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
