package com.lhh.imagenvideoprocessingapp.ui.sticker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lhh.imagenvideoprocessingapp.R

class StickerEditorActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_host)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, StickerEditorFragment())
                .commit()
        }
    }
}
