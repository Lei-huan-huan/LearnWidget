package com.lhh.imagenvideoprocessingapp.ui.camera

import android.Manifest
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.google.common.util.concurrent.ListenableFuture
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.data.repository.MediaCaptureRepository
import com.lhh.imagenvideoprocessingapp.databinding.FragmentCameraBinding
import com.lhh.imagenvideoprocessingapp.core.session.CollageSession
import com.lhh.imagenvideoprocessingapp.ui.filter.FilterListAdapter
import com.lhh.imagenvideoprocessingapp.ui.navigation.AppNavigator
import com.seu.magicfilter.filter.helper.MagicFilterType
import com.seu.magicfilter.utils.MagicParams
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 相机页：GL 实时滤镜预览；拍照/录像直接采集当前画面，所见即所得。
 */
class CameraFragment : Fragment() {

    private var _binding: FragmentCameraBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CameraViewModel by viewModels()

    private lateinit var mediaCaptureRepository: MediaCaptureRepository
    private lateinit var filterAdapter: FilterListAdapter

    private var preview: Preview? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>? = null
    private var isFrontCamera = false
    private var recordingTimerJob: Job? = null
    private var recordingStartTimeMs: Long = 0L
    private var isGlRecording = false

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            bindCameraUseCases()
        } else {
            showToast(getString(R.string.camera_permission_denied))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCameraBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        MagicParams.context = requireContext().applicationContext
        mediaCaptureRepository = MediaCaptureRepository(requireContext())

        setupFilterList()
        setupPreviewSurfaceListener()
        setupVideoRecordListener()
        setupControls()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::renderState) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }

        ensureCameraPermission()
    }

    private fun setupFilterList() {
        filterAdapter = FilterListAdapter(CameraFilterCatalog.filters) { filter ->
            viewModel.selectFilter(filter)
        }
        binding.recyclerFilters.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false,
        )
        binding.recyclerFilters.adapter = filterAdapter
    }

    private fun setupVideoRecordListener() {
        binding.filterPreviewView.setOnVideoRecordListener { file ->
            if (!isAdded || _binding == null) return@setOnVideoRecordListener
            lifecycleScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        mediaCaptureRepository.saveVideoFileToGallery(file)
                    }
                }.onSuccess { uri ->
                    isGlRecording = false
                    stopRecordingTimer()
                    viewModel.onVideoSaved(uri)
                }.onFailure {
                    isGlRecording = false
                    stopRecordingTimer()
                    viewModel.onCaptureError(getString(R.string.camera_video_failed))
                }
            }
        }
    }

    /** GL 上下文就绪后再绑定 CameraX；输入 Surface 由预览 View 按请求创建。 */
    private fun setupPreviewSurfaceListener() {
        binding.filterPreviewView.setOnPreviewSurfaceReadyListener {
            if (hasCameraPermission()) {
                bindCameraUseCases()
            }
        }
    }

    private fun setupControls() {
        binding.buttonFlipCamera.setOnClickListener { flipCamera() }
        binding.buttonBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
        binding.textModePhoto.setOnClickListener { viewModel.setMode(CameraMode.PHOTO) }
        binding.textModeVideo.setOnClickListener { viewModel.setMode(CameraMode.VIDEO) }
        binding.buttonShutter.setOnClickListener { onShutterClicked() }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        preview?.targetRotation = binding.filterPreviewView.display.rotation
        bindCameraSelector()
    }

    override fun onPause() {
        if (isGlRecording) {
            stopVideoRecording()
        }
        super.onPause()
    }

    private fun renderState(state: CameraUiState) {
        binding.textModePhoto.isSelected = state.mode == CameraMode.PHOTO
        binding.textModeVideo.isSelected = state.mode == CameraMode.VIDEO
        filterAdapter.setSelected(state.currentFilter)
        binding.filterPreviewView.setFilter(state.currentFilter)

        binding.layoutRecordingBadge.isVisible = state.isRecording
        binding.textRecordingDuration.text = formatDuration(state.recordingDurationMs)

        binding.viewShutterInner.isVisible = state.isRecording
        binding.buttonShutter.background = ContextCompat.getDrawable(
            requireContext(),
            if (state.isRecording) {
                R.drawable.bg_camera_shutter_recording
            } else {
                R.drawable.bg_camera_shutter_photo
            },
        )

        binding.textCameraHint.text = when {
            state.isRecording -> getString(R.string.camera_recording_hint)
            state.currentFilter != MagicFilterType.NONE ->
                getString(R.string.camera_live_filter_hint)
            else -> getString(R.string.camera_preview_hint)
        }

        binding.layoutModeSelector.isEnabled = !state.isRecording
        binding.buttonFlipCamera.isEnabled = !state.isRecording
        binding.recyclerFilters.isEnabled = !state.isRecording
        binding.textModePhoto.alpha = if (state.isRecording) 0.4f else 1f
        binding.textModeVideo.alpha = if (state.isRecording) 0.4f else 1f
        binding.buttonShutter.isEnabled = !state.isCapturing
    }

    private fun handleEvent(event: CameraEvent) {
        when (event) {
            is CameraEvent.PhotoSaved -> {
                Snackbar.make(binding.root, R.string.camera_photo_saved, Snackbar.LENGTH_LONG)
                    .setAction(R.string.camera_go_collage) {
                        CollageSession.pendingUris = listOf(event.uri)
                        startActivity(AppNavigator.collage(requireContext()))
                    }
                    .show()
            }

            is CameraEvent.VideoSaved -> {
                Snackbar.make(binding.root, R.string.camera_video_saved, Snackbar.LENGTH_SHORT).show()
            }

            is CameraEvent.Error -> showToast(event.message)
        }
    }

    private fun onShutterClicked() {
        when (viewModel.uiState.value.mode) {
            CameraMode.PHOTO -> takePhoto()
            CameraMode.VIDEO -> toggleVideoRecording()
        }
    }

    private fun takePhoto() {
        if (viewModel.uiState.value.isCapturing) return

        viewModel.setCapturing(true)
        flashCapture()
        binding.filterPreviewView.capturePhoto(
            object : CameraXFilterPreviewView.OnPhotoCaptureListener {
                override fun onPhotoCaptured(bitmap: Bitmap) {
                    viewModel.savePreviewBitmap(bitmap)
                }

                override fun onPhotoCaptureFailed() {
                    viewModel.onCaptureError(
                        getString(R.string.camera_capture_failed, ""),
                    )
                }
            },
        )
    }

    private fun toggleVideoRecording() {
        if (isGlRecording) {
            stopVideoRecording()
        } else {
            startVideoRecording()
        }
    }

    private fun startVideoRecording() {
        if (isGlRecording) return

        val tempFile = File(requireContext().cacheDir, "camera_vid_${System.currentTimeMillis()}.mp4")
        binding.filterPreviewView.setRecordingOutputFile(tempFile)
        binding.filterPreviewView.setFilter(viewModel.uiState.value.currentFilter)
        binding.filterPreviewView.changeRecordingState(true)
        isGlRecording = true
        recordingStartTimeMs = System.currentTimeMillis()
        viewModel.onRecordingStarted()
        startRecordingTimer()
    }

    private fun stopVideoRecording() {
        if (!isGlRecording) return
        binding.filterPreviewView.changeRecordingState(false)
        viewModel.onRecordingStopped()
    }

    private fun startRecordingTimer() {
        stopRecordingTimer()
        recordingTimerJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                viewModel.updateRecordingDuration(System.currentTimeMillis() - recordingStartTimeMs)
                delay(500L)
            }
        }
    }

    private fun stopRecordingTimer() {
        recordingTimerJob?.cancel()
        recordingTimerJob = null
    }

    private fun flipCamera() {
        if (viewModel.uiState.value.isRecording) return
        if (!binding.buttonFlipCamera.isEnabled) return
        isFrontCamera = !isFrontCamera
        viewModel.setFrontCamera(isFrontCamera)
        binding.buttonFlipCamera.isEnabled = false
        binding.filterPreviewView.prepareForCameraSwitch()
        bindCameraSelector()
    }

    private fun flashCapture() {
        binding.viewCaptureFlash.isVisible = true
        binding.viewCaptureFlash.alpha = 0.85f
        ObjectAnimator.ofFloat(binding.viewCaptureFlash, View.ALPHA, 0.85f, 0f).apply {
            duration = 180L
            start()
        }.addUpdateListener {
            if (binding.viewCaptureFlash.alpha <= 0.01f) {
                binding.viewCaptureFlash.isVisible = false
            }
        }
    }

    private fun ensureCameraPermission() {
        when {
            hasCameraPermission() -> bindCameraUseCases()
            else -> requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun bindCameraUseCases() {
        if (!isAdded || _binding == null) return

        val mainExecutor = ContextCompat.getMainExecutor(requireContext())
        if (cameraProvider != null) {
            ensurePreviewUseCase(mainExecutor)
            bindCameraSelector()
            return
        }

        if (cameraProviderFuture == null) {
            cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        }
        cameraProviderFuture?.addListener({
            if (!isAdded || _binding == null) return@addListener
            cameraProvider = cameraProviderFuture?.get()
            ensurePreviewUseCase(mainExecutor)
            bindCameraSelector()
        }, mainExecutor)
    }

    /**
     * Preview 只创建一次；每次 CameraX 请求 Surface 时由 GL View 新建输入纹理。
     * 须在 GL 上下文就绪后绑定，否则 Preview 无有效 Surface。
     */
    private fun ensurePreviewUseCase(
        mainExecutor: java.util.concurrent.Executor,
    ) {
        if (preview != null) return

        val rotation = binding.filterPreviewView.display.rotation
        preview = Preview.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .setTargetRotation(rotation)
            .build()
            .also { previewUseCase ->
                previewUseCase.setSurfaceProvider { request ->
                    val width = request.resolution.width
                    val height = request.resolution.height
                    binding.filterPreviewView.handleCameraSurfaceRequest(
                        request,
                        mainExecutor,
                    ) { rotationDegrees ->
                        binding.filterPreviewView.updatePreviewLayout(
                            width,
                            height,
                            rotationDegrees,
                        )
                        binding.buttonFlipCamera.isEnabled =
                            !viewModel.uiState.value.isRecording
                    }
                }
            }
    }

    private fun bindCameraSelector() {
        val provider = cameraProvider ?: return
        val previewUseCase = preview ?: return
        if (!isAdded || _binding == null) return

        val cameraSelector = if (isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        provider.unbindAll()
        try {
            provider.bindToLifecycle(
                viewLifecycleOwner,
                cameraSelector,
                previewUseCase,
            )
            binding.buttonFlipCamera.isEnabled = !viewModel.uiState.value.isRecording
        } catch (exception: Exception) {
            binding.buttonFlipCamera.isEnabled = !viewModel.uiState.value.isRecording
            showToast(getString(R.string.camera_bind_failed, exception.message.orEmpty()))
        }
    }

    private fun formatDuration(durationMs: Long): String {
        val totalSeconds = durationMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        if (isGlRecording) {
            binding.filterPreviewView.changeRecordingState(false)
            isGlRecording = false
        }
        stopRecordingTimer()
        binding.filterPreviewView.releasePreviewSurface()
        preview = null
        cameraProvider = null
        cameraProviderFuture = null
        super.onDestroyView()
        _binding = null
    }
}
