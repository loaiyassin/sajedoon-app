package com.sajedoon.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sajedoon.app.R
import com.sajedoon.app.databinding.ActivityBackgroundPreviewBinding

class BackgroundPreviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val binding = ActivityBackgroundPreviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val controller = WindowInsetsControllerCompat(window, binding.root)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        val resId = intent.getIntExtra(EXTRA_BG_RES, R.drawable.bg_mosque_1)
        binding.ivPreviewImage.setImageResource(resId)
        binding.root.setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_BG_RES = "extra_bg_res"
    }
}
