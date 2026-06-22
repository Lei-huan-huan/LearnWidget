package com.lhh.imagenvideoprocessingapp.ui.camera

import com.seu.magicfilter.filter.helper.MagicFilterType

data class CameraUiState(
    val mode: CameraMode = CameraMode.PHOTO,
    val currentFilter: MagicFilterType = MagicFilterType.NONE,
    val isFrontCamera: Boolean = false,
    val isCapturing: Boolean = false,
    val isRecording: Boolean = false,
    val recordingDurationMs: Long = 0L,
)
