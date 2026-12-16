package com.novaxr.os.core.storage

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class NoteEntity(
    val id: String,
    val title: String,
    val content: String,
    val updatedAt: Long
)

data class CalendarEventEntity(
    val id: String,
    val dateIso: String,
    val title: String,
    val timeLabel: String
)

class StorageRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("nova_xr_secure_prefs", Context.MODE_PRIVATE)
    private val notesFile = File(context.filesDir, "nova_notes.json")
    private val eventsFile = File(context.filesDir, "nova_calendar.json")
    val studioProjectsDir = File(context.filesDir, "studio_3d_projects").apply { mkdirs() }
    val userFilesDir = File(context.filesDir, "nova_files").apply { mkdirs() }

    fun loadNotes(): List<NoteEntity> {
        if (!notesFile.exists()) {
            val defaults = listOf(
                NoteEntity("n1", "Welcome to NOVA XR", "Spatial computing notes with local autosave.", System.currentTimeMillis())
            )
            saveNotes(defaults)
            return defaults
        }
        return try {
            val arr = JSONArray(notesFile.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NoteEntity(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    content = o.getString("content"),
                    updatedAt = o.getLong("updatedAt")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotes(notes: List<NoteEntity>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("content", n.content)
                put("updatedAt", n.updatedAt)
            })
        }
        notesFile.writeText(arr.toString())
    }

    fun loadEvents(): List<CalendarEventEntity> {
        if (!eventsFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(eventsFile.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CalendarEventEntity(
                    id = o.getString("id"),
                    dateIso = o.getString("dateIso"),
                    title = o.getString("title"),
                    timeLabel = o.getString("timeLabel")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveEvents(events: List<CalendarEventEntity>) {
        val arr = JSONArray()
        events.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("dateIso", e.dateIso)
                put("title", e.title)
                put("timeLabel", e.timeLabel)
            })
        }
        eventsFile.writeText(arr.toString())
    }

    fun saveApiKey(keyName: String, value: String) {
        prefs.edit().putString(keyName, value.trim()).apply()
    }

    fun getApiKey(keyName: String): String = prefs.getString(keyName, "") ?: ""
}
