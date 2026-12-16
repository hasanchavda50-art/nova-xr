package com.novaxr.os.ui.normal

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.novaxr.os.apps.BuiltInAppContent
import com.novaxr.os.core.camera.CameraPassthroughView
import com.novaxr.os.core.window.*
import com.novaxr.os.ui.theme.NovaColors
import kotlin.math.roundToInt

@Composable
fun NormalDesktopScreen(viewModel: WindowManagerViewModel) {
    val context = LocalContext.current
    val windows by viewModel.windows.collectAsState()
    val activeDesktop by viewModel.activeDesktop.collectAsState()
    val focusedId by viewModel.focusedWindowId.collectAsState()
    val sys by viewModel.systemSettings.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    var showLauncher by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var brightnessDim by remember { mutableStateOf(0f) }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.updateSystemSettings { it.copy(cameraPermissionGranted = granted, normalCameraPreview = granted, cameraActive = granted) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(sys.environment.secondaryBg, sys.environment.primaryBg)))
    ) {
        val screenW = maxWidth.value
        val screenH = maxHeight.value

        // Optional live Camera preview background in Normal Mode (Transparent Glass / MR preview)
        if (sys.normalCameraPreview && sys.cameraPermissionGranted) {
            CameraPassthroughView(
                modifier = Modifier.fillMaxSize().alpha(0.55f),
                onCameraBound = { active, _ -> viewModel.updateSystemSettings { it.copy(cameraActive = active) } }
            )
        }

        // Render Floating Windows for Active Desktop
        val desktopWindows = windows.filter { it.desktopIndex == activeDesktop && !it.isMinimized }.sortedBy { it.zIndex }
        desktopWindows.forEach { win ->
            FloatingWindowCard(
                win = win,
                isFocused = win.id == focusedId,
                screenW = screenW,
                screenH = screenH,
                viewModel = viewModel
            )
        }

        // Top Spatial Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Color(0xAA070B16))
                .padding(horizontal = 10.dp)
                .zIndex(900f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("NOVA XR", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                (0..2).forEach { d ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (activeDesktop == d) NovaColors.CyanAccent else Color(0xFF1E293B))
                            .clickable { viewModel.switchDesktop(d) }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "D${d + 1}",
                            color = if (activeDesktop == d) Color(0xFF020617) else NovaColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sys.cameraActive) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NovaColors.EmeraldAccent))
                    Text("CAM", color = NovaColors.EmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (sys.micActive) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NovaColors.RoseDanger))
                    Text("MIC", color = NovaColors.RoseDanger, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { showNotifications = !showNotifications; showControlCenter = false }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = NovaColors.TextPrimary, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = { showControlCenter = !showControlCenter; showNotifications = false }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = "Control Center", tint = NovaColors.TextPrimary, modifier = Modifier.size(17.dp))
                }
                Button(
                    onClick = { viewModel.setMode(OperatingMode.VR) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NovaColors.IndigoAccent)
                ) {
                    Text("VR Mode", fontSize = 11.sp, color = Color(0xFF020617), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom Floating Spatial Dock
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xCC0F172A))
                .border(1.dp, NovaColors.GlassBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .zIndex(900f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DockIcon("Apps", Icons.Default.Apps, NovaColors.CyanAccent) { showLauncher = !showLauncher }
            DockIcon("YouTube", Icons.Default.PlayCircle, Color(0xFFEF4444)) { viewModel.openApp(AppType.YOUTUBE) }
            DockIcon("Browser", Icons.Default.Public, NovaColors.CyanAccent) { viewModel.openApp(AppType.BROWSER) }
            DockIcon("Notes", Icons.Default.EditNote, NovaColors.AmberWarning) { viewModel.openApp(AppType.NOTES) }
            DockIcon("3D", Icons.Default.ViewInAr, NovaColors.IndigoAccent) { viewModel.openApp(AppType.DRAWING_STUDIO) }
            DockIcon("AI", Icons.Default.AutoAwesome, NovaColors.EmeraldAccent) { viewModel.openApp(AppType.AI_ASSISTANT) }
            DockIcon("Settings", Icons.Default.Settings, NovaColors.TextSecondary) { viewModel.openApp(AppType.SETTINGS) }
        }

        // Minimized Windows Bar
        val minimized = windows.filter { it.desktopIndex == activeDesktop && it.isMinimized }
        if (minimized.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 68.dp)
                    .zIndex(900f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                minimized.forEach { m ->
                    AssistChip(
                        onClick = { viewModel.focusWindow(m.id) },
                        label = { Text(m.title, fontSize = 10.sp) }
                    )
                }
            }
        }

        // App Launcher Overlay
        if (showLauncher) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB020617))
                    .clickable { showLauncher = false }
                    .zIndex(950f),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(0.9f).fillMaxHeight(0.75f).clickable(enabled = false) {},
                    colors = CardDefaults.cardColors(containerColor = Color(0xEE0F172A))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("NOVA XR Applications (20)", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 105.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(AppType.values().toList()) { app ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1E293B))
                                        .clickable {
                                            viewModel.openApp(app)
                                            showLauncher = false
                                        }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(app.accentHex).copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(app.displayName.take(2).uppercase(), color = Color(app.accentHex), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(app.displayName, color = NovaColors.TextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // System Control Center Overlay
        if (showControlCenter) {
            ControlCenterOverlay(
                context = context,
                sys = sys,
                brightnessDim = brightnessDim,
                onBrightnessChange = { brightnessDim = it },
                onToggleCameraPreview = {
                    val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (!hasCam) camPermLauncher.launch(Manifest.permission.CAMERA)
                    else viewModel.updateSystemSettings { it.copy(cameraPermissionGranted = true, normalCameraPreview = !it.normalCameraPreview, cameraActive = !it.normalCameraPreview) }
                },
                onClose = { showControlCenter = false },
                viewModel = viewModel
            )
        }

        // Notification Center Overlay
        if (showNotifications) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 10.dp)
                    .width(290.dp)
                    .zIndex(960f),
                colors = CardDefaults.cardColors(containerColor = Color(0xEE0F172A))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        TextButton(onClick = { viewModel.clearNotifications() }) { Text("Clear", fontSize = 11.sp) }
                    }
                    if (notifications.isEmpty()) {
                        Text("No notifications.", color = NovaColors.TextSecondary, fontSize = 12.sp)
                    } else {
                        notifications.take(5).forEach { n ->
                            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E293B)).padding(8.dp)) {
                                Text(n.title, color = NovaColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(n.message, color = NovaColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Software Brightness Dimmer Overlay (respects Android security restrictions without WRITE_SETTINGS hack)
        if (brightnessDim > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = brightnessDim.coerceIn(0f, 0.7f)))
                    .zIndex(999f)
            )
        }
    }
}

@Composable
private fun DockIcon(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, color = NovaColors.TextSecondary, fontSize = 9.sp)
    }
}

@Composable
private fun FloatingWindowCard(
    win: WindowInstance,
    isFocused: Boolean,
    screenW: Float,
    screenH: Float,
    viewModel: WindowManagerViewModel
) {
    val density = LocalDensity.current
    val xPx = with(density) { (if (win.isMaximized) 8.dp else win.xDp.dp).toPx() }
    val yPx = with(density) { (if (win.isMaximized) 46.dp else win.yDp.dp).toPx() }
    val wDp = if (win.isMaximized) (screenW - 16f).dp else win.widthDp.dp
    val hDp = if (win.isMaximized) (screenH - 116f).dp else win.heightDp.dp

    var showOpacitySlider by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(wDp, hDp)
            .zIndex(win.zIndex.toFloat())
            .alpha(win.alpha)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xE60B1120))
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) NovaColors.CyanAccent else NovaColors.GlassBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { viewModel.focusWindow(win.id) }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Title Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Color(0xFF0F172A))
                    .pointerInput(win.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.focusWindow(win.id)
                            viewModel.moveWindow(win.id, dragAmount.x / density.density, dragAmount.y / density.density)
                        }
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(win.appType.accentHex)))
                    Text(win.title, color = NovaColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { viewModel.snapWindow(win.id, SnapPosition.LEFT, screenW, screenH) }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.ViewSidebar, contentDescription = "Snap Left", tint = NovaColors.TextSecondary, modifier = Modifier.size(13.dp))
                    }
                    IconButton(onClick = { showOpacitySlider = !showOpacitySlider }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Opacity, contentDescription = "Transparency", tint = NovaColors.TextSecondary, modifier = Modifier.size(13.dp))
                    }
                    IconButton(onClick = { viewModel.toggleMinimize(win.id) }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Minimize, contentDescription = "Minimize", tint = NovaColors.AmberWarning, modifier = Modifier.size(14.dp))
                    }
                    IconButton(onClick = { viewModel.toggleMaximize(win.id) }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.CropSquare, contentDescription = "Maximize", tint = NovaColors.EmeraldAccent, modifier = Modifier.size(13.dp))
                    }
                    IconButton(onClick = { viewModel.closeWindow(win.id) }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = NovaColors.RoseDanger, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (showOpacitySlider) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF1E293B)).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Alpha", color = NovaColors.TextSecondary, fontSize = 10.sp)
                    Slider(value = win.alpha, onValueChange = { viewModel.setWindowAlpha(win.id, it) }, valueRange = 0.35f..1.0f, modifier = Modifier.weight(1f))
                }
            }
            // App Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                BuiltInAppContent(win.appType, viewModel)
            }
        }

        // Bottom-Right Resize Handle
        if (!win.isMaximized) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .pointerInput(win.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.resizeWindow(win.id, dragAmount.x / density.density, dragAmount.y / density.density)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = "Resize", tint = NovaColors.CyanAccent.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun BoxScope.ControlCenterOverlay(
    context: Context,
    sys: SystemSettingsState,
    brightnessDim: Float,
    onBrightnessChange: (Float) -> Unit,
    onToggleCameraPreview: () -> Unit,
    onClose: () -> Unit,
    viewModel: WindowManagerViewModel
) {
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var currentVol by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }

    val batteryPct = remember {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
    val netStatus = remember {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular Connected"
            else -> "Online"
        }
    }

    Card(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 48.dp, end = 10.dp)
            .width(300.dp)
            .zIndex(960f),
        colors = CardDefaults.cardColors(containerColor = Color(0xEE0F172A))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Control Center", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TextButton(onClick = onClose) { Text("Done", fontSize = 11.sp) }
            }
            Text("Battery: $batteryPct% • Network: $netStatus", color = NovaColors.TextSecondary, fontSize = 11.sp)
            Text("Media Volume", color = NovaColors.TextPrimary, fontSize = 11.sp)
            Slider(
                value = currentVol,
                onValueChange = {
                    currentVol = it
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                }
            )
            Text("Workspace Dimmer", color = NovaColors.TextPrimary, fontSize = 11.sp)
            Slider(value = brightnessDim, onValueChange = onBrightnessChange, valueRange = 0f..0.7f)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onToggleCameraPreview, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                    Text(if (sys.normalCameraPreview) "Camera: ON" else "Camera: OFF", fontSize = 11.sp)
                }
                Button(onClick = { viewModel.setMode(OperatingMode.VR) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                    Text("Enter VR", fontSize = 11.sp)
                }
            }
        }
    }
}
