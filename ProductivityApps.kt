package com.novaxr.os.apps

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novaxr.os.core.storage.CalendarEventEntity
import com.novaxr.os.core.storage.NoteEntity
import com.novaxr.os.core.storage.StorageRepository
import com.novaxr.os.ui.theme.NovaColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.*

@Composable
fun NotesAppView(storage: StorageRepository) {
    var notes by remember { mutableStateOf(storage.loadNotes()) }
    var selectedId by remember { mutableStateOf(notes.firstOrNull()?.id) }
    val activeNote = notes.firstOrNull { it.id == selectedId }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Local Notes (Autosaved)", color = NovaColors.TextSecondary, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        val newNote = NoteEntity(UUID.randomUUID().toString().take(6), "New Note", "", System.currentTimeMillis())
                        notes = listOf(newNote) + notes
                        selectedId = newNote.id
                        storage.saveNotes(notes)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) { Text("+ New", fontSize = 11.sp) }
                if (activeNote != null) {
                    IconButton(onClick = {
                        notes = notes.filterNot { it.id == activeNote.id }
                        selectedId = notes.firstOrNull()?.id
                        storage.saveNotes(notes)
                    }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NovaColors.RoseDanger, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyColumn(modifier = Modifier.width(110.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(notes, key = { it.id }) { n ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (n.id == selectedId) Color(0x3338BDF8) else Color(0x221E293B))
                            .clickable { selectedId = n.id }
                            .padding(6.dp)
                    ) {
                        Text(n.title.ifBlank { "Untitled" }, color = NovaColors.TextPrimary, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
            if (activeNote != null) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = activeNote.title,
                        onValueChange = { newTitle ->
                            notes = notes.map { if (it.id == activeNote.id) it.copy(title = newTitle, updatedAt = System.currentTimeMillis()) else it }
                            storage.saveNotes(notes)
                        },
                        singleLine = true,
                        label = { Text("Title", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = activeNote.content,
                        onValueChange = { newBody ->
                            notes = notes.map { if (it.id == activeNote.id) it.copy(content = newBody, updatedAt = System.currentTimeMillis()) else it }
                            storage.saveNotes(notes)
                        },
                        label = { Text("Content", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorAppView() {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }
    var scientific by remember { mutableStateOf(false) }

    fun evalExpr(raw: String): String {
        if (raw.isBlank()) return "0"
        return try {
            val cleaned = raw.replace("×", "*").replace("÷", "/").replace("π", PI.toString()).replace("e", E.toString())
            val value = SimpleMathParser(cleaned).parse()
            if (value == value.toLong().toDouble()) value.toLong().toString() else "%.6f".format(value).trimEnd('0').trimEnd('.')
        } catch (_: Exception) {
            "Error"
        }
    }

    val basicRows = listOf(
        listOf("C", "(", ")", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "=")
    )
    val sciRow = listOf("sin(", "cos(", "tan(", "sqrt(", "log(", "^")

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (scientific) "Scientific" else "Standard", color = NovaColors.TextSecondary, fontSize = 11.sp)
            TextButton(onClick = { scientific = !scientific }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text(if (scientific) "Basic" else "Sci Mode", fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF020617)), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.End) {
                Text(expr.ifEmpty { "0" }, color = NovaColors.TextSecondary, fontSize = 13.sp, maxLines = 1)
                Text(result, color = NovaColors.CyanAccent, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        if (scientific) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                sciRow.forEach { token ->
                    OutlinedButton(
                        onClick = { expr += token },
                        modifier = Modifier.weight(1f).height(34.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text(token.removeSuffix("("), fontSize = 10.sp) }
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            basicRows.forEach { row ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { key ->
                        Button(
                            onClick = {
                                when (key) {
                                    "C" -> { expr = ""; result = "0" }
                                    "⌫" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
                                    "=" -> result = evalExpr(expr)
                                    else -> expr += key
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (key) {
                                    "=" -> NovaColors.CyanAccent
                                    "C", "⌫" -> Color(0xFF7F1D1D)
                                    "÷", "×", "-", "+" -> Color(0xFF312E81)
                                    else -> Color(0xFF1E293B)
                                },
                                contentColor = if (key == "=") Color(0xFF020617) else Color.White
                            )
                        ) { Text(key, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

private class SimpleMathParser(private val str: String) {
    private var pos = -1
    private var ch = 0
    private fun nextChar() { ch = if (++pos < str.length) str[pos].code else -1 }
    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) { nextChar(); return true }
        return false
    }
    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < str.length) throw RuntimeException("Unexpected")
        return x
    }
    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            when {
                eat('+'.code) -> x += parseTerm()
                eat('-'.code) -> x -= parseTerm()
                else -> return x
            }
        }
    }
    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when {
                eat('*'.code) -> x *= parseFactor()
                eat('/'.code) -> x /= parseFactor()
                else -> return x
            }
        }
    }
    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        var x: Double
        val startPos = pos
        if (eat('('.code)) {
            x = parseExpression()
            eat(')'.code)
        } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
            while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
            x = str.substring(startPos, pos).toDouble()
        } else if (ch in 'a'.code..'z'.code) {
            while (ch in 'a'.code..'z'.code) nextChar()
            val func = str.substring(startPos, pos)
            x = parseFactor()
            x = when (func) {
                "sqrt" -> sqrt(x)
                "sin" -> sin(Math.toRadians(x))
                "cos" -> cos(Math.toRadians(x))
                "tan" -> tan(Math.toRadians(x))
                "log" -> log10(x)
                "ln" -> ln(x)
                else -> throw RuntimeException("Unknown func")
            }
        } else {
            throw RuntimeException("Unexpected")
        }
        if (eat('^'.code)) x = x.pow(parseFactor())
        return x
    }
}

@Composable
fun CalendarAppView(storage: StorageRepository) {
    var events by remember { mutableStateOf(storage.loadEvents()) }
    var dateInput by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var titleInput by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("10:00") }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Spatial Agenda & Events", color = NovaColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = dateInput, onValueChange = { dateInput = it }, label = { Text("Date", fontSize = 10.sp) }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = timeInput, onValueChange = { timeInput = it }, label = { Text("Time", fontSize = 10.sp) }, modifier = Modifier.width(85.dp), singleLine = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Event Title", fontSize = 10.sp) }, modifier = Modifier.weight(1f), singleLine = true)
            Button(onClick = {
                if (titleInput.isNotBlank()) {
                    events = listOf(CalendarEventEntity(UUID.randomUUID().toString().take(6), dateInput, titleInput.trim(), timeInput)) + events
                    storage.saveEvents(events)
                    titleInput = ""
                }
            }) { Text("Add") }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(events, key = { it.id }) { ev ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E293B)).padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(ev.title, color = NovaColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("${ev.dateIso} • ${ev.timeLabel}", color = NovaColors.CyanAccent, fontSize = 11.sp)
                    }
                    IconButton(onClick = {
                        events = events.filterNot { it.id == ev.id }
                        storage.saveEvents(events)
                    }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Delete", tint = NovaColors.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FileManagerAppView(storage: StorageRepository) {
    var currentDir by remember { mutableStateOf(storage.userFilesDir) }
    var files by remember { mutableStateOf(currentDir.listFiles()?.toList() ?: emptyList()) }
    var previewText by remember { mutableStateOf<String?>(null) }

    fun refresh() { files = currentDir.listFiles()?.sortedBy { it.name } ?: emptyList() }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(currentDir.name, color = NovaColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    currentDir = storage.studioProjectsDir
                    previewText = null
                    refresh()
                }) { Text("3D Projects", fontSize = 11.sp) }
                TextButton(onClick = {
                    currentDir = storage.userFilesDir
                    previewText = null
                    refresh()
                }) { Text("My Files", fontSize = 11.sp) }
            }
        }
        if (previewText != null) {
            TextButton(onClick = { previewText = null }) { Text("← Back to Files") }
            Text(previewText!!, color = NovaColors.TextPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF020617)).padding(8.dp))
        } else if (files.isEmpty()) {
            Text("Directory is empty. Save files from Text Editor or 3D Studio.", color = NovaColors.TextSecondary, fontSize = 12.sp)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(files) { f ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF1E293B)).clickable {
                            if (f.isFile && f.length() < 64_000) previewText = f.readText()
                        }.padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${f.name} (${f.length()} B)", color = NovaColors.TextPrimary, fontSize = 12.sp)
                        IconButton(onClick = { f.delete(); refresh() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NovaColors.RoseDanger, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TextEditorAppView(storage: StorageRepository) {
    var fileName by remember { mutableStateOf("scratchpad.txt") }
    var content by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = fileName, onValueChange = { fileName = it }, singleLine = true, modifier = Modifier.weight(1f), label = { Text("Filename", fontSize = 10.sp) })
            Button(onClick = {
                val target = File(storage.userFilesDir, fileName.ifBlank { "note.txt" })
                target.writeText(content)
                status = "Saved ${target.name}"
            }) { Text("Save") }
            OutlinedButton(onClick = {
                val target = File(storage.userFilesDir, fileName)
                if (target.exists()) { content = target.readText(); status = "Loaded ${target.name}" }
                else status = "File not found"
            }) { Text("Load") }
        }
        if (status.isNotEmpty()) Text(status, color = NovaColors.EmeraldAccent, fontSize = 11.sp)
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            placeholder = { Text("Write text, code, or markdown...", fontSize = 12.sp) }
        )
    }
}

@Composable
fun PdfReaderAppView(storage: StorageRepository) {
    val pdfFiles = remember { storage.userFilesDir.listFiles { f -> f.extension.equals("pdf", true) }?.toList() ?: emptyList() }
    var selectedPdf by remember { mutableStateOf(pdfFiles.firstOrNull()) }
    var pageIndex by remember { mutableStateOf(0) }
    var pageCount by remember { mutableStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(selectedPdf, pageIndex) {
        val file = selectedPdf ?: return@LaunchedEffect
        try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            pageCount = renderer.pageCount
            if (pageCount > 0) {
                val safeIdx = pageIndex.coerceIn(0, pageCount - 1)
                val page = renderer.openPage(safeIdx)
                val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                renderedBitmap = bmp
            }
            renderer.close()
            pfd.close()
        } catch (_: Exception) {
            renderedBitmap = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        if (pdfFiles.isEmpty()) {
            Text(
                "No .pdf files found in NOVA XR local folder (${storage.userFilesDir.name}). Place PDFs there or open them via File Manager.",
                color = NovaColors.TextSecondary,
                fontSize = 12.sp
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${selectedPdf?.name} (${pageIndex + 1}/$pageCount)", color = NovaColors.TextPrimary, fontSize = 12.sp)
                Row {
                    TextButton(onClick = { if (pageIndex > 0) pageIndex-- }) { Text("Prev") }
                    TextButton(onClick = { if (pageIndex + 1 < pageCount) pageIndex++ }) { Text("Next") }
                }
            }
            renderedBitmap?.let { bmp ->
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "PDF Page", modifier = Modifier.fillMaxSize())
            }
        }
    }
}
