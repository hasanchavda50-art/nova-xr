package com.novaxr.os.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.novaxr.os.ui.theme.NovaColors
import java.net.URLEncoder

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeAppView() {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111827))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("YouTube Official Web Player", color = NovaColors.TextSecondary, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { webViewRef?.reload() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                    Text("Reload", fontSize = 11.sp)
                }
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Open App", fontSize = 11.sp, color = Color.White)
                }
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    loadUrl("https://m.youtube.com")
                    webViewRef = this
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserAppView() {
    var inputUrl by remember { mutableStateOf("https://www.google.com") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F172A))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = NovaColors.TextPrimary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Forward", tint = NovaColors.TextPrimary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { webViewRef?.reload() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NovaColors.TextPrimary, modifier = Modifier.size(16.dp))
            }
            OutlinedTextField(
                value = inputUrl,
                onValueChange = { inputUrl = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = NovaColors.TextPrimary),
                placeholder = { Text("URL or search...", fontSize = 11.sp) }
            )
            Button(
                onClick = {
                    val trimmed = inputUrl.trim()
                    val target = when {
                        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
                        else -> "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
                    }
                    webViewRef?.loadUrl(target)
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Go", fontSize = 12.sp)
            }
        }
        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = NovaColors.CyanAccent)
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            isLoading = true
                            if (url != null) inputUrl = url
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                        }
                    }
                    loadUrl(inputUrl)
                    webViewRef = this
                }
            }
        )
    }
}

data class AudioTrack(val title: String, val artist: String, val uri: Uri)

@Composable
fun MusicPlayerAppView() {
    val context = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
    }

    var tracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var currentIndex by remember { mutableStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var volume by remember { mutableStateOf(0.8f) }
    val player = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            try {
                if (player.isPlaying) player.stop()
                player.release()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            val found = mutableListOf<AudioTrack>()
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val proj = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST)
            context.contentResolver.query(uri, proj, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                while (c.moveToNext() && found.size < 50) {
                    val contentUri = ContentUris.withAppendedId(uri, c.getLong(idCol))
                    found.add(AudioTrack(c.getString(titleCol) ?: "Unknown", c.getString(artistCol) ?: "Unknown", contentUri))
                }
            }
            tracks = found
        }
    }

    fun playIndex(idx: Int) {
        if (tracks.isEmpty()) return
        val safeIdx = (idx + tracks.size) % tracks.size
        currentIndex = safeIdx
        try {
            player.reset()
            player.setDataSource(context, tracks[safeIdx].uri)
            player.setVolume(volume, volume)
            player.prepare()
            player.start()
            isPlaying = true
        } catch (_: Exception) {
            isPlaying = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!hasPerm) {
            Text("Grant audio permission to load local music files.", color = NovaColors.TextSecondary, fontSize = 12.sp)
            Button(onClick = { launcher.launch(perm) }) { Text("Grant Audio Permission") }
        } else if (tracks.isEmpty()) {
            Text("No local MP3/audio tracks found on device storage.", color = NovaColors.TextSecondary, fontSize = 12.sp)
        } else {
            val active = tracks[currentIndex]
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(active.title, color = NovaColors.TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(active.artist, color = NovaColors.CyanAccent, fontSize = 12.sp, maxLines = 1)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { playIndex(currentIndex - 1) }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", tint = NovaColors.TextPrimary)
                        }
                        IconButton(onClick = {
                            if (isPlaying) {
                                player.pause(); isPlaying = false
                            } else {
                                if (player.duration > 0) { player.start(); isPlaying = true } else playIndex(currentIndex)
                            }
                        }) {
                            Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = NovaColors.CyanAccent)
                        }
                        IconButton(onClick = { playIndex(currentIndex + 1) }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = NovaColors.TextPrimary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = NovaColors.TextSecondary, modifier = Modifier.size(16.dp))
                        Slider(
                            value = volume,
                            onValueChange = {
                                volume = it
                                player.setVolume(it, it)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(tracks) { idx, t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (idx == currentIndex) Color(0x3338BDF8) else Color(0x221E293B))
                            .clickable { playIndex(idx) }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(t.title, color = NovaColors.TextPrimary, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                        Text(t.artist, color = NovaColors.TextSecondary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoGalleryAppView() {
    val context = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPerm = it }
    var imageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            val list = mutableListOf<Uri>()
            val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            context.contentResolver.query(uri, arrayOf(MediaStore.Images.Media._ID), null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (c.moveToNext() && list.size < 30) {
                    list.add(ContentUris.withAppendedId(uri, c.getLong(idCol)))
                }
            }
            imageUris = list
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        if (!hasPerm) {
            Text("Grant photo permission to view device images.", color = NovaColors.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { launcher.launch(perm) }) { Text("Grant Photo Permission") }
        } else if (selectedUri != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectedUri = null }) { Text("← Back to Grid") }
            }
            val bmp = remember(selectedUri) {
                context.contentResolver.openInputStream(selectedUri!!)?.use { BitmapFactory.decodeStream(it) }
            }
            if (bmp != null) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        } else if (imageUris.isEmpty()) {
            Text("No photos found on device.", color = NovaColors.TextSecondary, fontSize = 12.sp)
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(imageUris) { u ->
                    val bmp = remember(u) {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    }
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1E293B))
                            .clickable { selectedUri = u }
                    ) {
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoPlayerAppView() {
    val context = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPerm = it }
    var videos by remember { mutableStateOf<List<Pair<String, Uri>>>(emptyList()) }
    var activeVideo by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            val list = mutableListOf<Pair<String, Uri>>()
            val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            val proj = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE)
            context.contentResolver.query(uri, proj, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                while (c.moveToNext() && list.size < 25) {
                    list.add((c.getString(titleCol) ?: "Video") to ContentUris.withAppendedId(uri, c.getLong(idCol)))
                }
            }
            videos = list
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        if (!hasPerm) {
            Text("Grant video permission to play local videos.", color = NovaColors.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { launcher.launch(perm) }) { Text("Grant Video Permission") }
        } else if (activeVideo != null) {
            TextButton(onClick = { activeVideo = null }) { Text("← Back to Videos") }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(activeVideo)
                        setMediaController(android.widget.MediaController(ctx).also { it.setAnchorView(this) })
                        start()
                    }
                }
            )
        } else if (videos.isEmpty()) {
            Text("No local videos found on device.", color = NovaColors.TextSecondary, fontSize = 12.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(videos.size) { i ->
                    val (title, u) = videos[i]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .clickable { activeVideo = u }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null, tint = NovaColors.CyanAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(title, color = NovaColors.TextPrimary, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}
