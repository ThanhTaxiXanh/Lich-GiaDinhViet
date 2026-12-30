package vn.lich.giadinhviet

import android.content.Context
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

/**
 * Rules of the chosen time of day after which reminders may be posted. The
 * whole day's reminders go out in one pass once that time is reached, so the
 * same reminder is never posted twice in a day.
 */
object ReminderTimeRules {
    const val DEFAULT_HOUR = 7
    const val DEFAULT_MINUTE = 0

    /** "07:00" style label, independent of the device locale. */
    fun label(hour: Int, minute: Int): String = String.format(
        Locale.ROOT, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59)
    )

    /** The moment of [now]'s own day at which reminders may start being posted. */
    fun dueAt(now: LocalDateTime, hour: Int, minute: Int): LocalDateTime =
        now.toLocalDate().atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    /** True once the chosen time has been reached on [now]'s day. */
    fun isDue(now: LocalDateTime, hour: Int, minute: Int): Boolean =
        !now.isBefore(dueAt(now, hour, minute))

    /** Milliseconds from [now] until the chosen time today; 0 when it has passed. */
    fun millisUntilDue(now: LocalDateTime, hour: Int, minute: Int): Long {
        val due = dueAt(now, hour, minute)
        if (!now.isBefore(due)) return 0L
        return Duration.between(now, due).toMillis()
    }
}

/** Local storage of the chosen reminder time, kept beside the other reminder switches. */
class ReminderTimeStore(context: Context) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hour(): Int = preferences.getInt(KEY_HOUR, ReminderTimeRules.DEFAULT_HOUR)
        .coerceIn(0, 23)

    fun minute(): Int = preferences.getInt(KEY_MINUTE, ReminderTimeRules.DEFAULT_MINUTE)
        .coerceIn(0, 59)

    fun set(hour: Int, minute: Int) {
        preferences.edit()
            .putInt(KEY_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    companion object {
        const val PREFS = "reminder_settings_v1"
        private const val KEY_HOUR = "reminder_hour"
        private const val KEY_MINUTE = "reminder_minute"
    }
}
