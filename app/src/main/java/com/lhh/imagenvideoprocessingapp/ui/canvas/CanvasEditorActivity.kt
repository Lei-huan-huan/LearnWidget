package com.lhh.imagenvideoprocessingapp.ui.canvas

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.lhh.imagenvideoprocessingapp.BuildConfig
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.databinding.ActivityCanvasEditorBinding
import com.lhh.imagenvideoprocessingapp.databinding.DialogCanvasTextStickerBinding
import com.lhh.imagenvideoprocessingapp.databinding.ItemCanvasTextColorSwatchBinding
import com.lhh.imagenvideoprocessingapp.domain.model.StickerTransform
import com.lhh.imagenvideoprocessingapp.domain.usecase.ExportImageFormat
import com.lhh.imagenvideoprocessingapp.domain.usecase.ExportStickerUseCase
import com.lhh.imagenvideoprocessingapp.core.session.FilterSession
import com.lhh.imagenvideoprocessingapp.ui.navigation.AppNavigator
import com.lhh.imagenvideoprocessingapp.ui.sticker.StickerEditorEvent
import com.lhh.imagenvideoprocessingapp.ui.sticker.StickerEditorViewModel
import com.lhh.imagenvideoprocessingapp.ui.sticker.StickerGlSurfaceView
import com.lhh.imagenvideoprocessingapp.ui.sticker.StickerLayoutEngine
import java.io.File
import kotlinx.coroutines.launch

/**
 * 独立画布编辑器：最多 9 张图，OpenGL ES 渲染，支持拖动 / 缩放 / 旋转。
 */
class CanvasEditorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCanvasEditorBinding
    private val viewModel: StickerEditorViewModel by viewModels()
    private val exportUseCase by lazy { ExportStickerUseCase(this) }

    private var currentAspect: CanvasAspect = CanvasAspect.DEFAULT

    private val pickImagesLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        if (uris.isEmpty()) {
            return@registerForActivityResult
        }
        val limited = uris.take(MAX_IMAGES)
        if (uris.size > MAX_IMAGES) {
            Toast.makeText(this, getString(R.string.canvas_editor_max_images, MAX_IMAGES), Toast.LENGTH_SHORT).show()
        }
        if (viewModel.uiState.value.scene.stickers.isEmpty()) {
            viewModel.loadStickers(
                limited,
                MAX_IMAGES,
                preserveTransparency = true,
                scaleMultiplier = DEFAULT_STICKER_SCALE_MULTIPLIER,
            )
        } else {
            viewModel.appendStickers(
                limited,
                MAX_IMAGES,
                preserveTransparency = true,
                scaleMultiplier = DEFAULT_STICKER_SCALE_MULTIPLIER,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCanvasEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.buttonSave.setOnClickListener { showExportDialog() }
        binding.buttonAddImages.setOnClickListener { openImagePicker() }
        binding.buttonAddText.setOnClickListener { showTextStickerDialog() }
        binding.buttonBackgroundColor.setOnClickListener { showBackgroundColorDialog() }

        viewModel.setBackgroundColor(CanvasSpec.DEFAULT_BACKGROUND)
        applyCanvasFrameBackground(CanvasSpec.DEFAULT_BACKGROUND)

        setupAspectRatioChips()
        applyCanvasAspect(currentAspect)

        binding.stickerGlView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            syncOverlay()
        }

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

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::renderState) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }

        if (savedInstanceState == null) {
            loadInitialImages()
        }
    }

    private fun setupAspectRatioChips() {
        CanvasAspect.entries.forEach { aspect ->
            val chip = Chip(this).apply {
                text = getString(aspect.labelRes)
                isCheckable = true
                tag = aspect
                setOnClickListener { selectAspect(aspect) }
            }
            binding.chipGroupCanvasRatio.addView(chip)
        }
        updateAspectChipSelection()
    }

    private fun selectAspect(aspect: CanvasAspect) {
        if (aspect == currentAspect) return
        currentAspect = aspect
        applyCanvasAspect(aspect)
        updateAspectChipSelection()
    }

    private fun updateAspectChipSelection() {
        for (index in 0 until binding.chipGroupCanvasRatio.childCount) {
            val chip = binding.chipGroupCanvasRatio.getChildAt(index) as Chip
            chip.isChecked = chip.tag == currentAspect
        }
    }

    private fun applyCanvasAspect(aspect: CanvasAspect) {
        val params = binding.layoutCanvas.layoutParams as ConstraintLayout.LayoutParams
        params.dimensionRatio = aspect.dimensionRatio
        binding.layoutCanvas.layoutParams = params
        binding.layoutCanvas.requestLayout()
    }

    private fun loadInitialImages() {
        val fromIntent = readUriListExtra()
        if (!fromIntent.isNullOrEmpty()) {
            viewModel.loadStickers(
                fromIntent,
                MAX_IMAGES,
                preserveTransparency = true,
                scaleMultiplier = DEFAULT_STICKER_SCALE_MULTIPLIER,
            )
            return
        }
        val testDir = intent.getStringExtra(EXTRA_TEST_IMAGE_DIR)
        if (BuildConfig.DEBUG && !testDir.isNullOrBlank()) {
            val testUris = loadUrisFromDir(testDir)
            if (testUris.isNotEmpty()) {
                viewModel.loadStickers(
                    testUris,
                    MAX_IMAGES,
                    preserveTransparency = true,
                    scaleMultiplier = DEFAULT_STICKER_SCALE_MULTIPLIER,
                )
            }
        }
    }

    private fun showBackgroundColorDialog() {
        val options = CanvasBackgroundPalette.options
        val labels = options.map { getString(it.labelRes) }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.canvas_editor_bg_color)
            .setItems(labels) { _, index ->
                val color = CanvasBackgroundPalette.opaque(options[index].color)
                viewModel.setBackgroundColor(color)
                applyCanvasFrameBackground(color)
            }
            .show()
    }

    private fun applyCanvasFrameBackground(color: Int) {
        val strokeColor = getColor(R.color.outline_default)
        binding.layoutCanvas.background = GradientDrawable().apply {
            setColor(color)
            setStroke((resources.displayMetrics.density).toInt().coerceAtLeast(1), strokeColor)
        }
    }

    private fun loadUrisFromDir(dirPath: String?): List<Uri> {
        if (dirPath.isNullOrBlank()) return emptyList()
        val dir = File(dirPath)
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS }
            ?.sortedBy { it.name }
            ?.map { it.toUri() }
            .orEmpty()
    }

    @Suppress("DEPRECATION")
    private fun readUriListExtra(): ArrayList<Uri>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(EXTRA_URIS, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra(EXTRA_URIS)
        }
    }

    private fun openImagePicker() {
        val current = viewModel.uiState.value.scene.stickers.size
        if (current >= MAX_IMAGES) {
            Toast.makeText(this, getString(R.string.canvas_editor_max_images, MAX_IMAGES), Toast.LENGTH_SHORT).show()
            return
        }
        pickImagesLauncher.launch("image/*")
    }

    private fun showTextStickerDialog() {
        if (viewModel.uiState.value.scene.stickers.size >= MAX_IMAGES) {
            Toast.makeText(this, getString(R.string.canvas_editor_max_images, MAX_IMAGES), Toast.LENGTH_SHORT).show()
            return
        }
        val dialogBinding = DialogCanvasTextStickerBinding.inflate(layoutInflater)
        var selectedTextColor = TextStickerColorPalette.defaultColor
        setupTextColorChips(dialogBinding, selectedTextColor) { selectedTextColor = it }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.canvas_text_dialog_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.canvas_text_add_confirm, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = dialogBinding.editTextContent.text?.toString().orEmpty().trim()
                if (text.isEmpty()) {
                    dialogBinding.editTextContent.error = getString(R.string.canvas_text_input_hint)
                    return@setOnClickListener
                }
                val orientation = if (dialogBinding.radioVertical.isChecked) {
                    TextStickerOrientation.VERTICAL
                } else {
                    TextStickerOrientation.HORIZONTAL
                }
                val canvasWidthPx = binding.stickerGlView.width
                    .takeIf { it > 0 }
                    ?: binding.layoutCanvas.width.takeIf { it > 0 }
                    ?: resources.displayMetrics.widthPixels
                viewModel.addTextSticker(
                    text = text,
                    orientation = orientation,
                    textColor = selectedTextColor,
                    maxTotal = MAX_IMAGES,
                    canvasWidthPx = canvasWidthPx,
                )
                dialog.dismiss()
            }
        }
        dialog.show()
        dialogBinding.editTextContent.requestFocus()
    }

    private fun setupTextColorChips(
        dialogBinding: DialogCanvasTextStickerBinding,
        initialColor: Int,
        onColorSelected: (Int) -> Unit,
    ) {
        val strokeColor = getColor(R.color.outline_default)
        val strokeWidthPx = (1.5f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val swatchViews = mutableListOf<View>()
        TextStickerColorPalette.options.forEach { option ->
            val swatchBinding = ItemCanvasTextColorSwatchBinding.inflate(
                layoutInflater,
                dialogBinding.layoutTextColorSwatches,
                false,
            )
            val fillDrawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(option.color)
                setStroke(strokeWidthPx, strokeColor)
            }
            swatchBinding.viewColorFill.background = fillDrawable
            swatchBinding.textColorName.text = getString(option.labelRes)
            swatchBinding.root.contentDescription = getString(option.labelRes)
            val isSelected = option.color == initialColor
            swatchBinding.viewSelectionRing.isVisible = isSelected
            swatchBinding.textColorName.setTypeface(
                swatchBinding.textColorName.typeface,
                if (isSelected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL,
            )
            swatchBinding.root.setOnClickListener {
                onColorSelected(option.color)
                swatchViews.forEach { view ->
                    val ring = view.findViewById<View>(R.id.viewSelectionRing)
                    val label = view.findViewById<android.widget.TextView>(R.id.textColorName)
                    val selected = view.tag == option.color
                    ring.isVisible = selected
                    label.setTypeface(label.typeface, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                }
            }
            swatchBinding.root.tag = option.color
            swatchViews.add(swatchBinding.root)
            dialogBinding.layoutTextColorSwatches.addView(swatchBinding.root)
        }
    }

    private fun showExportDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.collage_export)
            .setMessage(R.string.collage_export_filter_prompt)
            .setPositiveButton(R.string.collage_export_save) { _, _ ->
                exportComposition(forFilter = false)
            }
            .setNeutralButton(R.string.collage_export_with_filter) { _, _ ->
                exportComposition(forFilter = true)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun renderState(state: com.lhh.imagenvideoprocessingapp.ui.sticker.StickerEditorUiState) {
        binding.progressLoading.isVisible = state.isLoading || state.isExporting
        binding.buttonSave.isEnabled = !state.isExporting && state.scene.stickers.isNotEmpty()
        binding.buttonAddImages.isEnabled = !state.isExporting && state.scene.stickers.size < MAX_IMAGES
        binding.buttonAddText.isEnabled = !state.isExporting && state.scene.stickers.size < MAX_IMAGES
        applyCanvasFrameBackground(state.scene.backgroundColor)
        binding.stickerGlView.setScene(state.scene)
        binding.stickerGlView.post { syncOverlay() }
    }

    private fun syncOverlay() {
        if (!::binding.isInitialized) return
        val canvasW = binding.stickerGlView.width.toFloat()
        val canvasH = binding.stickerGlView.height.toFloat()
        if (canvasW <= 0f || canvasH <= 0f) return
        val scene = binding.stickerGlView.currentScene
        val selected = scene.selectedId?.let { id -> scene.stickers.find { it.id == id } }
        if (BuildConfig.DEBUG && selected != null) {
            val (sw, sh) = StickerLayoutEngine.stickerSizePx(selected, canvasW, canvasH)
            Log.i(
                "CanvasDebug",
                "sync overlay=${canvasW.toInt()}x${canvasH.toInt()} " +
                    "bmp=${selected.bitmap.width}x${selected.bitmap.height} " +
                    "scale=${selected.transform.scale} size=${sw.toInt()}x${sh.toInt()}",
            )
        }
        binding.handleOverlay.updateSelection(selected, canvasW, canvasH)
    }

    private fun exportComposition(forFilter: Boolean) {
        binding.progressLoading.isVisible = true
        val longEdge = if (BuildConfig.DEBUG) {
            CanvasAspect.EXPORT_LONG_EDGE
        } else {
            CanvasAspect.EXPORT_LONG_EDGE_HD
        }
        val (outW, outH) = currentAspect.scaledExportSize(longEdge)
        binding.stickerGlView.requestCaptureExact(outW, outH) { bitmap ->
            lifecycleScope.launch {
                if (forFilter) {
                    exportForFilter(bitmap)
                } else {
                    exportUseCase.saveBitmap(bitmap, ExportImageFormat.PNG)
                        .onSuccess {
                            if (BuildConfig.DEBUG) {
                                Log.i("CanvasE2E", "export_success uri=$it")
                            }
                            Toast.makeText(this@CanvasEditorActivity, R.string.canvas_editor_saved, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .onFailure {
                            if (!bitmap.isRecycled) bitmap.recycle()
                            Toast.makeText(this@CanvasEditorActivity, R.string.sticker_export_failed, Toast.LENGTH_SHORT).show()
                        }
                }
                binding.progressLoading.isVisible = false
            }
        }
    }

    private suspend fun exportForFilter(bitmap: Bitmap) {
        runCatching {
            val cacheFile = File(cacheDir, "canvas_filter_${System.currentTimeMillis()}.jpg")
            cacheFile.outputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                    "JPEG 压缩失败"
                }
            }
            FilterSession.pendingUri = cacheFile.toUri()
        }.onSuccess {
            if (!bitmap.isRecycled) bitmap.recycle()
            startActivity(AppNavigator.filter(this))
            finish()
        }.onFailure {
            if (!bitmap.isRecycled) bitmap.recycle()
            Toast.makeText(this, R.string.sticker_export_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleEvent(event: StickerEditorEvent) {
        when (event) {
            is StickerEditorEvent.ShowMessage -> {
                Toast.makeText(this, event.message, Toast.LENGTH_SHORT).show()
            }
            is StickerEditorEvent.ExportSuccess -> Unit
        }
    }

    override fun onDestroy() {
        binding.stickerGlView.stickerListener = null
        binding.stickerGlView.releaseGlResources()
        super.onDestroy()
    }

    companion object {
        const val MAX_IMAGES = 9
        private const val DEFAULT_STICKER_SCALE_MULTIPLIER = 1.8f
        private const val EXTRA_URIS = "extra_uris"
        const val EXTRA_TEST_IMAGE_DIR = "test_image_dir"
        private val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

        fun createIntent(context: Context, uris: List<Uri> = emptyList()): Intent {
            return Intent(context, CanvasEditorActivity::class.java).apply {
                if (uris.isNotEmpty()) {
                    putParcelableArrayListExtra(EXTRA_URIS, ArrayList(uris))
                }
            }
        }
    }
}
