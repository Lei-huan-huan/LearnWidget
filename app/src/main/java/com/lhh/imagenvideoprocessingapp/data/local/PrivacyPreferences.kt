package com.lhh.imagenvideoprocessingapp.data.local

import android.content.Context

class PrivacyPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPrivacyAccepted(): Boolean = prefs.getBoolean(KEY_PRIVACY_ACCEPTED, false)

    fun setPrivacyAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_ACCEPTED, accepted).apply()
    }

    companion object {
        private const val PREFS_NAME = "app_preferences"
        private const val KEY_PRIVACY_ACCEPTED = "privacy_accepted"
    }
}
