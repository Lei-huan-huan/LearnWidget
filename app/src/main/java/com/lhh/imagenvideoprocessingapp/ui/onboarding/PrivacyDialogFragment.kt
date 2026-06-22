package com.lhh.imagenvideoprocessingapp.ui.onboarding

import android.app.Dialog
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.lhh.imagenvideoprocessingapp.R
import com.lhh.imagenvideoprocessingapp.data.local.PrivacyPreferences
import com.lhh.imagenvideoprocessingapp.databinding.DialogPrivacyBinding

class PrivacyDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogPrivacyBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .setCancelable(false)
            .create()

        binding.buttonAgree.setOnClickListener {
            PrivacyPreferences(requireContext()).setPrivacyAccepted(true)
            dismiss()
        }
        binding.buttonDecline.setOnClickListener {
            requireActivity().finish()
        }
        return dialog
    }
}
