package com.novaxr.os.ui.boot

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novaxr.os.core.window.HardwareCapabilities
import com.novaxr.os.core.window.OperatingMode
import com.novaxr.os.ui.theme.NovaColors
import kotlinx.coroutines.delay

@Composable
fun BootSplashScreen(onFinished: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "boot")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    LaunchedEffect(Unit) {
        delay(1800)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF0F172A), Color(0xFF03050B)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = NovaColors.CyanAccent.copy(alpha = 0.45f),
                        radius = size.minDimension * 0.42f * pulse,
                        style = Stroke(width = 5f)
                    )
                    drawCircle(
                        color = NovaColors.IndigoAccent.copy(alpha = 0.6f),
                        radius = size.minDimension * 0.28f,
                        style = Stroke(width = 3f)
                    )
                    drawLine(
                        color = NovaColors.CyanAccent,
                        start = Offset(size.width * 0.35f, size.height * 0.65f),
                        end = Offset(size.width * 0.65f, size.height * 0.35f),
                        strokeWidth = 6f
                    )
                }
                Text("N", color = NovaColors.TextPrimary, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text("NOVA XR", color = NovaColors.TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 6.sp)
            Text("SPATIAL COMPUTING OS", color = NovaColors.CyanAccent, fontSize = 11.sp, letterSpacing = 3.sp)
            LinearProgressIndicator(
                modifier = Modifier.width(180.dp).height(3.dp).clip(CircleShape),
                color = NovaColors.CyanAccent,
                trackColor = Color(0xFF1E293B)
            )
        }
    }
}

@Composable
fun ModeSelectionScreen(
    capabilities: HardwareCapabilities,
    onSelectMode: (OperatingMode) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF050814), Color(0xFF0F172A))))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("NOVA XR", color = NovaColors.TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Text("Choose Your Spatial Environment", color = NovaColors.TextSecondary, fontSize = 14.sp)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                // Normal Mode Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xBB0F172A))
                        .border(1.dp, NovaColors.CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .clickable { onSelectMode(OperatingMode.NORMAL) }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NovaColors.CyanAccent, modifier = Modifier.size(34.dp))
                    Text("NORMAL MODE", color = NovaColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Futuristic spatial desktop directly on your phone touchscreen. Floating, draggable, resizable multi-app windows.",
                        color = NovaColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text("Launch Desktop →", color = NovaColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                // VR Mode Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xBB1E103C))
                        .border(1.dp, NovaColors.IndigoAccent.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .clickable { onSelectMode(OperatingMode.VR) }
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.ViewInAr, contentDescription = null, tint = NovaColors.IndigoAccent, modifier = Modifier.size(34.dp))
                    Text("VR MODE", color = NovaColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Stereoscopic split-screen for smartphone VR Box headsets. 3DoF head tracking, gaze selection & 360° floating screens.",
                        color = NovaColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text("Enter VR Box →", color = NovaColors.IndigoAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0x881E293B)), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Detected Hardware Capabilities", color = NovaColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Gyroscope: ${if (capabilities.hasGyroscope) "Yes" else "No"} • " +
                            "Accelerometer: ${if (capabilities.hasAccelerometer) "Yes" else "No"} • " +
                            "Rear Camera: ${if (capabilities.hasRearCamera) "Yes" else "No"} • " +
                            "Mic: ${if (capabilities.hasMicrophone) "Yes" else "No"}",
                        color = NovaColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
