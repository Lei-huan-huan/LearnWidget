package com.lhh.imagenvideoprocessingapp.ui.collage

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.core.session.CollageSession
import com.lhh.imagenvideoprocessingapp.databinding.FragmentCollageBinding
import com.lhh.imagenvideoprocessingapp.domain.model.CellTransform
import com.lhh.imagenvideoprocessingapp.ui.canvas.CanvasAspect
import com.lhh.imagenvideoprocessingapp.ui.canvas.CanvasEditorActivity
import com.lhh.imagenvideoprocessingapp.ui.navigation.AppNavigator
import kotlinx.coroutines.launch

class CollageFragment : Fragment() {

    private var _binding: FragmentCollageBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CollageViewModel by viewModels()
    private val templateAdapter = LayoutTemplateAdapter { template ->
        viewModel.selectLayout(template.id)
    }

    private val pickImagesLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.assignImagesFromSelectedCell(uris)
        }
    }

    private val pickSingleImageLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.assignImagesFromSelectedCell(listOf(uri))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCollageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()

        binding.recyclerTemplates.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false,
        )
        binding.recyclerTemplates.adapter = templateAdapter

        binding.buttonPickImages.setOnClickListener { openImagePicker(single = false) }
        binding.buttonFreeCollage.setOnClickListener {
            startActivity(CanvasEditorActivity.createIntent(requireContext()))
        }
        binding.buttonExport.setOnClickListener { showExportDialog() }
        binding.sliderGap.addOnChangeListener { _, value, _ ->
            viewModel.setGap(value.toInt())
        }
        setupCanvasRatioChips()

        binding.collageEditor.listener = object : CollageEditorView.Listener {
            override fun onCellSelected(index: Int) {
                viewModel.selectCell(index)
                updatePickButtonLabel(index)
            }

            override fun onCellTransformChanged(index: Int, transform: CellTransform) {
                viewModel.updateCellTransform(index, transform)
            }

            override fun onCellDoubleTap(index: Int) {
                viewModel.selectCell(index)
                openImagePicker(single = true)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::renderState) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }

        consumePendingImages()
    }

    private fun setupCanvasRatioChips() {
        CanvasAspect.entries.forEach { aspect ->
            val chip = Chip(requireContext()).apply {
                text = getString(aspect.labelRes)
                isCheckable = true
                tag = aspect
                setOnClickListener { viewModel.selectCanvasAspect(aspect) }
            }
            binding.chipGroupCanvasRatio.addView(chip)
        }
    }

    private fun applyCanvasAspect(aspect: CanvasAspect) {
        val params = binding.collageEditor.layoutParams as ConstraintLayout.LayoutParams
        params.dimensionRatio = aspect.dimensionRatio
        binding.collageEditor.layoutParams = params
        binding.collageEditor.requestLayout()
    }

    private fun updateCanvasRatioChips(aspect: CanvasAspect) {
        for (index in 0 until binding.chipGroupCanvasRatio.childCount) {
            val chip = binding.chipGroupCanvasRatio.getChildAt(index) as Chip
            chip.isChecked = chip.tag == aspect
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        binding.toolbar.setNavigationOnClickListener {
            if (!findNavController().navigateUp()) {
                requireActivity().finish()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        consumePendingImages()
    }

    private fun consumePendingImages() {
        val pending = CollageSession.pendingUris
        if (pending.isEmpty()) return
        CollageSession.pendingUris = emptyList()
        viewModel.importImagesBulk(pending)
    }

    private fun showExportDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.collage_export)
            .setMessage(R.string.collage_export_filter_prompt)
            .setPositiveButton(R.string.collage_export_save) { _, _ ->
                viewModel.export(gapPx = dpToPx(binding.sliderGap.value))
            }
            .setNeutralButton(R.string.collage_export_with_filter) { _, _ ->
                viewModel.exportForFilter(gapPx = dpToPx(binding.sliderGap.value))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun renderState(state: CollageUiState) {
        binding.progressLoading.isVisible = state.isLoading || state.isExporting
        binding.buttonExport.isEnabled =
            !state.isExporting && !state.isLoading && viewModel.hasAnyImage()

        templateAdapter.selectedLayoutId = state.selectedLayoutId
        templateAdapter.submitList(state.layouts) {
            templateAdapter.notifyDataSetChanged()
        }

        updatePickButtonLabel(state.selectedCellIndex)

        binding.textStatus.text = state.statusMessage ?: getString(
            R.string.collage_editor_hint_selected,
            state.selectedCellIndex + 1,
        )

        binding.collageEditor.setRenderData(
            viewModel.getRenderData(gapPx = dpToPx(state.gapDp.toFloat())),
        )

        applyCanvasAspect(state.canvasAspect)
        updateCanvasRatioChips(state.canvasAspect)
    }

    private fun updatePickButtonLabel(selectedCellIndex: Int) {
        binding.buttonPickImages.text = getString(
            R.string.collage_pick_for_cell,
            selectedCellIndex + 1,
        )
    }

    private fun handleEvent(event: CollageEvent) {
        when (event) {
            is CollageEvent.ShowMessage -> {
                Toast.makeText(requireContext(), event.message, Toast.LENGTH_SHORT).show()
            }
            is CollageEvent.ExportSuccess -> {
                findNavController().navigate(
                    R.id.action_collage_to_exportSuccess,
                    bundleOf("exportUri" to event.uri.toString()),
                )
            }
            CollageEvent.NavigateToFilter -> {
                startActivity(AppNavigator.filter(requireContext()))
            }
        }
    }

    private fun openImagePicker(single: Boolean) {
        if (single) {
            pickSingleImageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        } else {
            pickImagesLauncher.launch("image/*")
        }
    }

    private fun dpToPx(value: Float): Float {
        return value * resources.displayMetrics.density
    }

    override fun onDestroyView() {
        binding.collageEditor.listener = null
        super.onDestroyView()
        _binding = null
    }
}
