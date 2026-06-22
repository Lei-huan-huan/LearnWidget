package com.lhh.imagenvideoprocessingapp.ui.filter

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lhh.imagenvideoprocessingapp.R

class FilterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_host)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, FilterFragment())
                .commit()
        }
    }

    companion object {
        fun newIntent(context: Context): Intent =
            Intent(context, FilterActivity::class.java)
    }
}
