package com.novaxr.os

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.novaxr.os.core.window.OperatingMode
import com.novaxr.os.core.window.WindowManagerViewModel
import com.novaxr.os.ui.boot.BootSplashScreen
import com.novaxr.os.ui.boot.ModeSelectionScreen
import com.novaxr.os.ui.normal.NormalDesktopScreen
import com.novaxr.os.ui.theme.NovaXRTheme
import com.novaxr.os.ui.vr.VrModeScreen
import com.novaxr.os.vr.VrSensorTracker

class MainActivity : ComponentActivity() {

    private val viewModel: WindowManagerViewModel by viewModels()
    private lateinit var sensorTracker: VrSensorTracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorTracker = VrSensorTracker(this)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            NovaXRTheme {
                val mode by viewModel.mode.collectAsState()
                val capabilities by viewModel.capabilities.collectAsState()

                when (mode) {
                    OperatingMode.BOOT -> BootSplashScreen(
                        onFinished = { viewModel.setMode(OperatingMode.MODE_SELECT) }
                    )
                    OperatingMode.MODE_SELECT -> ModeSelectionScreen(
                        capabilities = capabilities,
                        onSelectMode = { selected -> viewModel.setMode(selected) }
                    )
                    OperatingMode.NORMAL -> NormalDesktopScreen(viewModel = viewModel)
                    OperatingMode.VR -> VrModeScreen(viewModel = viewModel, sensorTracker = sensorTracker)
                }
            }
        }
    }
}
