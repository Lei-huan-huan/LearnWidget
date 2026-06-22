package com.lhh.imagenvideoprocessingapp.ui.filter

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.lhh.imagenvideoprocessingapp.core.session.FilterSession
import com.lhh.imagenvideoprocessingapp.databinding.FragmentFilterBinding
import com.lhh.imagenvideoprocessingapp.ui.navigation.setupHostToolbar
import kotlinx.coroutines.launch

class FilterFragment : Fragment() {

    private var _binding: FragmentFilterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FilterViewModel by viewModels()
    private lateinit var filterAdapter: FilterListAdapter

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadImage(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentFilterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHostToolbar(binding.toolbar)
        binding.buttonPickImage.setOnClickListener { openImagePicker() }
        binding.buttonSave.setOnClickListener { viewModel.exportCurrent() }
        setupFilterList()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::renderState) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }

        consumePendingImage()
    }

    override fun onResume() {
        super.onResume()
        consumePendingImage()
    }

    private fun consumePendingImage() {
        val pending = FilterSession.pendingUri ?: return
        FilterSession.pendingUri = null
        viewModel.loadImage(pending)
    }

    private fun setupFilterList() {
        filterAdapter = FilterListAdapter { filter ->
            viewModel.selectFilter(filter)
        }
        binding.recyclerFilters.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false,
        )
        binding.recyclerFilters.adapter = filterAdapter
    }

    private fun openImagePicker() {
        pickImageLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    private fun renderState(state: FilterUiState) {
        binding.progressLoading.isVisible = state.isLoading || state.isExporting
        binding.buttonSave.isEnabled = state.hasImage && !state.isLoading && !state.isExporting
        binding.textEmptyHint.isVisible = !state.hasImage
        binding.imagePreview.isVisible = state.hasImage

        state.previewBitmap?.let { bitmap ->
            if (!bitmap.isRecycled) {
                binding.imagePreview.setImageBitmap(bitmap)
            }
        }

        filterAdapter.setSelected(state.currentFilter)
    }

    private fun handleEvent(event: FilterEvent) {
        when (event) {
            is FilterEvent.ShowMessage -> {
                Toast.makeText(requireContext(), event.message, Toast.LENGTH_SHORT).show()
            }
            is FilterEvent.ExportSuccess -> {
                Toast.makeText(requireContext(), event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.imagePreview.setImageDrawable(null)
        _binding = null
    }
}
