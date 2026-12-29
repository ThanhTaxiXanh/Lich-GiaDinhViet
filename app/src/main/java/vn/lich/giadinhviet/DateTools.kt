package vn.lich.giadinhviet

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure helpers behind the Settings utilities (date conversion, day distance,
 * Can Chi lookup). Every result comes from the same calendar engine used by
 * the tờ lịch and the lock-screen image.
 */
object DateTools {

    /** Years accepted by the utilities; the lunar engine is validated for this span. */
    val SUPPORTED_YEARS = 1900..2100

    /** Parses a solar day/month/year, returning null when the date does not exist or is out of range. */
    fun solarDate(day: Int, month: Int, year: Int): LocalDate? {
        if (year !in SUPPORTED_YEARS) return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    fun solarToLunar(day: Int, month: Int, year: Int): LunarDate? =
        solarDate(day, month, year)?.let { VietnameseLunarCalendar.fromSolar(it) }

    fun lunarToSolar(day: Int, month: Int, year: Int, isLeapMonth: Boolean = false): LocalDate? {
        if (year !in SUPPORTED_YEARS) return null
        return runCatching { VietnameseLunarCalendar.toSolar(day, month, year, isLeapMonth) }.getOrNull()
    }

    /** Whole days between two solar dates, regardless of their order. */
    fun daysBetween(first: LocalDate, second: LocalDate): Long =
        Math.abs(ChronoUnit.DAYS.between(first, second))

    fun yearCanChi(year: Int): String? =
        if (year in SUPPORTED_YEARS) VietnameseLunarCalendar.canChiYear(year) else null
}
