package vn.lich.giadinhviet

import java.time.LocalDate

/** Readings of one day used by the "Tra cứu ngày tốt" tool. */
data class GoodDayInfo(
    val date: LocalDate,
    val lunar: LunarDate,
    val truc: String,
    val isHoangDao: Boolean,
    val solarTerm: String,
    val goodHours: List<String>
)

/**
 * Day-quality lookup built only on the almanac rules the app already uses for
 * the tờ lịch (Trực cycle and giờ hoàng đạo), so the tool never disagrees with
 * the calendar it is part of.
 */
object GoodDayLookup {

    fun forDate(date: LocalDate): GoodDayInfo {
        val lunar = VietnameseLunarCalendar.fromSolar(date)
        return GoodDayInfo(
            date = date,
            lunar = lunar,
            truc = VietnameseAlmanac.truc(lunar.month, VietnameseLunarCalendar.dayChiIndex(date)),
            isHoangDao = VietnameseAlmanac.isHoangDaoDay(lunar.month, date),
            solarTerm = VietnameseAlmanac.solarTerm(date),
            goodHours = VietnameseAlmanac.goodHours(date)
        )
    }

    /** The next [count] hoàng đạo days after [from], in date order. */
    fun nextGoodDays(from: LocalDate, count: Int = 4): List<LocalDate> {
        if (count <= 0) return emptyList()
        val days = mutableListOf<LocalDate>()
        var date = from.plusDays(1)
        // Every Trực cycle of twelve days holds five hoàng đạo days, so a
        // couple of cycles is always enough for a handful of results.
        repeat(60) {
            if (days.size >= count) return days
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            if (VietnameseAlmanac.isHoangDaoDay(lunar.month, date)) days.add(date)
            date = date.plusDays(1)
        }
        return days
    }

    /** "Tốt (hoàng đạo)" or "Hắc đạo" for the day, as shown by Vietnamese almanacs. */
    fun qualityLabel(isHoangDao: Boolean): String =
        if (isHoangDao) "Tốt (hoàng đạo)" else "Hắc đạo"
}
