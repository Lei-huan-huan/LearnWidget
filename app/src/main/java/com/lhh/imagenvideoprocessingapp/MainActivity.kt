package com.lhh.imagenvideoprocessingapp

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lhh.imagenvideoprocessingapp.data.local.PrivacyPreferences
import com.lhh.imagenvideoprocessingapp.databinding.ActivityMainBinding
import com.lhh.imagenvideoprocessingapp.databinding.ItemFeatureEntryBinding
import com.lhh.imagenvideoprocessingapp.testsupport.TestLaunchHelper
import com.lhh.imagenvideoprocessingapp.ui.navigation.AppNavigator
import com.lhh.imagenvideoprocessingapp.ui.onboarding.PrivacyDialogFragment

/**
 * 应用主入口：功能仪表盘，直达拼图 / 滤镜 / 相机三大模块。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupFeatureCards()

        if (savedInstanceState == null) {
            TestLaunchHelper.handle(this, intent)
            if (!PrivacyPreferences(this).isPrivacyAccepted()) {
                PrivacyDialogFragment().show(supportFragmentManager, TAG_PRIVACY)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        TestLaunchHelper.handle(this, intent)
    }

    /** 绑定三大功能入口卡片。 */
    private fun setupFeatureCards() {
        bindFeatureCard(
            binding.cardCollage,
            R.drawable.bg_feature_collage,
            R.drawable.ic_feature_collage,
            R.string.main_feature_collage_title,
            R.string.main_feature_collage_desc,
        ) { startActivity(AppNavigator.collage(this)) }

        bindFeatureCard(
            binding.cardFilter,
            R.drawable.bg_feature_filter,
            R.drawable.ic_nav_filter,
            R.string.main_feature_filter_title,
            R.string.main_feature_filter_desc,
        ) { startActivity(AppNavigator.filter(this)) }

        bindFeatureCard(
            binding.cardCamera,
            R.drawable.bg_feature_camera,
            R.drawable.ic_feature_camera,
            R.string.main_feature_camera_title,
            R.string.main_feature_camera_desc,
        ) { startActivity(AppNavigator.camera(this)) }
    }

    private fun bindFeatureCard(
        card: ItemFeatureEntryBinding,
        iconBackgroundRes: Int,
        iconRes: Int,
        titleRes: Int,
        subtitleRes: Int,
        onClick: () -> Unit,
    ) {
        card.iconContainer.setBackgroundResource(iconBackgroundRes)
        card.imageIcon.setImageResource(iconRes)
        card.textTitle.setText(titleRes)
        card.textSubtitle.setText(subtitleRes)
        card.root.setOnClickListener { onClick() }
    }

    companion object {
        private const val TAG_PRIVACY = "privacy"
    }
}
