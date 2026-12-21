package com.personal.biovault

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.personal.biovault.data.db.BioVaultDatabase
import com.personal.biovault.data.prefs.AppPreferences
import com.personal.biovault.data.repository.PersonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BioVaultApp : Application() {

    val database: BioVaultDatabase by lazy { BioVaultDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val repository: PersonRepository by lazy { PersonRepository(database.personDao(), this) }

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    @Volatile
    private var suppressNextLock: Boolean = false

    @Volatile
    private var wasInBackground: Boolean = false

    private val appLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            wasInBackground = true
        }

        override fun onStart(owner: LifecycleOwner) {
            if (wasInBackground) {
                wasInBackground = false
                if (suppressNextLock) {
                    suppressNextLock = false
                } else if (preferences.isAppLockEnabled.value) {
                    _isLocked.value = true
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        _isLocked.value = preferences.isAppLockEnabled.value
        ProcessLifecycleOwner.get().lifecycle.addObserver(appLifecycleObserver)
    }

    fun unlock() {
        _isLocked.value = false
        suppressNextLock = false
    }

    fun lockNow() {
        _isLocked.value = true
    }

    fun suppressNextBackgroundLock() {
        suppressNextLock = true
    }

    fun onActivityResumed() {
        // If returning quickly before ProcessLifecycleOwner fired onStop, clear any unused suppression.
        suppressNextLock = false
    }

    private fun installCrashLogger() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val crashFile = File(filesDir, "crash_log.txt")
                crashFile.writeText("[$timestamp] Thread: ${thread.name}\n$sw\n")
            } catch (_: Exception) {
                // Ignore logging errors inside crash handler.
            } finally {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
