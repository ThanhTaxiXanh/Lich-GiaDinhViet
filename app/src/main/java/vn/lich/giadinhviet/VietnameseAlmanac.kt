package vn.lich.giadinhviet

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Vietnamese almanac values derived from the lunar date:
 * - the 24 solar terms (tiết khí),
 * - the 12 Trực day-quality cycle used for hoàng đạo / hắc đạo,
 * - the widely used giờ hoàng đạo (auspicious hours) table,
 * - the countdown to Tết Nguyên Đán.
 *
 * Only calculations with a documented, verifiable rule are exposed here.
 */
object VietnameseAlmanac {

    private val solarTerms = listOf(
        "Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng",
        "Hạ chí", "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ",
        "Thu phân", "Hàn lộ", "Sương giáng", "Lập đông", "Tiểu tuyết", "Đại tuyết",
        "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập"
    )

    /** 12 Trực, index 0 = Kiến. */
    private val trucNames = listOf(
        "Kiến", "Trừ", "Mãn", "Bình", "Định", "Chấp", "Phá", "Nguy", "Thành", "Thu", "Khai", "Bế"
    )
    private val hoangDaoTruc = setOf(1, 4, 5, 8, 10) // Trừ, Định, Chấp, Thành, Khai

    /**
     * Giờ hoàng đạo for a day whose Earthly Branch is index 0 (Tý):
     * Tý, Sửu, Mão, Ngọ, Thân, Dậu. The set rotates by two hours for each
     * following day branch, the table printed in Vietnamese almanacs.
     */
    private val goodHoursBase = intArrayOf(0, 1, 3, 6, 8, 9)

    /**
     * The solar term (tiết khí) in effect on the given date. The sun crosses a
     * term boundary at a precise instant; printed almanacs show the new term on
     * the day that instant falls on, so a day during which the boundary is
     * crossed takes the term that begins on it.
     */
    fun solarTerm(date: LocalDate): String {
        val startIndex = solarTermIndex(VietnameseLunarCalendar.sunLongitudeDegrees(date))
        val endIndex = solarTermIndex(VietnameseLunarCalendar.sunLongitudeDegrees(date.plusDays(1)))
        return solarTerms[if (endIndex != startIndex) endIndex else startIndex]
    }

    private fun solarTermIndex(longitude: Double): Int =
        Math.floorMod((longitude / 15.0).toInt(), 24)

    /** Trực of the lunar day, following the month-branch rule. */
    fun truc(lunarMonth: Int, dayChiIndex: Int): String {
        val monthBranch = (lunarMonth + 1) % 12
        val index = Math.floorMod(dayChiIndex - monthBranch, 12)
        return trucNames[index]
    }

    /** Hoàng đạo days are the Trực Trừ, Định, Chấp, Thành and Khai. */
    fun isHoangDaoDay(lunarMonth: Int, date: LocalDate): Boolean {
        val monthBranch = (lunarMonth + 1) % 12
        val index = Math.floorMod(VietnameseLunarCalendar.dayChiIndex(date) - monthBranch, 12)
        return index in hoangDaoTruc
    }

    /** Auspicious hours (giờ hoàng đạo) for the given day. */
    fun goodHours(date: LocalDate): List<String> {
        val shift = (2 * VietnameseLunarCalendar.dayChiIndex(date)) % 12
        return goodHoursBase
            .map { Math.floorMod(it + shift, 12) }
            .sorted()
            .map { VietnameseLunarCalendar.chis[it] }
    }

    /** Solar date of Tết Nguyên Đán (lunar 1/1) of the given lunar year. */
    fun tetOfLunarYear(lunarYear: Int): LocalDate? =
        VietnameseLunarCalendar.toSolar(1, 1, lunarYear)

    /** Number of days until the next Tết Nguyên Đán (0 on Tết day), or -1 if not computable. */
    fun daysToTet(date: LocalDate): Long {
        val lunarYear = VietnameseLunarCalendar.fromSolar(date).year
        val currentTet = tetOfLunarYear(lunarYear)
        val nextTet = if (currentTet != null && !date.isAfter(currentTet)) currentTet
            else tetOfLunarYear(lunarYear + 1)
        return nextTet?.let { ChronoUnit.DAYS.between(date, it) } ?: -1L
    }
}
