package com.novaxr.os.ui.vr

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.novaxr.os.apps.BuiltInAppContent
import com.novaxr.os.core.camera.CameraPassthroughView
import com.novaxr.os.core.window.*
import com.novaxr.os.ui.theme.NovaColors
import com.novaxr.os.vr.HeadOrientation
import com.novaxr.os.vr.VrSensorTracker
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VrModeScreen(
    viewModel: WindowManagerViewModel,
    sensorTracker: VrSensorTracker
) {
    val context = LocalContext.current
    val windows by viewModel.windows.collectAsState()
    val activeDesktop by viewModel.activeDesktop.collectAsState()
    val vrSettings by viewModel.vrSettings.collectAsState()
    val sys by viewModel.systemSettings.collectAsState()
    val orientation by sensorTracker.orientation.collectAsState()

    var gazedWindowId by remember { mutableStateOf<String?>(null) }
    var dwellProgress by remember { mutableStateOf(0f) }
    var showVrMenu by remember { mutableStateOf(false) }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.updateSystemSettings { it.copy(cameraPermissionGranted = granted, cameraActive = granted) }
        if (granted) viewModel.updateVrSettings { it.copy(cameraPassthroughEnabled = true) }
    }

    LaunchedEffect(vrSettings.headTrackingEnabled, vrSettings.headSensitivity, vrSettings.motionSmoothing) {
        sensorTracker.sensitivity = vrSettings.headSensitivity
        sensorTracker.smoothingFactor = vrSettings.motionSmoothing
        if (vrSettings.headTrackingEnabled) sensorTracker.start() else sensorTracker.stop()
    }

    DisposableEffect(Unit) {
        onDispose { sensorTracker.stop() }
    }

    val visibleWindows = windows.filter { it.desktopIndex == activeDesktop && !it.isMinimized }

    // Gaze dwell selection loop
    LaunchedEffect(orientation, visibleWindows, vrSettings.gazeDwellSeconds) {
        val target = visibleWindows.firstOrNull { w ->
            val dyaw = abs(wrapAngle(w.vrAzimuthDeg - orientation.yawDeg))
            val dpitch = abs(w.vrElevationDeg - orientation.pitchDeg)
            dyaw < 16f && dpitch < 14f
        }
        if (target == null) {
            gazedWindowId = null
            dwellProgress = 0f
        } else {
            if (gazedWindowId != target.id) {
                gazedWindowId = target.id
                dwellProgress = 0f
            } else {
                delay(50)
                val step = 0.05f / vrSettings.gazeDwellSeconds.coerceAtLeast(0.4f)
                val next = (dwellProgress + step).coerceAtMost(1f)
                dwellProgress = next
                if (next >= 1f) {
                    viewModel.focusWindow(target.id)
                    dwellProgress = 0f
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Optional Camera Passthrough Layer (VR Experience 2: Camera Passthrough MR)
        if (vrSettings.cameraPassthroughEnabled && sys.cameraPermissionGranted) {
            CameraPassthroughView(
                modifier = Modifier.fillMaxSize(),
                resolutionLabel = vrSettings.cameraResolutionLabel,
                onCameraBound = { active, _ -> viewModel.updateSystemSettings { it.copy(cameraActive = active) } }
            )
        }

        // Side-by-Side Stereoscopic Split-Screen (Left Eye | Right Eye)
        Row(modifier = Modifier.fillMaxSize()) {
            VrEyeViewport(
                isLeftEye = true,
                windows = visibleWindows,
                orientation = orientation,
                vrSettings = vrSettings,
                env = sys.environment,
                passthroughActive = vrSettings.cameraPassthroughEnabled && sys.cameraPermissionGranted,
                gazedWindowId = gazedWindowId,
                dwellProgress = dwellProgress,
                viewModel = viewModel,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color(0xFF020617)))
            VrEyeViewport(
                isLeftEye = false,
                windows = visibleWindows,
                orientation = orientation,
                vrSettings = vrSettings,
                env = sys.environment,
                passthroughActive = vrSettings.cameraPassthroughEnabled && sys.cameraPermissionGranted,
                gazedWindowId = gazedWindowId,
                dwellProgress = dwellProgress,
                viewModel = viewModel,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // Top-Center Quick VR Controls (accessible before inserting into VR Box or via touch)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xCC0F172A))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { sensorTracker.recenter() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text("Recenter", color = NovaColors.CyanAccent, fontSize = 11.sp)
            }
            TextButton(onClick = {
                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (!hasCam) camPermLauncher.launch(Manifest.permission.CAMERA)
                else viewModel.updateVrSettings { it.copy(cameraPassthroughEnabled = !it.cameraPassthroughEnabled) }
            }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text(if (vrSettings.cameraPassthroughEnabled) "MR Cam: ON" else "VR Env", color = NovaColors.EmeraldAccent, fontSize = 11.sp)
            }
            TextButton(onClick = { showVrMenu = !showVrMenu }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text("VR Menu", color = NovaColors.TextPrimary, fontSize = 11.sp)
            }
            TextButton(onClick = { viewModel.setMode(OperatingMode.NORMAL) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text("Exit VR", color = NovaColors.RoseDanger, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (showVrMenu) {
            Card(
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth(0.92f),
                colors = CardDefaults.cardColors(containerColor = Color(0xEE0F172A))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "VR Box 3DoF Status: Yaw ${"%.0f".format(orientation.yawDeg)}° | Pitch ${"%.0f".format(orientation.pitchDeg)}° | " +
                            if (!sensorTracker.hasSensors()) "No Gyro/Accel detected (touch/presets active)" else "Sensors Active",
                        color = NovaColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        "Note: Standard ₹200 VR Box headsets cover the rear camera. Use 'MR Cam' only if your headset has a rear camera cutout.",
                        color = NovaColors.AmberWarning,
                        fontSize = 10.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkspacePreset.values().take(4).forEach { p ->
                            OutlinedButton(onClick = { viewModel.applyWorkspacePreset(p) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text(p.label.substringBefore(" "), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VrEyeViewport(
    isLeftEye: Boolean,
    windows: List<WindowInstance>,
    orientation: HeadOrientation,
    vrSettings: VrSettings,
    env: EnvironmentPreset,
    passthroughActive: Boolean,
    gazedWindowId: String?,
    dwellProgress: Float,
    viewModel: WindowManagerViewModel,
    modifier: Modifier = Modifier
) {
    val ipdShift = if (isLeftEye) -vrSettings.ipdOffsetDp else vrSettings.ipdOffsetDp

    BoxWithConstraints(
        modifier = modifier
            .scale(vrSettings.lensScale)
            .clip(RoundedCornerShape((vrSettings.barrelDistortion * 140).dp))
            .background(
                if (passthroughActive) Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                else Brush.radialGradient(listOf(env.secondaryBg, env.primaryBg))
            )
            .border(1.dp, Color(0x3338BDF8), RoundedCornerShape((vrSettings.barrelDistortion * 140).dp))
    ) {
        val eyeW = maxWidth.value
        val eyeH = maxHeight.value

        // Render 360-degree Spatial Windows projected by 3DoF Head Orientation
        windows.forEach { win ->
            val relYaw = wrapAngle(win.vrAzimuthDeg - orientation.yawDeg)
            val relPitch = win.vrElevationDeg - orientation.pitchDeg
            if (abs(relYaw) < 58f && abs(relPitch) < 48f) {
                val depthScale = (2.2f / win.vrDistanceMeters).coerceIn(0.6f, 1.4f) * win.vrScale
                val winW = (190f * depthScale).coerceIn(110f, eyeW * 0.88f)
                val winH = (135f * depthScale).coerceIn(85f, eyeH * 0.72f)
                val cx = eyeW / 2f + (relYaw / 45f) * (eyeW * 0.45f) + ipdShift
                val cy = eyeH / 2f - (relPitch / 35f) * (eyeH * 0.42f)
                val isGazed = gazedWindowId == win.id

                Box(
                    modifier = Modifier
                        .offset { IntOffset((cx - winW / 2f).dp.roundToPx(), (cy - winH / 2f).dp.roundToPx()) }
                        .size(winW.dp, winH.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xDD0B1120))
                        .border(
                            width = if (isGazed) 2.dp else 1.dp,
                            color = if (isGazed) NovaColors.CyanAccent else Color(0x5594A3B8),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { viewModel.focusWindow(win.id) }
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF0F172A)).padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(win.title, color = NovaColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text("${"%.1f".format(win.vrDistanceMeters)}m", color = NovaColors.CyanAccent, fontSize = 8.sp)
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            BuiltInAppContent(win.appType, viewModel)
                        }
                    }
                }
            }
        }

        // Center Gaze Reticle & Dwell Ring
        Canvas(modifier = Modifier.align(Alignment.Center).size(26.dp)) {
            drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 3.5f)
            if (dwellProgress > 0f) {
                drawArc(
                    color = NovaColors.CyanAccent,
                    startAngle = -90f,
                    sweepAngle = 360f * dwellProgress,
                    useCenter = false,
                    style = Stroke(width = 3.5f)
                )
            }
        }
    }
}

private fun wrapAngle(deg: Float): Float {
    var a = deg % 360f
    if (a > 180f) a -= 360f
    if (a < -180f) a += 360f
    return a
}
