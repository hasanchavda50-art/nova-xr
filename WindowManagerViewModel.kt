package com.novaxr.os.core.window

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import com.novaxr.os.core.storage.StorageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class WindowManagerViewModel(application: Application) : AndroidViewModel(application) {

    val storage = StorageRepository(application)

    private val _mode = MutableStateFlow(OperatingMode.BOOT)
    val mode: StateFlow<OperatingMode> = _mode.asStateFlow()

    private val _windows = MutableStateFlow<List<WindowInstance>>(emptyList())
    val windows: StateFlow<List<WindowInstance>> = _windows.asStateFlow()

    private val _activeDesktop = MutableStateFlow(0)
    val activeDesktop: StateFlow<Int> = _activeDesktop.asStateFlow()

    private val _focusedWindowId = MutableStateFlow<String?>(null)
    val focusedWindowId: StateFlow<String?> = _focusedWindowId.asStateFlow()

    private val _vrSettings = MutableStateFlow(VrSettings())
    val vrSettings: StateFlow<VrSettings> = _vrSettings.asStateFlow()

    private val _systemSettings = MutableStateFlow(
        SystemSettingsState(
            geminiApiKey = storage.getApiKey("gemini_api_key"),
            stockApiKey = storage.getApiKey("stock_api_key")
        )
    )
    val systemSettings: StateFlow<SystemSettingsState> = _systemSettings.asStateFlow()

    private val _notifications = MutableStateFlow(
        listOf(
            NotificationItem("sys-1", "NOVA XR Ready", "Spatial OS initialized. Select Normal or VR Mode.", "Now"),
            NotificationItem("sys-2", "VR Box Tip", "For ₹200 VR Box headsets, use Virtual Environment unless your headset has a rear camera cutout.", "Now")
        )
    )
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _capabilities = MutableStateFlow(detectHardware(application))
    val capabilities: StateFlow<HardwareCapabilities> = _capabilities.asStateFlow()

    private var topZ = 10

    init {
        applyWorkspacePreset(WorkspacePreset.MULTI_SCREEN)
    }

    private fun detectHardware(context: Context): HardwareCapabilities {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val pm = context.packageManager
        return HardwareCapabilities(
            hasGyroscope = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null,
            hasAccelerometer = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null,
            hasRotationVector = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) != null ||
                sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null,
            hasRearCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
            hasMicrophone = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        )
    }

    fun setMode(newMode: OperatingMode) {
        _mode.value = newMode
    }

    fun switchDesktop(index: Int) {
        _activeDesktop.value = index.coerceIn(0, 2)
    }

    fun openApp(appType: AppType, desktopIndex: Int = _activeDesktop.value) {
        val maxRec = _systemSettings.value.graphicsQuality.maxWindowsRecommended
        val currentCount = _windows.value.count { !it.isMinimized }
        if (currentCount >= maxRec) {
            pushNotification(
                "Performance Advisory",
                "Open windows ($currentCount) reached ${_systemSettings.value.graphicsQuality.label} limit ($maxRec). Minimize unused windows for smoother FPS."
            )
        }

        // Allow multiple browser windows; focus existing for single-instance apps if already open on this desktop
        if (appType != AppType.BROWSER) {
            val existing = _windows.value.firstOrNull { it.appType == appType && it.desktopIndex == desktopIndex }
            if (existing != null) {
                _windows.value = _windows.value.map {
                    if (it.id == existing.id) it.copy(isMinimized = false, zIndex = ++topZ) else it
                }
                _focusedWindowId.value = existing.id
                return
            }
        }

        val count = _windows.value.size
        val offset = (count % 5) * 26f
        val (az, el) = defaultVrCoords(count)
        val win = WindowInstance(
            id = UUID.randomUUID().toString().take(8),
            appType = appType,
            xDp = 24f + offset,
            yDp = 56f + offset,
            zIndex = ++topZ,
            alpha = _systemSettings.value.globalWindowAlpha,
            desktopIndex = desktopIndex,
            vrAzimuthDeg = az,
            vrElevationDeg = el
        )
        _windows.value = _windows.value + win
        _focusedWindowId.value = win.id
    }

    private fun defaultVrCoords(index: Int): Pair<Float, Float> = when (index % 7) {
        0 -> 0f to 2f        // Center (e.g. YouTube)
        1 -> -36f to 0f      // Left (Browser)
        2 -> 36f to 0f       // Right (Music / Notes)
        3 -> 0f to -24f      // Bottom (Calculator)
        4 -> 0f to 26f       // Top (Weather / Clock)
        5 -> -72f to 0f      // Far Left
        else -> 72f to 0f    // Far Right
    }

    fun focusWindow(id: String) {
        _focusedWindowId.value = id
        _windows.value = _windows.value.map {
            if (it.id == id) it.copy(zIndex = ++topZ, isMinimized = false) else it
        }
    }

    fun closeWindow(id: String) {
        _windows.value = _windows.value.filterNot { it.id == id }
        if (_focusedWindowId.value == id) {
            _focusedWindowId.value = _windows.value.maxByOrNull { it.zIndex }?.id
        }
    }

    fun closeFocusedWindow() {
        _focusedWindowId.value?.let { closeWindow(it) }
    }

    fun moveWindow(id: String, dxDp: Float, dyDp: Float) {
        _windows.value = _windows.value.map {
            if (it.id == id && !it.isMaximized) {
                it.copy(
                    xDp = (it.xDp + dxDp).coerceIn(-120f, 1200f),
                    yDp = (it.yDp + dyDp).coerceIn(36f, 900f)
                )
            } else it
        }
    }

    fun resizeWindow(id: String, dwDp: Float, dhDp: Float) {
        _windows.value = _windows.value.map {
            if (it.id == id && !it.isMaximized) {
                it.copy(
                    widthDp = (it.widthDp + dwDp).coerceIn(220f, 960f),
                    heightDp = (it.heightDp + dhDp).coerceIn(180f, 760f)
                )
            } else it
        }
    }

    fun toggleMinimize(id: String) {
        _windows.value = _windows.value.map {
            if (it.id == id) it.copy(isMinimized = !it.isMinimized) else it
        }
    }

    fun toggleMaximize(id: String) {
        _windows.value = _windows.value.map {
            if (it.id == id) it.copy(isMaximized = !it.isMaximized, zIndex = ++topZ) else it
        }
    }

    fun setWindowAlpha(id: String, alpha: Float) {
        _windows.value = _windows.value.map {
            if (it.id == id) it.copy(alpha = alpha.coerceIn(0.35f, 1.0f)) else it
        }
    }

    fun updateVrWindowTransform(
        id: String,
        azimuthDelta: Float = 0f,
        elevationDelta: Float = 0f,
        distanceDelta: Float = 0f,
        scaleDelta: Float = 0f
    ) {
        _windows.value = _windows.value.map {
            if (it.id == id) {
                it.copy(
                    vrAzimuthDeg = ((it.vrAzimuthDeg + azimuthDelta + 540f) % 360f) - 180f,
                    vrElevationDeg = (it.vrElevationDeg + elevationDelta).coerceIn(-55f, 55f),
                    vrDistanceMeters = (it.vrDistanceMeters + distanceDelta).coerceIn(1.2f, 4.5f),
                    vrScale = (it.vrScale + scaleDelta).coerceIn(0.6f, 1.8f)
                )
            } else it
        }
    }

    fun snapWindow(id: String, snap: SnapPosition, screenWidthDp: Float, screenHeightDp: Float) {
        val safeW = (screenWidthDp - 24f).coerceAtLeast(300f)
        val safeH = (screenHeightDp - 130f).coerceAtLeast(260f)
        _windows.value = _windows.value.map {
            if (it.id != id) it else when (snap) {
                SnapPosition.LEFT -> it.copy(xDp = 12f, yDp = 48f, widthDp = safeW / 2f - 4f, heightDp = safeH, isMaximized = false)
                SnapPosition.RIGHT -> it.copy(xDp = safeW / 2f + 16f, yDp = 48f, widthDp = safeW / 2f - 4f, heightDp = safeH, isMaximized = false)
                SnapPosition.CENTER -> it.copy(xDp = (safeW - it.widthDp) / 2f + 12f, yDp = 56f, isMaximized = false)
                SnapPosition.TOP_LEFT -> it.copy(xDp = 12f, yDp = 48f, widthDp = safeW / 2f - 4f, heightDp = safeH / 2f - 4f, isMaximized = false)
                SnapPosition.TOP_RIGHT -> it.copy(xDp = safeW / 2f + 16f, yDp = 48f, widthDp = safeW / 2f - 4f, heightDp = safeH / 2f - 4f, isMaximized = false)
            }
        }
    }

    fun applyWorkspacePreset(preset: WorkspacePreset) {
        topZ = 10
        val desktop = _activeDesktop.value
        val newWins = when (preset) {
            WorkspacePreset.CINEMA -> listOf(
                WindowInstance("w1", AppType.YOUTUBE, xDp = 40f, yDp = 54f, widthDp = 420f, heightDp = 310f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 2f, vrDistanceMeters = 2.0f, vrScale = 1.25f),
                WindowInstance("w2", AppType.CLOCK, xDp = 480f, yDp = 54f, widthDp = 280f, heightDp = 240f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 28f, vrDistanceMeters = 2.4f, vrScale = 0.85f)
            )
            WorkspacePreset.PRODUCTIVITY -> listOf(
                WindowInstance("w1", AppType.BROWSER, xDp = 20f, yDp = 54f, widthDp = 360f, heightDp = 310f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = -34f, vrElevationDeg = 0f),
                WindowInstance("w2", AppType.NOTES, xDp = 400f, yDp = 54f, widthDp = 310f, heightDp = 290f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 2f),
                WindowInstance("w3", AppType.AI_ASSISTANT, xDp = 180f, yDp = 380f, widthDp = 340f, heightDp = 300f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 34f, vrElevationDeg = 0f)
            )
            WorkspacePreset.MULTI_SCREEN -> listOf(
                WindowInstance("w1", AppType.YOUTUBE, xDp = 20f, yDp = 52f, widthDp = 350f, heightDp = 270f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 4f),
                WindowInstance("w2", AppType.BROWSER, xDp = 385f, yDp = 52f, widthDp = 350f, heightDp = 280f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = -38f, vrElevationDeg = 0f),
                WindowInstance("w3", AppType.MUSIC, xDp = 40f, yDp = 340f, widthDp = 300f, heightDp = 250f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 38f, vrElevationDeg = 0f),
                WindowInstance("w4", AppType.CALCULATOR, xDp = 360f, yDp = 340f, widthDp = 260f, heightDp = 310f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = -25f)
            )
            WorkspacePreset.GAMING -> listOf(
                WindowInstance("w1", AppType.THREE_D_VIEWER, xDp = 30f, yDp = 54f, widthDp = 390f, heightDp = 330f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 0f, vrScale = 1.15f),
                WindowInstance("w2", AppType.CLOCK, xDp = 440f, yDp = 54f, widthDp = 280f, heightDp = 240f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 36f, vrElevationDeg = 12f)
            )
            WorkspacePreset.MINIMAL -> listOf(
                WindowInstance("w1", AppType.BROWSER, xDp = 40f, yDp = 64f, widthDp = 360f, heightDp = 310f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 0f)
            )
            WorkspacePreset.IMMERSIVE -> listOf(
                WindowInstance("w1", AppType.DRAWING_STUDIO, xDp = 24f, yDp = 54f, widthDp = 390f, heightDp = 330f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 0f, vrElevationDeg = 0f),
                WindowInstance("w2", AppType.WEATHER, xDp = 430f, yDp = 54f, widthDp = 300f, heightDp = 250f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = -40f, vrElevationDeg = 14f),
                WindowInstance("w3", AppType.WORLD_CLOCK, xDp = 430f, yDp = 320f, widthDp = 300f, heightDp = 250f, zIndex = ++topZ, desktopIndex = desktop, vrAzimuthDeg = 40f, vrElevationDeg = 14f)
            )
        }
        val otherDesktops = _windows.value.filter { it.desktopIndex != desktop }
        _windows.value = otherDesktops + newWins
        _focusedWindowId.value = newWins.firstOrNull()?.id
    }

    fun updateVrSettings(transform: (VrSettings) -> VrSettings) {
        _vrSettings.value = transform(_vrSettings.value)
    }

    fun updateSystemSettings(transform: (SystemSettingsState) -> SystemSettingsState) {
        _systemSettings.value = transform(_systemSettings.value)
    }

    fun saveApiKeys(geminiKey: String, stockKey: String) {
        storage.saveApiKey("gemini_api_key", geminiKey)
        storage.saveApiKey("stock_api_key", stockKey)
        updateSystemSettings { it.copy(geminiApiKey = geminiKey.trim(), stockApiKey = stockKey.trim()) }
    }

    fun pushNotification(title: String, message: String) {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val item = NotificationItem(UUID.randomUUID().toString().take(6), title, message, time)
        _notifications.value = (listOf(item) + _notifications.value).take(20)
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    /**
     * Executes natural-language workspace & navigation commands from Voice or AI Assistant.
     * Returns a human-readable confirmation if a command matched, or null if it should go to general AI chat.
     */
    fun executeVoiceOrAiCommand(rawCommand: String): String? {
        val cmd = rawCommand.trim().lowercase(Locale.getDefault())
        return when {
            cmd.contains("switch to vr") || cmd.contains("enter vr") || cmd.contains("vr mode") -> {
                setMode(OperatingMode.VR)
                "Switching to VR Mode."
            }
            cmd.contains("normal mode") || cmd.contains("exit vr") || cmd.contains("return to normal") -> {
                setMode(OperatingMode.NORMAL)
                "Returning to Normal Spatial Desktop."
            }
            cmd.contains("close current") || cmd.contains("close window") -> {
                closeFocusedWindow()
                "Closed the active window."
            }
            cmd.contains("move window left") -> {
                _focusedWindowId.value?.let {
                    moveWindow(it, -80f, 0f)
                    updateVrWindowTransform(it, azimuthDelta = -18f)
                }
                "Moved active window left."
            }
            cmd.contains("move window right") -> {
                _focusedWindowId.value?.let {
                    moveWindow(it, 80f, 0f)
                    updateVrWindowTransform(it, azimuthDelta = 18f)
                }
                "Moved active window right."
            }
            cmd.contains("open youtube") -> { openApp(AppType.YOUTUBE); "Opened YouTube." }
            cmd.contains("open browser") -> { openApp(AppType.BROWSER); "Opened Web Browser." }
            cmd.contains("open music") -> { openApp(AppType.MUSIC); "Opened Music Player." }
            cmd.contains("open notes") -> { openApp(AppType.NOTES); "Opened Notes." }
            cmd.contains("open calculator") -> { openApp(AppType.CALCULATOR); "Opened Calculator." }
            cmd.contains("open weather") -> { openApp(AppType.WEATHER); "Opened Weather." }
            cmd.contains("open stock") -> { openApp(AppType.STOCKS); "Opened Stock Market Dashboard." }
            cmd.contains("open 3d") || cmd.contains("open drawing") -> { openApp(AppType.DRAWING_STUDIO); "Opened 3D Drawing Studio." }
            cmd.contains("open settings") -> { openApp(AppType.SETTINGS); "Opened System Settings." }
            cmd.contains("open clock") -> { openApp(AppType.CLOCK); "Opened Clock." }
            cmd.contains("open calendar") -> { openApp(AppType.CALENDAR); "Opened Calendar." }
            cmd.contains("open files") -> { openApp(AppType.FILE_MANAGER); "Opened File Manager." }
            else -> null
        }
    }
}
