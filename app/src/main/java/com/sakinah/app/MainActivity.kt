package com.sakinah.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.sakinah.app.ui.SakinahApp
import com.sakinah.app.ui.SakinahViewModel
import com.sakinah.app.ui.theme.SakinahTheme
import com.sakinah.app.widget.SakinahWidgetUpdater

class MainActivity : ComponentActivity() {

    private val viewModel: SakinahViewModel by viewModels()
    private var widgetDestination by mutableStateOf<String?>(null)
    private var widgetDestTrigger by mutableIntStateOf(0)
    private var permissionRefreshTrigger by mutableIntStateOf(0)
    private var pendingAutoLocationEnable = false
    private var pendingMasterNotificationsEnable = false
    private var pendingPersistentNotificationEnable = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionRefreshTrigger += 1
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val enableAuto = pendingAutoLocationEnable
        pendingAutoLocationEnable = false
        if (granted) {
            if (enableAuto) {
                viewModel.setAutoLocationEnabled(true)
            } else {
                viewModel.detectCurrentLocation()
            }
        } else {
            if (enableAuto || viewModel.uiState.value.settings.autoLocationEnabled) {
                viewModel.setAutoLocationEnabled(false)
            }
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshTrigger += 1
        val enableMaster = pendingMasterNotificationsEnable
        val enablePersistent = pendingPersistentNotificationEnable
        pendingMasterNotificationsEnable = false
        pendingPersistentNotificationEnable = false

        if (granted) {
            if (enableMaster) {
                viewModel.setNotificationsEnabled(true)
            }
            if (enablePersistent) {
                viewModel.setPersistentNotificationEnabled(true)
            } else if (viewModel.uiState.value.settings.persistentNotificationEnabled) {
                com.sakinah.app.data.notification.PersistentPrayerService.sync(this, true)
            }
        } else {
            if (enableMaster || viewModel.uiState.value.settings.notificationsEnabled) {
                viewModel.setNotificationsEnabled(false)
            }
            if (enablePersistent || viewModel.uiState.value.settings.persistentNotificationEnabled) {
                viewModel.setPersistentNotificationEnabled(false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full edge-to-edge transparent bars so the living sky extends behind status & nav bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        if (hasLocationPermission()) {
            viewModel.detectCurrentLocation(silent = true)
        }

        handleWidgetIntent(intent)

        setContent {
            SakinahTheme {
                SakinahApp(
                    viewModel = viewModel,
                    onRequestLocationPermission = ::requestLocationOrDetect,
                    onRequestAutoLocationEnable = ::requestAutoLocationEnable,
                    onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
                    onRequestMasterNotificationsEnable = ::requestMasterNotificationsEnable,
                    onRequestPersistentNotificationEnable = ::requestPersistentNotificationEnable,
                    permissionRefreshTrigger = permissionRefreshTrigger,
                    widgetDestination = widgetDestination,
                    widgetDestinationTrigger = widgetDestTrigger
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionRefreshTrigger += 1
        viewModel.syncPersistentNotificationDefault()
        reconcilePermissionGatedSettings()
    }

    private fun reconcilePermissionGatedSettings() {
        val state = viewModel.uiState.value
        if (!state.settingsLoaded || !state.settings.onboardingCompleted) return
        val settings = state.settings
        if (settings.autoLocationEnabled && !hasLocationPermission()) {
            viewModel.setAutoLocationEnabled(false)
        }
        val hasNotifPerm = com.sakinah.app.data.notification.PersistentPrayerService.hasNotificationPermission(this)
        if (!hasNotifPerm) {
            if (settings.persistentNotificationEnabled) {
                viewModel.setPersistentNotificationEnabled(false)
            }
            if (settings.notificationsEnabled) {
                viewModel.setNotificationsEnabled(false)
            }
        }
        val nm = getSystemService(NOTIFICATION_SERVICE) as? android.app.NotificationManager
        val hasDndPolicy = nm?.isNotificationPolicyAccessGranted == true
        if (settings.alarmPreferences.silentDuringPrayerEnabled && !hasDndPolicy) {
            viewModel.updateAlarmPreferences { it.copy(silentDuringPrayerEnabled = false) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(SakinahWidgetUpdater.EXTRA_WIDGET_DESTINATION) ?: return
        widgetDestination = dest
        widgetDestTrigger += 1
        intent.removeExtra(SakinahWidgetUpdater.EXTRA_WIDGET_DESTINATION)
    }

    private fun hasLocationPermission(): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    private fun requestLocationOrDetect() {
        if (hasLocationPermission()) {
            viewModel.detectCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun requestAutoLocationEnable() {
        if (hasLocationPermission()) {
            viewModel.setAutoLocationEnabled(true)
        } else {
            pendingAutoLocationEnable = true
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun requestMasterNotificationsEnable() {
        if (com.sakinah.app.data.notification.PersistentPrayerService.hasNotificationPermission(this)) {
            viewModel.setNotificationsEnabled(true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingMasterNotificationsEnable = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestPersistentNotificationEnable() {
        if (com.sakinah.app.data.notification.PersistentPrayerService.hasNotificationPermission(this)) {
            viewModel.setPersistentNotificationEnabled(true)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingPersistentNotificationEnable = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
