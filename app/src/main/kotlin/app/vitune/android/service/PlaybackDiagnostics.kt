package app.vitune.android.service

import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small, on-device playback history. It stores technical details only;
 * no stream URLs, headers, or account information are recorded.
 */
object PlaybackDiagnostics {
    private const val PREFS = "smzz_playback_diagnostics"
    private const val KEY_ENTRIES = "entries"
    private const val MAX_ENTRIES = 15
    private const val DUPLICATE_WINDOW_MS = 2_000L
    private const val TIMESTAMP_PATTERN = "yyyy-MM-dd HH:mm:ss"

    private val timestampRegex = Regex("^\\[(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})]\\s*(.*)$")

    @Synchronized
    fun record(context: Context, details: String) {
        val now = System.currentTimeMillis()
        val timestamp = SimpleDateFormat(TIMESTAMP_PATTERN, Locale.US).format(Date(now))
        val normalizedDetails = details
            .replace("\\\\n", " ")
            .replace('\\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Diagnostic details unavailable" }
        val entry = "[$timestamp] $normalizedDetails".take(2400)
        Log.e("SMZZPlayback", entry)

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entries = readEntries(prefs.getString(KEY_ENTRIES, "").orEmpty())
        val latest = entries.firstOrNull()
        val latestMatch = latest?.let(timestampRegex::matchEntire)
        if (latestMatch != null && latestMatch.groupValues[2] == normalizedDetails) {
            val previousTime = runCatching {
                SimpleDateFormat(TIMESTAMP_PATTERN, Locale.US)
                    .parse(latestMatch.groupValues[1])?.time
            }.getOrNull()
            if (previousTime != null && now - previousTime in 0..DUPLICATE_WINDOW_MS) {
                return
            }
        }

        entries.add(0, entry)
        prefs.edit().putString(KEY_ENTRIES, entries.take(MAX_ENTRIES).joinToString("\\n")).apply()
    }

    @Synchronized
    fun getEntries(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENTRIES, "").orEmpty()
        val entries = readEntries(raw)
        val normalized = entries.joinToString("\\n")
        if (normalized != raw) {
            prefs.edit().putString(KEY_ENTRIES, normalized).apply()
        }
        return entries
    }

    private fun readEntries(raw: String): MutableList<String> =
        raw.replace("\\\\n", "\\n")
            .split("\\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_ENTRIES)
            .toMutableList()

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ENTRIES)
            .apply()
    }
}
