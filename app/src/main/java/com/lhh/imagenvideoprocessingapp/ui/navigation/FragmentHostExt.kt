package com.lhh.imagenvideoprocessingapp.ui.navigation

import androidx.fragment.app.Fragment
import com.google.android.material.appbar.MaterialToolbar
import com.lhh.imagenvideoprocessingapp.R

fun Fragment.setupHostToolbar(toolbar: MaterialToolbar) {
    toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
    toolbar.setNavigationOnClickListener {
        requireActivity().onBackPressedDispatcher.onBackPressed()
    }
}
