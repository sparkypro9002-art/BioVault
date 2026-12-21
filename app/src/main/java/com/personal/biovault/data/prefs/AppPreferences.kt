package com.personal.biovault.data.prefs

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists lightweight privacy settings in private SharedPreferences.
 */
class AppPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _isAppLockEnabled = MutableStateFlow(readAppLockEnabled())
    val isAppLockEnabled: StateFlow<Boolean> = _isAppLockEnabled.asStateFlow()

    private fun readAppLockEnabled(): Boolean {
        return try {
            prefs.getBoolean(KEY_APP_LOCK_ENABLED, true)
        } catch (_: Exception) {
            true
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        try {
            prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
            _isAppLockEnabled.value = enabled
        } catch (_: Exception) {
            // Keep existing preference state if SharedPreferences write fails.
        }
    }

    companion object {
        private const val PREFS_NAME = "biovault_prefs"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    }
}
