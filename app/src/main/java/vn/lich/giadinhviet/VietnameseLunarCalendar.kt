package vn.lich.giadinhviet

import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.sin

data class LunarDate(
    val day: Int, val month: Int, val year: Int, val isLeapMonth: Boolean,
    val canChiYear: String, val canChiMonth: String, val canChiDay: String
)

/**
 * Vietnamese lunar calendar (UTC+7 civil time), following the astronomical
 * conversion used by the Vietnamese almanac: new-moon instants computed with
 * Meeus' low-precision series and lunar months delimited by the sun's
 * longitude (month 11 is the month containing the winter solstice).
 */
object VietnameseLunarCalendar {
    private const val TZ = 7.0
    private const val SYNODIC_MONTH = 29.530588853
    internal val cans = listOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    internal val chis = listOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    fun fromSolar(date: LocalDate): LunarDate {
        val result = convert(date.dayOfMonth, date.monthValue, date.year)
        val jd = julianDay(date.dayOfMonth, date.monthValue, date.year)
        val (day, month, year, leap) = result
        return LunarDate(day, month, year, leap == 1,
            canChiYear(year),
            cans[(year * 12 + month + 3) % 10] + " " + chis[(month + 1) % 12],
            cans[(jd + 9) % 10] + " " + chis[(jd + 1) % 12])
    }

    /** Can Chi name of a year number, for example 2026 → "Bính Ngọ". */
    fun canChiYear(year: Int): String =
        cans[Math.floorMod(year + 6, 10)] + " " + chis[Math.floorMod(year + 8, 12)]

    /**
     * Converts a lunar date to its solar date. Returns null when the lunar day
     * does not exist in the requested month (a lunar month has 29 or 30 days)
     * or when a leap month is requested for a year that has none.
     */
    fun toSolar(lunarDay: Int, lunarMonth: Int, lunarYear: Int, isLeapMonth: Boolean = false): LocalDate? {
        if (lunarDay !in 1..30 || lunarMonth !in 1..12) return null
        val a11: Int
        val b11: Int
        if (lunarMonth < 11) {
            a11 = lunarMonth11(lunarYear - 1)
            b11 = lunarMonth11(lunarYear)
        } else {
            a11 = lunarMonth11(lunarYear)
            b11 = lunarMonth11(lunarYear + 1)
        }
        val k = floor(0.5 + (a11 - 2415021.076998695) / SYNODIC_MONTH).toInt()
        var offset = lunarMonth - 11
        if (offset < 0) offset += 12
        if (b11 - a11 > 365) {
            val leapOffset = leapMonthOffset(a11)
            val leapMonthNumber = ((leapOffset + 9) % 12) + 1
            if (isLeapMonth && lunarMonth != leapMonthNumber) return null
            if (isLeapMonth || offset >= leapOffset) offset += 1
        } else if (isLeapMonth) {
            return null
        }
        val monthStart = newMoonDay(k + offset)
        val nextMonthStart = newMoonDay(k + offset + 1)
        if (lunarDay > nextMonthStart - monthStart) return null
        return jdToDate(monthStart + lunarDay - 1)
    }

    /** Julian day number of the given Gregorian date. */
    internal fun julianDayNumber(date: LocalDate): Int =
        julianDay(date.dayOfMonth, date.monthValue, date.year)

    internal fun dayChiIndex(date: LocalDate): Int = Math.floorMod(julianDayNumber(date) + 1, 12)

    internal fun dayCanIndex(date: LocalDate): Int = Math.floorMod(julianDayNumber(date) + 9, 10)

    /** Ecliptic longitude of the sun at local midnight, in degrees [0, 360). */
    internal fun sunLongitudeDegrees(date: LocalDate): Double {
        val dayNumber = julianDayNumber(date)
        val t = (dayNumber - 2451545.5 - TZ / 24.0) / 36525.0
        val t2 = t * t
        val dr = Math.PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t2 * t
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        val dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        val correction = dl + (0.019993 - 0.000101 * t) * sin(2 * dr * m) + 0.000290 * sin(3 * dr * m)
        val longitude = l0 + correction
        return ((longitude % 360.0) + 360.0) % 360.0
    }

    private fun convert(d: Int, m: Int, y: Int): IntArray {
        val dayNumber = julianDay(d, m, y)
        val k = floor((dayNumber - 2415021.076998695) / SYNODIC_MONTH).toInt()
        var monthStart = newMoonDay(k + 1)
        if (monthStart > dayNumber) monthStart = newMoonDay(k)
        var a11 = lunarMonth11(y)
        var b11 = a11
        val lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = y
            a11 = lunarMonth11(y - 1)
        } else {
            lunarYear = y + 1
            b11 = lunarMonth11(y + 1)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var lunarMonth = diff + 11
        var leap = false
        if (b11 - a11 > 365) {
            val leapDiff = leapMonthOffset(a11)
            if (diff >= leapDiff) {
                lunarMonth = diff + 10
                if (diff == leapDiff) leap = true
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        var finalYear = lunarYear
        if (lunarMonth >= 11 && diff < 4) finalYear--
        return intArrayOf(lunarDay, lunarMonth, finalYear, if (leap) 1 else 0)
    }

    private fun julianDay(day: Int, month: Int, year: Int): Int {
        var y = year
        var m = month
        if (m <= 2) { y--; m += 12 }
        val a = floor(y / 100.0).toInt()
        val b = 2 - a + floor(a / 4.0).toInt()
        return floor(365.25 * (y + 4716)).toInt() + floor(30.6001 * (m + 1)).toInt() + day + b - 1524
    }

    private fun jdToDate(jd: Int): LocalDate {
        val a = jd + 32044
        val b = (4 * a + 3) / 146097
        val c = a - 146097 * b / 4
        val d = (4 * c + 3) / 1461
        val e = c - 1461 * d / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + m / 10
        return LocalDate.of(year, month, day)
    }

    private fun newMoonDay(k: Int): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = Math.PI / 180.0
        var jd = 2415020.75933 + SYNODIC_MONTH * k + 0.0001178 * t2 - 0.000000155 * t3
        jd += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mp = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * m * dr)
        c += -0.4068 * sin(mp * dr) + 0.0161 * sin(2 * mp * dr) - 0.0004 * sin(3 * mp * dr)
        c += 0.0104 * sin(2 * f * dr) - 0.0051 * sin((m + mp) * dr) - 0.0074 * sin((m - mp) * dr)
        c += 0.0004 * sin((2 * f + m) * dr) - 0.0004 * sin((2 * f - m) * dr)
        c += -0.0006 * sin((2 * f + mp) * dr) + 0.0010 * sin((2 * f - mp) * dr)
        c += 0.0005 * sin((2 * mp + m) * dr)
        val delta = if (t < -11) 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t2 * t2
            else -0.000278 + 0.000265 * t + 0.000262 * t2
        return floor(jd + c - delta + 0.5 + TZ / 24.0).toInt()
    }

    private fun sunLongitude(dayNumber: Int): Int {
        val t = (dayNumber - 2451545.5 - TZ / 24.0) / 36525.0
        val t2 = t * t
        val dr = Math.PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t2 * t
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        val dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        val correction = dl + (0.019993 - 0.000101 * t) * sin(2 * dr * m) + 0.000290 * sin(3 * dr * m)
        var longitude = (l0 + correction) * dr
        longitude -= 2 * Math.PI * floor(longitude / (2 * Math.PI))
        return floor(longitude / Math.PI * 6).toInt()
    }

    private fun lunarMonth11(year: Int): Int {
        val off = julianDay(31, 12, year) - 2415021
        val k = floor(off / SYNODIC_MONTH).toInt()
        var nm = newMoonDay(k)
        if (sunLongitude(nm) >= 9) nm = newMoonDay(k - 1)
        return nm
    }

    private fun leapMonthOffset(a11: Int): Int {
        val k = floor(0.5 + (a11 - 2415021.076998695) / SYNODIC_MONTH).toInt()
        var last = 0
        var i = 1
        var arc = sunLongitude(newMoonDay(k + i))
        do {
            last = arc
            i++
            arc = sunLongitude(newMoonDay(k + i))
        } while (arc != last && i < 15)
        return i - 1
    }
}
