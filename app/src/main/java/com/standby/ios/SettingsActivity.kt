package com.standby.ios

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import com.standby.ios.ui.settings.SettingsScreen
import com.standby.ios.ui.theme.StandByTheme
import com.standby.ios.viewmodel.StandByViewModel

class SettingsActivity : ComponentActivity() {

    private val viewModel: StandByViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)

        setContent {
            StandByTheme {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                    onRequestLocationPermission = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onRequestCalendarPermission = {
                        permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsState()
    }
}
