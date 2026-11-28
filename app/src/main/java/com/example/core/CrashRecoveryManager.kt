package com.example.core

import android.content.Context

/**
 * Tracks rapid uncaught crashes using private SharedPreferences (no sensitive user data stored)
 * so Lavendrop can open in Safe Recovery mode instead of trapping the user in a launcher crash loop.
 */
object CrashRecoveryManager {
    private const val PREFS_NAME = "lavendrop_recovery_state"
    private const val KEY_LAST_CRASH_MS = "last_crash_ms"
    private const val KEY_CRASH_COUNT = "crash_count"
    private const val KEY_SAFE_MODE = "safe_mode_active"
    private const val CRASH_WINDOW_MS = 15_000L
    private const val CRASH_THRESHOLD = 2

    fun installHandler(applicationContext: Context) {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            recordCrash(applicationContext)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun recordCrash(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastCrash = prefs.getLong(KEY_LAST_CRASH_MS, 0L)
            val previousCount = prefs.getInt(KEY_CRASH_COUNT, 0)
            val newCount = if (now - lastCrash <= CRASH_WINDOW_MS) previousCount + 1 else 1
            prefs.edit()
                .putLong(KEY_LAST_CRASH_MS, now)
                .putInt(KEY_CRASH_COUNT, newCount)
                .putBoolean(KEY_SAFE_MODE, newCount >= CRASH_THRESHOLD)
                .commit()
        }
    }

    fun isSafeModeActive(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SAFE_MODE, false)
    }

    fun clearSafeMode(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SAFE_MODE, false)
            .putInt(KEY_CRASH_COUNT, 0)
            .apply()
    }
}
