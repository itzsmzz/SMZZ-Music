package app.vitune.android.service

import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small, on-device playback error history. It stores technical error details only;
 * no stream URLs, headers, or account information are recorded.
 */
object PlaybackDiagnostics {
    private const val PREFS = "smzz_playback_diagnostics"
    private const val KEY_ENTRIES = "entries"
    private const val MAX_ENTRIES = 15

    fun record(context: Context, details: String) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val entry = "[$timestamp] $details".replace("\\n", " ").take(2400)
        Log.e("SMZZPlayback", entry)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entries = prefs.getString(KEY_ENTRIES, "").orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .toMutableList()
        entries.add(0, entry)
        prefs.edit().putString(KEY_ENTRIES, entries.take(MAX_ENTRIES).joinToString("\\n")).apply()
    }

    fun getEntries(context: Context): List<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, "")
            .orEmpty()
            .lineSequence()
            .filter { it.isNotBlank() }
            .toList()

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ENTRIES)
            .apply()
    }
}
