package com.novaxr.os.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.novaxr.os.core.window.*
import com.novaxr.os.ui.theme.NovaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThreeDStudioAppView(viewModel: WindowManagerViewModel, isDrawingMode: Boolean) {
    var aiPrompt by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF0F172A)).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = aiPrompt,
                onValueChange = { aiPrompt = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                placeholder = { Text("3D prompt: car, house, tower, cube...", fontSize = 11.sp) }
            )
            Button(onClick = {
                val p = aiPrompt.lowercase(Locale.getDefault())
                val primitive = when {
                    p.contains("car") || p.contains("vehicle") -> "car"
                    p.contains("house") || p.contains("home") -> "house"
                    p.contains("tower") || p.contains("building") -> "building"
                    p.contains("sphere") || p.contains("ball") -> "sphere"
                    else -> "cube"
                }
                webViewRef?.evaluateJavascript("addPrimitive('$primitive');", null)
                statusMsg = "Generated primitive '$primitive' (Local 3D Modeler)"
                aiPrompt = ""
            }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Generate", fontSize = 11.sp)
            }
        }
        if (statusMsg.isNotEmpty()) {
            Text(statusMsg, color = NovaColors.EmeraldAccent, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
        }
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    webViewClient = WebViewClient()
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun onExportObj(objText: String) {
                            val file = File(viewModel.storage.studioProjectsDir, "nova_model_${System.currentTimeMillis()}.obj")
                            file.writeText(objText)
                            statusMsg = "Saved ${file.name} to 3D Projects"
                        }
                    }, "NovaBridge")
                    loadUrl("file:///android_asset/spatial_studio.html")
                    if (isDrawingMode) {
                        postDelayed({ evaluateJavascript("setMode('draw');", null) }, 400)
                    }
                    webViewRef = this
                }
            }
        )
    }
}

data class ChatMessage(val isUser: Boolean, val text: String)

@Composable
fun AiAssistantAppView(viewModel: WindowManagerViewModel) {
    val context = LocalContext.current
    val settings by viewModel.systemSettings.collectAsState()
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(false, "NOVA AI ready. Try voice or text commands like: 'Open YouTube', 'Switch to VR mode', 'Open Calculator', 'Move window left', or 'Close current window'.")
            )
        )
    }
    var isListening by remember { mutableStateOf(false) }

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose { tts?.shutdown() }
    }

    var micPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micPerm = granted
        viewModel.updateSystemSettings { it.copy(micPermissionGranted = granted) }
    }

    fun sendQuery(query: String) {
        if (query.isBlank()) return
        messages = messages + ChatMessage(true, query)
        val localResult = viewModel.executeVoiceOrAiCommand(query)
        if (localResult != null) {
            messages = messages + ChatMessage(false, localResult)
            tts?.speak(localResult, TextToSpeech.QUEUE_FLUSH, null, null)
            return
        }
        val key = settings.geminiApiKey
        if (key.isBlank()) {
            val reply = "Command executed locally if matched. For general AI conversation, add your Gemini API key in System Settings -> API Keys."
            messages = messages + ChatMessage(false, reply)
            return
        }
        scope.launch {
            val reply = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$key")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        setRequestProperty("Content-Type", "application/json")
                        doOutput = true
                        connectTimeout = 8000
                        readTimeout = 8000
                    }
                    val body = JSONObject().apply {
                        put("contents", JSONArray().put(JSONObject().apply {
                            put("parts", JSONArray().put(JSONObject().put("text", query)))
                        }))
                    }
                    conn.outputStream.write(body.toString().toByteArray())
                    val resp = JSONObject(conn.inputStream.bufferedReader().readText())
                    resp.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                } catch (e: Exception) {
                    "AI API error: ${e.localizedMessage}"
                }
            }
            messages = messages + ChatMessage(false, reply)
            tts?.speak(reply.take(220), TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(messages) { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (msg.isUser) Color(0x3338BDF8) else Color(0xFF1E293B))
                        .padding(8.dp)
                ) {
                    Text(
                        (if (msg.isUser) "You: " else "NOVA: ") + msg.text,
                        color = NovaColors.TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = {
                    if (!micPerm) {
                        permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        return@IconButton
                    }
                    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                        messages = messages + ChatMessage(false, "Speech recognition service is not available on this device.")
                        return@IconButton
                    }
                    isListening = true
                    viewModel.updateSystemSettings { it.copy(micActive = true) }
                    val sr = SpeechRecognizer.createSpeechRecognizer(context)
                    sr.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {}
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            isListening = false
                            viewModel.updateSystemSettings { it.copy(micActive = false) }
                        }
                        override fun onError(error: Int) {
                            isListening = false
                            viewModel.updateSystemSettings { it.copy(micActive = false) }
                            sr.destroy()
                        }
                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val spoken = matches?.firstOrNull()
                            if (!spoken.isNullOrBlank()) sendQuery(spoken)
                            isListening = false
                            viewModel.updateSystemSettings { it.copy(micActive = false) }
                            sr.destroy()
                        }
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    }
                    sr.startListening(intent)
                }
            ) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = "Voice",
                    tint = if (isListening) NovaColors.RoseDanger else NovaColors.CyanAccent
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask NOVA or say command...", fontSize = 11.sp) }
            )
            IconButton(onClick = {
                val q = input
                input = ""
                sendQuery(q)
            }) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = NovaColors.CyanAccent)
            }
        }
    }
}

@Composable
fun SystemSettingsAppView(viewModel: WindowManagerViewModel) {
    val sys by viewModel.systemSettings.collectAsState()
    val vr by viewModel.vrSettings.collectAsState()
    val caps by viewModel.capabilities.collectAsState()

    var geminiKeyInput by remember { mutableStateOf(sys.geminiApiKey) }
    var stockKeyInput by remember { mutableStateOf(sys.stockApiKey) }
    var savedMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Environment Preset", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            EnvironmentPreset.values().take(3).forEach { env ->
                FilterChip(
                    selected = sys.environment == env,
                    onClick = { viewModel.updateSystemSettings { it.copy(environment = env) } },
                    label = { Text(env.label.substringBefore(" "), fontSize = 10.sp) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            EnvironmentPreset.values().drop(3).forEach { env ->
                FilterChip(
                    selected = sys.environment == env,
                    onClick = { viewModel.updateSystemSettings { it.copy(environment = env) } },
                    label = { Text(env.label.substringBefore(" "), fontSize = 10.sp) }
                )
            }
        }

        Text("Performance & Graphics", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GraphicsQuality.values().forEach { gq ->
                FilterChip(
                    selected = sys.graphicsQuality == gq,
                    onClick = { viewModel.updateSystemSettings { it.copy(graphicsQuality = gq) } },
                    label = { Text(gq.name, fontSize = 10.sp) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Reduced Animations", color = NovaColors.TextPrimary, fontSize = 12.sp)
            Switch(checked = sys.reducedAnimations, onCheckedChange = { r -> viewModel.updateSystemSettings { it.copy(reducedAnimations = r) } })
        }

        Divider(color = NovaColors.GlassBorder)
        Text("VR Box Calibration (3DoF)", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text("IPD Offset: ${"%.1f".format(vr.ipdOffsetDp)} dp", color = NovaColors.TextSecondary, fontSize = 11.sp)
        Slider(value = vr.ipdOffsetDp, onValueChange = { v -> viewModel.updateVrSettings { it.copy(ipdOffsetDp = v) } }, valueRange = -24f..24f)

        Text("Lens Scale: ${"%.2f".format(vr.lensScale)}x", color = NovaColors.TextSecondary, fontSize = 11.sp)
        Slider(value = vr.lensScale, onValueChange = { v -> viewModel.updateVrSettings { it.copy(lensScale = v) } }, valueRange = 0.75f..1.1f)

        Text("Gaze Dwell Time: ${"%.1f".format(vr.gazeDwellSeconds)}s", color = NovaColors.TextSecondary, fontSize = 11.sp)
        Slider(value = vr.gazeDwellSeconds, onValueChange = { v -> viewModel.updateVrSettings { it.copy(gazeDwellSeconds = v) } }, valueRange = 0.6f..3.0f)

        Divider(color = NovaColors.GlassBorder)
        Text("Hardware & Privacy", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(
            "Gyroscope: ${caps.hasGyroscope} | Accel: ${caps.hasAccelerometer} | Camera: ${caps.hasRearCamera} | Mic: ${caps.hasMicrophone}",
            color = NovaColors.TextSecondary,
            fontSize = 11.sp
        )
        Text(
            "Privacy Guarantee: Camera & microphone never activate without explicit runtime permission, and camera frames are never uploaded.",
            color = NovaColors.EmeraldAccent,
            fontSize = 11.sp
        )

        Divider(color = NovaColors.GlassBorder)
        Text("Optional API Keys (Stored Locally)", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        OutlinedTextField(value = geminiKeyInput, onValueChange = { geminiKeyInput = it }, label = { Text("Gemini API Key (Optional)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = stockKeyInput, onValueChange = { stockKeyInput = it }, label = { Text("Finnhub Stock API Key (Optional)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            viewModel.saveApiKeys(geminiKeyInput, stockKeyInput)
            savedMsg = "API keys saved locally."
        }) { Text("Save Keys") }
        if (savedMsg.isNotEmpty()) Text(savedMsg, color = NovaColors.EmeraldAccent, fontSize = 11.sp)
    }
}

@Composable
fun WorkspaceManagerAppView(viewModel: WindowManagerViewModel) {
    val activeDesktop by viewModel.activeDesktop.collectAsState()
    val windows by viewModel.windows.collectAsState()

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Virtual Desktops", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..2).forEach { idx ->
                FilterChip(
                    selected = activeDesktop == idx,
                    onClick = { viewModel.switchDesktop(idx) },
                    label = { Text("Desktop ${idx + 1}") }
                )
            }
        }
        Text("Spatial Workspace Presets", color = NovaColors.CyanAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        WorkspacePreset.values().forEach { preset ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.label, color = NovaColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(preset.description, color = NovaColors.TextSecondary, fontSize = 11.sp)
                    }
                    Button(onClick = { viewModel.applyWorkspacePreset(preset) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Apply", fontSize = 11.sp)
                    }
                }
            }
        }
        Text("Open Windows (${windows.size})", color = NovaColors.TextSecondary, fontSize = 11.sp)
    }
}
