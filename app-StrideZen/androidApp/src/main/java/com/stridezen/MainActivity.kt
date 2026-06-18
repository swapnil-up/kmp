package com.stridezen

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.stridezen.service.StrideZenForegroundService
import com.stridezen.ui.StrideZenApp
import com.stridezen.utils.ShareUtils
import com.stridezen.viewmodel.StrideZenViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: StrideZenViewModel by viewModels()
    private var currentTargetSpm = 180

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* permissions handled at request time */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRunPermissions()

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            StrideZenApp(
                uiState = uiState,
                showDebugOverlay = BuildConfig.DEBUG,
                onStartTriggered = { targetSpm ->
                    currentTargetSpm = targetSpm
                    viewModel.startRun(targetSpm)

                    val intent = Intent(this, StrideZenForegroundService::class.java).apply {
                        putExtra(StrideZenForegroundService.EXTRA_TARGET_CADENCE, targetSpm.toFloat())
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                },
                onPauseToggleRequested = {
                    val action = if (uiState.currentPhase == com.stridezen.presentation.SessionPhase.PAUSED)
                        StrideZenForegroundService.ACTION_RESUME
                    else
                        StrideZenForegroundService.ACTION_PAUSE
                    startService(Intent(this, StrideZenForegroundService::class.java).apply { this.action = action })
                },
                onStopRequested = {
                    viewModel.stopRun()
                    startService(Intent(this, StrideZenForegroundService::class.java).apply {
                        action = StrideZenForegroundService.ACTION_STOP
                    })
                },
                onExportGpxRequested = {
                    viewModel.gpxDataString()?.let { gpx ->
                        ShareUtils.shareGpxFile(this@MainActivity, gpx)
                    }
                },
                onDiscardRequested = {
                    viewModel.discardRun()
                }
            )
        }
    }

    private fun requestRunPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }
}
