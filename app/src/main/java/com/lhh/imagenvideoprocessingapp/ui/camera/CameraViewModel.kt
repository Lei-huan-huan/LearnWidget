package com.lhh.imagenvideoprocessingapp.ui.camera

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lhh.imagenvideoprocessingapp.domain.usecase.ExportStickerUseCase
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

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val exportUseCase = ExportStickerUseCase(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CameraEvent>()
    val events: SharedFlow<CameraEvent> = _events.asSharedFlow()

    fun setMode(mode: CameraMode) {
        if (_uiState.value.isRecording) return
        _uiState.update { it.copy(mode = mode) }
    }

    fun selectFilter(filter: com.seu.magicfilter.filter.helper.MagicFilterType) {
        _uiState.update { it.copy(currentFilter = filter) }
    }

    fun setFrontCamera(front: Boolean) {
        _uiState.update { it.copy(isFrontCamera = front) }
    }

    fun setCapturing(capturing: Boolean) {
        _uiState.update { it.copy(isCapturing = capturing) }
    }

    fun onRecordingStarted() {
        _uiState.update {
            it.copy(isRecording = true, recordingDurationMs = 0L)
        }
    }

    fun updateRecordingDuration(durationMs: Long) {
        _uiState.update { it.copy(recordingDurationMs = durationMs) }
    }

    fun onRecordingStopped() {
        _uiState.update { it.copy(isRecording = false, recordingDurationMs = 0L) }
    }

    /** 保存 GL 预览帧（已与屏幕所见一致，含滤镜）。 */
    fun savePreviewBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    exportUseCase.saveBitmap(bitmap).getOrThrow()
                }
            }.onSuccess { uri ->
                _uiState.update { it.copy(isCapturing = false) }
                emitEvent(CameraEvent.PhotoSaved(uri))
            }.onFailure { error ->
                _uiState.update { it.copy(isCapturing = false) }
                emitEvent(CameraEvent.Error(error.message ?: "保存失败"))
            }
        }
    }

    fun onVideoSaved(uri: Uri?) {
        _uiState.update { it.copy(isRecording = false, recordingDurationMs = 0L) }
        if (uri != null) {
            emitEvent(CameraEvent.VideoSaved(uri))
        }
    }

    fun onCaptureError(message: String) {
        _uiState.update { it.copy(isCapturing = false, isRecording = false, recordingDurationMs = 0L) }
        emitEvent(CameraEvent.Error(message))
    }

    private fun emitEvent(event: CameraEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
    }
}

sealed interface CameraEvent {
    data class PhotoSaved(val uri: Uri) : CameraEvent
    data class VideoSaved(val uri: Uri) : CameraEvent
    data class Error(val message: String) : CameraEvent
}
