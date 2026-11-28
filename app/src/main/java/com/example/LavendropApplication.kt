package com.example

import android.app.Application
import com.example.core.CrashRecoveryManager
import com.example.data.AppIconCache
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherRepository
import com.example.data.db.LavendropDatabase

class LavendropApplication : Application() {

    lateinit var database: LavendropDatabase
        private set

    lateinit var iconCache: AppIconCache
        private set

    lateinit var installedAppsRepository: InstalledAppsRepository
        private set

    lateinit var preferencesRepository: LauncherPreferencesRepository
        private set

    lateinit var launcherRepository: LauncherRepository
        private set

    override fun onCreate() {
        super.onCreate()
        CrashRecoveryManager.installHandler(applicationContext)

        database = LavendropDatabase.create(applicationContext)
        iconCache = AppIconCache(applicationContext)
        installedAppsRepository = InstalledAppsRepository(applicationContext, iconCache)
        preferencesRepository = LauncherPreferencesRepository(applicationContext)
        launcherRepository = LauncherRepository(database.homeItemDao())
    }
}
