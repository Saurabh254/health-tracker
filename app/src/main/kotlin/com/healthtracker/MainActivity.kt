package com.healthtracker

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.health.HealthConnectManager
import com.healthtracker.ui.HealthTrackerApp
import com.healthtracker.ui.HealthViewModel
import com.healthtracker.ui.theme.HealthTrackerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HealthViewModel by viewModels()
    private var selectedTab by mutableStateOf(TAB_SUMMARY)
    private var openDockRequested by mutableStateOf(false)

    private val healthConnectPermissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthConnectPermissionsResult(granted)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    private val aiModelPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importAiModel(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        selectedTab = resolveTab(intent)
        openDockRequested = intent?.getBooleanExtra(EXTRA_OPEN_DOCK, false) == true
        if (openDockRequested) {
            intent?.removeExtra(EXTRA_OPEN_DOCK)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.settings.themeMode) {
                SettingsEntity.THEME_LIGHT -> false
                SettingsEntity.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            HealthTrackerTheme(darkTheme = darkTheme) {
                HealthTrackerApp(
                    viewModel = viewModel,
                    selectedTab = selectedTab,
                    openDockInitially = openDockRequested,
                    onConsumeDockRequest = { openDockRequested = false },
                    onSelectTab = { selectedTab = it },
                    onPickAiModel = {
                        aiModelPickerLauncher.launch(arrayOf("*/*"))
                    },
                    onRequestHealthConnect = {
                        if (HealthConnectManager.isAvailable(this)) {
                            healthConnectPermissionLauncher.launch(HealthConnectManager.permissions)
                        } else {
                            viewModel.openHealthConnectSettings()
                        }
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        selectedTab = resolveTab(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_DOCK, false)) {
            openDockRequested = true
            intent.removeExtra(EXTRA_OPEN_DOCK)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppStarted()
    }

    override fun onStop() {
        viewModel.onAppStopped()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    private fun resolveTab(intent: Intent?): String {
        return when (intent?.getStringExtra(EXTRA_TAB)) {
            TAB_FOOD -> TAB_FOOD
            TAB_MEDS -> TAB_MEDS
            TAB_SLEEP -> TAB_SLEEP
            TAB_TASKS -> TAB_TASKS
            TAB_TRENDS -> TAB_TRENDS
            else -> TAB_SUMMARY
        }
    }

    companion object {
        const val EXTRA_TAB = "extra_tab"
        const val EXTRA_OPEN_DOCK = "extra_open_dock"
        const val TAB_SUMMARY = "summary"
        const val TAB_FOOD = "food"
        const val TAB_MEDS = "meds"
        const val TAB_SLEEP = "sleep"
        const val TAB_TASKS = "tasks"
        const val TAB_TRENDS = "trends"
    }
}
