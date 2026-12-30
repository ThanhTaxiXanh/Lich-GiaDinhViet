package vn.lich.giadinhviet

import java.time.LocalDate

/** A pending reminder for the lunar observance days Rằm (15) and mùng Một (1). */
data class LunarDayReminderTrigger(
    val date: LocalDate,
    val label: String,
    val lunar: LunarDate,
    val solarTerm: String,
    val key: String
)

/**
 * Reminds on the Rằm (15th lunar day) and mùng Một (1st lunar day) of every
 * month, using the same lunar engine as the tờ lịch. One key per solar day
 * keeps the daily check from notifying the same day twice.
 */
object LunarDayReminder {
    const val MUNG_MOT_DAY = 1
    const val RAM_DAY = 15

    fun labelFor(lunarDay: Int): String? = when (lunarDay) {
        RAM_DAY -> "Rằm"
        MUNG_MOT_DAY -> "Mùng Một"
        else -> null
    }

    fun key(date: LocalDate): String = "notified_lunar_$date"

    fun triggerFor(date: LocalDate, alreadyNotified: Set<String>): LunarDayReminderTrigger? {
        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val label = labelFor(lunar.day) ?: return null
        val key = key(date)
        if (key in alreadyNotified) return null
        return LunarDayReminderTrigger(
            date = date,
            label = label,
            lunar = lunar,
            solarTerm = VietnameseAlmanac.solarTerm(date),
            key = key
        )
    }
}
