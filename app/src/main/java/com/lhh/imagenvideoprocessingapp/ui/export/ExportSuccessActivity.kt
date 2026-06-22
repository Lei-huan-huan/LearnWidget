package com.lhh.imagenvideoprocessingapp.ui.export

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.databinding.FragmentExportSuccessBinding

class ExportSuccessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = FragmentExportSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.buttonDone.setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_EXPORT_URI = "export_uri"

        fun newIntent(context: Context, exportUri: String): Intent =
            Intent(context, ExportSuccessActivity::class.java)
                .putExtra(EXTRA_EXPORT_URI, exportUri)
    }
}
