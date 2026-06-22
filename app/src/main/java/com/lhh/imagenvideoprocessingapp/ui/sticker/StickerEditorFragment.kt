package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.lhh.imagenvideoprocessingapp.ui.navigation.AppNavigator
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.databinding.FragmentStickerEditorBinding
import com.lhh.imagenvideoprocessingapp.domain.model.StickerTransform
import com.lhh.imagenvideoprocessingapp.domain.usecase.ExportStickerUseCase
import kotlinx.coroutines.launch

class StickerEditorFragment : Fragment() {

    private var _binding: FragmentStickerEditorBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StickerEditorViewModel by viewModels()
    private val exportUseCase by lazy { ExportStickerUseCase(requireContext()) }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.addSticker(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentStickerEditorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (savedInstanceState == null) {
            viewModel.consumePendingUris()
        }

        binding.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
        binding.buttonSave.setOnClickListener { exportComposition() }
        binding.buttonRemoveBg.setOnClickListener { viewModel.removeBackground() }
        binding.buttonBorder.setOnClickListener { viewModel.toggleBorder() }
        binding.buttonFlipH.setOnClickListener { viewModel.flipHorizontal() }
        binding.buttonFlipV.setOnClickListener { viewModel.flipVertical() }
        binding.buttonRotate90.setOnClickListener { viewModel.rotate90() }
        binding.buttonCrop.setOnClickListener { viewModel.cropSelected() }
        binding.buttonFilter.setOnClickListener { viewModel.cycleFilter() }
        binding.buttonDelete.setOnClickListener { viewModel.deleteSelected() }
        binding.buttonAddSticker.setOnClickListener { openImagePicker() }

        binding.stickerGlView.stickerListener = object : StickerGlSurfaceView.Listener {
            override fun onStickerSelected(id: String?) {
                viewModel.selectSticker(id)
            }

            override fun onStickerTransformChanged(id: String, transform: StickerTransform) {
                viewModel.updateTransform(id, transform)
            }

            override fun onStickerDeleted(id: String) {
                viewModel.deleteSticker(id)
            }

            override fun onSceneChanged() {
                syncOverlay()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::renderState) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }
    }

    private fun renderState(state: StickerEditorUiState) {
        binding.progressLoading.isVisible = state.isLoading || state.isExporting
        binding.buttonSave.isEnabled = !state.isExporting && state.scene.stickers.isNotEmpty()
        binding.stickerGlView.setScene(state.scene)
        binding.stickerGlView.post { syncOverlay() }

        val hasSelection = state.scene.selectedId != null
        binding.buttonRemoveBg.isEnabled = hasSelection && !state.isExporting && !state.isLoading
        binding.buttonBorder.isEnabled = hasSelection && !state.isExporting && !state.isLoading
        binding.buttonFlipH.isEnabled = hasSelection && !state.isExporting
        binding.buttonFlipV.isEnabled = hasSelection && !state.isExporting
        binding.buttonRotate90.isEnabled = hasSelection && !state.isExporting
        binding.buttonCrop.isEnabled = hasSelection && !state.isExporting && !state.isLoading
        binding.buttonFilter.isEnabled = hasSelection && !state.isExporting && !state.isLoading
        binding.buttonDelete.isEnabled = hasSelection && !state.isExporting
    }

    private fun syncOverlay() {
        if (_binding == null) return
        val canvasW = binding.stickerGlView.width.toFloat()
        val canvasH = binding.stickerGlView.height.toFloat()
        if (canvasW <= 0f || canvasH <= 0f) return
        val scene = binding.stickerGlView.currentScene
        val selected = scene.selectedId?.let { id -> scene.stickers.find { it.id == id } }
        binding.handleOverlay.updateSelection(selected, canvasW, canvasH)
    }

    private fun exportComposition() {
        binding.progressLoading.isVisible = true
        binding.stickerGlView.requestCapture(2048) { bitmap ->
            viewLifecycleOwner.lifecycleScope.launch {
                exportUseCase.saveBitmap(bitmap)
                    .onSuccess { uri ->
                        startActivity(AppNavigator.exportSuccess(requireContext(), uri.toString()))
                    }
                    .onFailure {
                        Toast.makeText(requireContext(), R.string.sticker_export_failed, Toast.LENGTH_SHORT).show()
                    }
                binding.progressLoading.isVisible = false
            }
        }
    }

    private fun handleEvent(event: StickerEditorEvent) {
        when (event) {
            is StickerEditorEvent.ShowMessage -> {
                Toast.makeText(requireContext(), event.message, Toast.LENGTH_SHORT).show()
            }
            is StickerEditorEvent.ExportSuccess -> Unit
        }
    }

    private fun openImagePicker() {
        pickImageLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    override fun onDestroyView() {
        binding.stickerGlView.stickerListener = null
        binding.stickerGlView.releaseGlResources()
        super.onDestroyView()
        _binding = null
    }
}
