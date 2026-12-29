package vn.lich.giadinhviet

import java.time.LocalDate

/** A red-letter day of the year with both its solar and lunar dates. */
data class HolidayEntry(
    val solar: LocalDate,
    val lunar: LunarDate,
    val name: String,
    val isLunarObservance: Boolean
)

/**
 * Red-letter days and traditional observances of a solar year.
 *
 * Solar holidays have fixed day/month. Traditional observances are given as a
 * lunar day and month and resolved through [VietnameseLunarCalendar] for each
 * lunar year, so they always land on the correct solar date (for example the
 * 23rd of the twelfth lunar month falls in January of the following solar year).
 */
object HolidayCalendar {
    val SUPPORTED_YEARS = 1900..2100

    private data class SolarRule(val day: Int, val month: Int, val name: String)
    private data class LunarRule(val day: Int, val month: Int, val name: String)

    private val solarRules = listOf(
        SolarRule(1, 1, "Tết Dương lịch"),
        SolarRule(3, 2, "Ngày thành lập Đảng Cộng sản Việt Nam"),
        SolarRule(8, 3, "Ngày Quốc tế Phụ nữ"),
        SolarRule(26, 3, "Ngày thành lập Đoàn Thanh niên"),
        SolarRule(30, 4, "Ngày Giải phóng miền Nam"),
        SolarRule(1, 5, "Ngày Quốc tế Lao động"),
        SolarRule(19, 5, "Ngày sinh Chủ tịch Hồ Chí Minh"),
        SolarRule(1, 6, "Ngày Quốc tế Thiếu nhi"),
        SolarRule(27, 7, "Ngày Thương binh - Liệt sĩ"),
        SolarRule(19, 8, "Ngày Cách mạng Tháng Tám"),
        SolarRule(2, 9, "Quốc khánh"),
        SolarRule(20, 10, "Ngày Phụ nữ Việt Nam"),
        SolarRule(20, 11, "Ngày Nhà giáo Việt Nam"),
        SolarRule(22, 12, "Ngày thành lập Quân đội Nhân dân Việt Nam")
    )

    private val lunarRules = listOf(
        LunarRule(1, 1, "Tết Nguyên Đán"),
        LunarRule(15, 1, "Rằm tháng Giêng"),
        LunarRule(10, 3, "Giỗ Tổ Hùng Vương"),
        LunarRule(15, 4, "Phật Đản"),
        LunarRule(5, 5, "Tết Đoan Ngọ"),
        LunarRule(15, 7, "Vu lan báo hiếu"),
        LunarRule(15, 8, "Tết Trung thu"),
        LunarRule(23, 12, "Ông Táo chầu trời")
    )

    fun forYear(year: Int): List<HolidayEntry> {
        if (year !in SUPPORTED_YEARS) return emptyList()
        val entries = mutableListOf<HolidayEntry>()

        solarRules.forEach { rule ->
            val date = runCatching { LocalDate.of(year, rule.month, rule.day) }.getOrNull()
                ?: return@forEach
            entries.add(
                HolidayEntry(
                    solar = date,
                    lunar = VietnameseLunarCalendar.fromSolar(date),
                    name = rule.name,
                    isLunarObservance = false
                )
            )
        }

        lunarRules.forEach { rule ->
            for (lunarYear in (year - 1)..(year + 1)) {
                val solar = VietnameseLunarCalendar.toSolar(rule.day, rule.month, lunarYear) ?: continue
                if (solar.year != year) continue
                entries.add(
                    HolidayEntry(
                        solar = solar,
                        lunar = VietnameseLunarCalendar.fromSolar(solar),
                        name = rule.name,
                        isLunarObservance = true
                    )
                )
            }
        }

        return entries
            .distinctBy { it.solar to it.name }
            .sortedWith(compareBy({ it.solar }, { it.name }))
    }

    fun forMonth(year: Int, month: Int): List<HolidayEntry> =
        forYear(year).filter { it.solar.monthValue == month }
}
