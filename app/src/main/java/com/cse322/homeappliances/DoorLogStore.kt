package com.cse322.homeappliances

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DoorLogEntry(
    val state: String,      // "OPEN" or "CLOSED"
    val timestamp: String   // Formatted phone clock time
)

/**
 * Persists timestamped door open/close events in SharedPreferences so the history survives restarts.
 */
class DoorLogStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun loadEntries(): MutableList<DoorLogEntry> {
        val raw = prefs.getString(KEY_LOG, "[]") ?: "[]"
        val result = mutableListOf<DoorLogEntry>()
        val array = JSONArray(raw)
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val state = obj.optString("state", "")
            val time = obj.optString("timestamp", "")
            if (state.isNotEmpty() && time.isNotEmpty()) {
                result.add(DoorLogEntry(state, time))
            }
        }
        return result
    }

    fun appendEvent(isOpen: Boolean): DoorLogEntry {
        val entry = DoorLogEntry(
            state = if (isOpen) "OPEN" else "CLOSED",
            timestamp = formatter.format(Date())
        )
        val entries = loadEntries()
        entries.add(0, entry) // Newest first
        if (entries.size > MAX_ENTRIES) {
            entries.subList(MAX_ENTRIES, entries.size).clear()
        }
        saveEntries(entries)
        return entry
    }

    fun clear() {
        prefs.edit().remove(KEY_LOG).apply()
    }

    private fun saveEntries(entries: List<DoorLogEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
            obj.put("state", entry.state)
            obj.put("timestamp", entry.timestamp)
            array.put(obj)
        }
        prefs.edit().putString(KEY_LOG, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "home_appliances_prefs"
        private const val KEY_LOG = "door_log_json"
        private const val MAX_ENTRIES = 200
    }
}
