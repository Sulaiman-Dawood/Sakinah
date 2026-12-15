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

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionRefreshTrigger += 1
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectCurrentLocation()
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshTrigger += 1
        if (granted && viewModel.uiState.value.settings.persistentNotificationEnabled) {
            com.sakinah.app.data.notification.PersistentPrayerService.sync(this, true)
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
                    onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded,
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
