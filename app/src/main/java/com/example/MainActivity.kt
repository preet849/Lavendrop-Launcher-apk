package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.core.CrashRecoveryManager
import com.example.core.SystemLauncherHelper
import com.example.ui.LauncherScreen
import com.example.ui.LauncherViewModel
import com.example.ui.theme.LavendropTheme

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by viewModels {
        val app = application as LavendropApplication
        LauncherViewModel.Factory(
            installedAppsRepository = app.installedAppsRepository,
            preferencesRepository = app.preferencesRepository,
            launcherRepository = app.launcherRepository,
            iconCache = app.iconCache,
            initialSafeMode = CrashRecoveryManager.isSafeModeActive(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val defaultHomeLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                refreshSystemStatus()
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                refreshSystemStatus()
            }

            LavendropTheme {
                LauncherScreen(
                    viewModel = launcherViewModel,
                    onLaunchApp = { app ->
                        val launched = SystemLauncherHelper.launchApp(
                            context = this@MainActivity,
                            packageName = app.packageName,
                            className = app.className
                        )
                        if (!launched) {
                            Toast.makeText(
                                this@MainActivity,
                                getString(R.string.toast_launch_failed, app.label),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenAppInfo = { pkg ->
                        SystemLauncherHelper.openAppInfo(this@MainActivity, pkg)
                    },
                    onRequestDefaultHome = {
                        val intent = SystemLauncherHelper.createRequestDefaultHomeIntent(this@MainActivity)
                        runCatching { defaultHomeLauncher.launch(intent) }
                            .onFailure { SystemLauncherHelper.openHomeSettings(this@MainActivity) }
                    },
                    onOpenHomeSettings = {
                        SystemLauncherHelper.openHomeSettings(this@MainActivity)
                    },
                    onOpenOwnBatterySettings = {
                        SystemLauncherHelper.openAppInfo(this@MainActivity, packageName)
                    },
                    onClearSafeModeFlag = {
                        CrashRecoveryManager.clearSafeMode(applicationContext)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcherViewModel.onHomeButtonPressed()
        }
    }

    private fun refreshSystemStatus() {
        val isDefault = SystemLauncherHelper.isDefaultHomeApp(this)
        val refreshInfo = SystemLauncherHelper.readDisplayRefreshInfo(this)
        launcherViewModel.updateSystemStatus(
            isDefaultHome = isDefault,
            refreshInfo = refreshInfo
        )
    }
}
