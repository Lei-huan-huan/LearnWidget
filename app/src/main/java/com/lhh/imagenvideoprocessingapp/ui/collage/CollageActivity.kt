package com.lhh.imagenvideoprocessingapp.ui.collage

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lhh.imagenvideoprocessingapp.R

/** 模板拼图 + 自由画布入口，内部由 [CollageFragment] 承载。 */
class CollageActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_collage)
    }

    companion object {
        fun newIntent(context: Context): Intent =
            Intent(context, CollageActivity::class.java)
    }
}
