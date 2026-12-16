package com.novaxr.os.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novaxr.os.ui.theme.NovaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
fun ClockAppView() {
    var nowStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf("") }
    var stopwatchSec by remember { mutableStateOf(0L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val tFmt = DateTimeFormatter.ofPattern("HH:mm:ss")
        val dFmt = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")
        while (true) {
            val zdt = ZonedDateTime.now()
            nowStr = zdt.format(tFmt)
            dateStr = zdt.format(dFmt)
            if (running) stopwatchSec++
            delay(1000)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(nowStr, color = NovaColors.CyanAccent, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text(dateStr, color = NovaColors.TextSecondary, fontSize = 13.sp)
        Divider(color = NovaColors.GlassBorder)
        Text("Stopwatch: ${stopwatchSec / 60}m ${stopwatchSec % 60}s", color = NovaColors.TextPrimary, fontSize = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { running = !running }) { Text(if (running) "Pause" else "Start") }
            OutlinedButton(onClick = { running = false; stopwatchSec = 0 }) { Text("Reset") }
        }
    }
}

@Composable
fun WorldClockAppView() {
    val zones = listOf(
        "Gandhinagar (IST)" to "Asia/Kolkata",
        "UTC" to "UTC",
        "London" to "Europe/London",
        "New York" to "America/New_York",
        "Dubai" to "Asia/Dubai",
        "Tokyo" to "Asia/Tokyo"
    )
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { tick++; delay(1000) }
    }
    val fmt = DateTimeFormatter.ofPattern("HH:mm:ss  •  dd MMM")

    LazyColumn(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(zones) { (label, zoneId) ->
            val timeStr = remember(tick) { ZonedDateTime.now(ZoneId.of(zoneId)).format(fmt) }
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E293B)).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, color = NovaColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(timeStr, color = NovaColors.CyanAccent, fontSize = 13.sp)
            }
        }
    }
}

data class CityCoord(val name: String, val lat: Double, val lon: Double)

@Composable
fun WeatherAppView() {
    val cities = listOf(
        CityCoord("Gandhinagar, IN", 23.2156, 72.6369),
        CityCoord("Mumbai, IN", 19.0760, 72.8777),
        CityCoord("New Delhi, IN", 28.6139, 77.2090),
        CityCoord("London, UK", 51.5072, -0.1276),
        CityCoord("New York, US", 40.7128, -74.0060)
    )
    var selected by remember { mutableStateOf(cities[0]) }
    var tempC by remember { mutableStateOf<Double?>(null) }
    var windKmh by remember { mutableStateOf<Double?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun fetchWeather(city: CityCoord) {
        scope.launch {
            loading = true; errorMsg = null
            val res = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}&current_weather=true")
                    val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 6000 }
                    val json = JSONObject(conn.inputStream.bufferedReader().readText())
                    val cw = json.getJSONObject("current_weather")
                    Triple(cw.getDouble("temperature"), cw.getDouble("windspeed"), null)
                } catch (e: Exception) {
                    Triple(null, null, e.localizedMessage ?: "Network unavailable")
                }
            }
            tempC = res.first
            windKmh = res.second
            errorMsg = res.third
            loading = false
        }
    }

    LaunchedEffect(selected) { fetchWeather(selected) }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Live Weather (Open-Meteo API)", color = NovaColors.TextSecondary, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            cities.take(3).forEach { c ->
                FilterChip(
                    selected = selected == c,
                    onClick = { selected = c },
                    label = { Text(c.name.substringBefore(","), fontSize = 10.sp) }
                )
            }
        }
        when {
            loading -> CircularProgressIndicator(color = NovaColors.CyanAccent)
            errorMsg != null -> Text("Unable to fetch live weather: $errorMsg", color = NovaColors.AmberWarning, fontSize = 12.sp)
            tempC != null -> {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(selected.name, color = NovaColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("${tempC}°C", color = NovaColors.CyanAccent, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Text("Wind: ${windKmh} km/h", color = NovaColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun StockMarketAppView(apiKey: String) {
    var symbol by remember { mutableStateOf("AAPL") }
    var quoteText by remember { mutableStateOf<String?>(null) }
    var statusNote by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun fetchQuote() {
        if (apiKey.isBlank()) {
            statusNote = "No Finnhub API key configured. Open System Settings -> API Keys to enter a legitimate key. NOVA XR never displays fabricated prices."
            quoteText = null
            return
        }
        scope.launch {
            loading = true
            statusNote = ""
            val res = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://finnhub.io/api/v1/quote?symbol=${symbol.trim().uppercase()}&token=$apiKey")
                    val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 6000 }
                    val json = JSONObject(conn.inputStream.bufferedReader().readText())
                    val c = json.optDouble("c", 0.0)
                    val dp = json.optDouble("dp", 0.0)
                    if (c == 0.0) "No quote returned for $symbol" else "$symbol: $$c (${"%.2f".format(dp)}%) • Finnhub API"
                } catch (e: Exception) {
                    "Error fetching quote: ${e.localizedMessage}"
                }
            }
            quoteText = res
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Stock Market Dashboard (Real API Only)", color = NovaColors.TextSecondary, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = symbol, onValueChange = { symbol = it }, singleLine = true, modifier = Modifier.weight(1f), label = { Text("Ticker (e.g. AAPL, NVDA)", fontSize = 10.sp) })
            Button(onClick = { fetchQuote() }) { Text("Fetch") }
        }
        if (loading) CircularProgressIndicator(color = NovaColors.CyanAccent)
        if (statusNote.isNotEmpty()) Text(statusNote, color = NovaColors.AmberWarning, fontSize = 12.sp)
        quoteText?.let {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = NovaColors.EmeraldAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
            }
        }
    }
}
