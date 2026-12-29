package vn.lich.giadinhviet

import android.content.Context
import java.time.LocalDate

/** Rules for a short family note attached to one solar day. */
object DayNoteRules {
    const val MAX_LENGTH = 300

    /** Trims the text; returns null for an empty note (which removes it). */
    fun normalize(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return if (trimmed.length <= MAX_LENGTH) trimmed else trimmed.take(MAX_LENGTH).trimEnd()
    }
}

/** Local-only storage of one short note per solar day. */
class DayNoteStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("day_notes_v1", Context.MODE_PRIVATE)

    fun noteFor(date: LocalDate): String? =
        preferences.getString(date.toString(), null)?.takeIf { it.isNotBlank() }

    fun save(date: LocalDate, text: String) {
        val normalized = DayNoteRules.normalize(text)
        val editor = preferences.edit()
        if (normalized == null) editor.remove(date.toString()) else editor.putString(date.toString(), normalized)
        editor.apply()
    }
}
