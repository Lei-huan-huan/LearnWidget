package com.lhh.imagenvideoprocessingapp.debug

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.lhh.imagenvideoprocessingapp.BuildConfig
import com.lhh.imagenvideoprocessingapp.core.session.CollageSession
import com.lhh.imagenvideoprocessingapp.data.local.PrivacyPreferences
import com.lhh.imagenvideoprocessingapp.ui.collage.CollageActivity
import java.io.File

/**
 * Debug / Appium 自动化入口：跳过隐私弹窗并直达拼图页。
 * 仅在 [BuildConfig.DEBUG] 下生效。
 */
object TestLaunchHelper {

    const val EXTRA_SKIP_PRIVACY = "skip_privacy"
    const val EXTRA_AUTO_NAV = "auto_nav"
    const val EXTRA_TEST_IMAGE_DIR = "test_image_dir"

    const val NAV_COLLAGE = "collage"

    fun handle(context: Context, intent: Intent?) {
        if (!BuildConfig.DEBUG) return

        if (readBooleanExtra(intent, EXTRA_SKIP_PRIVACY)) {
            PrivacyPreferences(context).setPrivacyAccepted(true)
        }

        when (intent?.getStringExtra(EXTRA_AUTO_NAV)) {
            NAV_COLLAGE -> navigateToCollage(context, intent)
        }
    }

    private fun navigateToCollage(context: Context, intent: Intent) {
        val uris = loadTestImageUris(context, intent)
        if (uris.isEmpty()) return
        CollageSession.pendingUris = uris
        context.startActivity(CollageActivity.newIntent(context))
    }

    private fun loadTestImageUris(context: Context, intent: Intent): List<Uri> {
        val bundled = copyBundledTestAssets(context)
        if (bundled.isNotEmpty()) return bundled

        intent.getStringExtra(EXTRA_TEST_IMAGE_DIR)?.let { dirPath ->
            val dir = File(dirPath)
            if (dir.isDirectory) {
                val fromSdcard = dir.listFiles()
                    ?.filter { file ->
                        file.isFile && file.extension.lowercase() in SUPPORTED_EXTENSIONS
                    }
                    ?.sortedBy { it.name }
                    ?.map { it.toUri() }
                    .orEmpty()
                if (fromSdcard.isNotEmpty()) return fromSdcard
            }
        }
        return copyBundledTestAssets(context)
    }

    private fun copyBundledTestAssets(context: Context): List<Uri> {
        val names = context.assets.list(BUNDLED_ASSET_DIR) ?: return emptyList()
        val cacheDir = File(context.cacheDir, BUNDLED_ASSET_DIR).apply { mkdirs() }
        return names
            .filter { name -> name.substringAfterLast('.', "").lowercase() in SUPPORTED_EXTENSIONS }
            .sorted()
            .mapNotNull { name ->
                val outFile = File(cacheDir, name)
                if (!outFile.exists()) {
                    runCatching {
                        context.assets.open("$BUNDLED_ASSET_DIR/$name").use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                    }.onFailure { return@mapNotNull null }
                }
                outFile.toUri()
            }
    }

    private val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    private const val BUNDLED_ASSET_DIR = "test_collage"

    private fun readBooleanExtra(intent: Intent?, key: String): Boolean {
        if (intent == null) return false
        if (intent.getBooleanExtra(key, false)) return true
        return intent.getStringExtra(key)?.equals("true", ignoreCase = true) == true
    }
}
