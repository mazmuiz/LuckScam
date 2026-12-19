package com.fgcam.app

import com.fgcam.app.ui.components.BrandedLoader

import kotlinx.coroutines.delay

import androidx.compose.runtime.Composable

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.runtime.setValue

import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.remember

import androidx.compose.runtime.DisposableEffect

import android.os.Bundle
import android.os.Trace
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.fgcam.app.camera.ThermalMonitor
import com.fgcam.app.ui.screen.CameraScreen
import com.fgcam.app.ui.theme.FgCamBackground
import com.fgcam.app.ui.theme.FgCamTheme
import com.fgcam.app.util.PermissionUtils
import com.fgcam.app.ui.viewmodel.CameraViewModel
import com.fgcam.app.ui.viewmodel.PresetViewModel
import com.fgcam.app.ui.viewmodel.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var thermalMonitor: ThermalMonitor

    private var onPermissionsResult: ((Boolean) -> Unit)? = null

    /** Diisi oleh layar kamera saat tampil; null berarti tombol volume tidak dipakai. */
    private var volumeShutter: (() -> Unit)? = null

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        val isVolume = keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN
        val action = volumeShutter
        if (isVolume && action != null && event?.repeatCount == 0) {
            action()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        onPermissionsResult?.invoke(allGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Trace.beginSection("MainActivity.onCreate")
        super.onCreate(savedInstanceState)

        thermalMonitor.startMonitoring()

        setContent {
            FgCamTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = FgCamBackground
                ) {
                    var report by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(Unit) { report = CrashLogger.takePendingReport(this@MainActivity) }
                    report?.let { text -> CrashReportDialog(text = text, onDismiss = { report = null }) }
                    var ready by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(1200L)
                        ready = true
                    }
                    if (ready) {
                        SafeHost { AppContent() }
                    } else {
                        BrandedLoader(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        Trace.endSection()
    }

    @Composable
    private fun AppContent() {
        val cameraViewModel: CameraViewModel = hiltViewModel()
        val settingsViewModel: SettingsViewModel = hiltViewModel()
        val presetViewModel: PresetViewModel = hiltViewModel()
        val hasPermissions by cameraViewModel.hasPermissions.collectAsState()
        DisposableEffect(cameraViewModel) {
            volumeShutter = { cameraViewModel.triggerShutter() }
            onDispose { volumeShutter = null }
        }

        CameraScreen(
            cameraViewModel = cameraViewModel,
            settingsViewModel = settingsViewModel,
            presetViewModel = presetViewModel,
            hasPermissions = hasPermissions,
            onRequestPermissions = {
                requestCameraPermissions { granted ->
                    cameraViewModel.setPermissionsGranted(granted)
                }
            }
        )
    }

    override fun onResume() {
        super.onResume()
        // Permission state is refreshed by CameraScreen through the activity
        // permission callback. Avoid constructing a Hilt ViewModel with the
        // default Activity ViewModelProvider factory here.
    }

    override fun onDestroy() {
        thermalMonitor.stopMonitoring()
        super.onDestroy()
    }

    private fun requestCameraPermissions(callback: (Boolean) -> Unit) {
        onPermissionsResult = callback
        val needed = PermissionUtils.missingPermissions(this)
        if (needed.isEmpty()) {
            callback(true)
        } else {
            permissionLauncher.launch(needed)
        }
    }
}
