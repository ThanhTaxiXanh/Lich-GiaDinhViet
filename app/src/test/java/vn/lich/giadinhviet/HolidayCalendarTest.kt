package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HolidayCalendarTest {

    @Test fun solarHolidaysAreOnTheirFixedDates() {
        val entries = HolidayCalendar.forYear(2027)
        fun holiday(day: Int, month: Int, name: String) =
            entries.firstOrNull { it.solar == LocalDate.of(2027, month, day) && it.name == name }

        assertNotNull(holiday(1, 1, "Tết Dương lịch"))
        assertNotNull(holiday(30, 4, "Ngày Giải phóng miền Nam"))
        assertNotNull(holiday(1, 5, "Ngày Quốc tế Lao động"))
        assertNotNull(holiday(2, 9, "Quốc khánh"))
        assertNotNull(holiday(20, 11, "Ngày Nhà giáo Việt Nam"))
        assertTrue(entries.filter { !it.isLunarObservance }.all { it.name.isNotBlank() })
    }

    @Test fun lunarObservancesAreResolvedThroughTheCalendarEngine() {
        val entries = HolidayCalendar.forYear(2027)
        val tet = entries.firstOrNull { it.name == "Tết Nguyên Đán" }
        assertNotNull(tet)
        assertEquals(LocalDate.of(2027, 2, 6), tet!!.solar)
        assertEquals(1, tet.lunar.day)
        assertEquals(1, tet.lunar.month)
        assertEquals(2027, tet.lunar.year)
        assertTrue(tet.isLunarObservance)

        val ancestors = entries.firstOrNull { it.name == "Giỗ Tổ Hùng Vương" }
        assertNotNull(ancestors)
        assertEquals(VietnameseLunarCalendar.toSolar(10, 3, 2027), ancestors!!.solar)
        assertEquals(10, ancestors.lunar.day)
        assertEquals(3, ancestors.lunar.month)

        val midAutumn = entries.firstOrNull { it.name == "Tết Trung thu" }
        assertNotNull(midAutumn)
        assertEquals(15, midAutumn!!.lunar.day)
        assertEquals(8, midAutumn.lunar.month)

        val kitchenGod = entries.firstOrNull { it.name == "Ông Táo chầu trời" }
        assertNotNull(kitchenGod)
        assertEquals(23, kitchenGod!!.lunar.day)
        assertEquals(12, kitchenGod.lunar.month)
        assertEquals(2027, kitchenGod.solar.year)
    }

    @Test fun lunarDatesShownMatchTheEngineForEveryEntry() {
        listOf(2026, 2027, 2030).forEach { year ->
            HolidayCalendar.forYear(year).forEach { entry ->
                val lunar = VietnameseLunarCalendar.fromSolar(entry.solar)
                assertEquals(lunar.day, entry.lunar.day)
                assertEquals(lunar.month, entry.lunar.month)
                assertEquals(lunar.year, entry.lunar.year)
                assertEquals(year, entry.solar.year)
            }
        }
    }

    @Test fun entriesAreSortedAndUnique() {
        val entries = HolidayCalendar.forYear(2027)
        assertTrue(entries.size > 15)
        assertEquals(entries, entries.sortedBy { it.solar })
        val keys = entries.map { it.solar to it.name }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test fun monthFilterReturnsOnlyThatMonth() {
        val february = HolidayCalendar.forMonth(2027, 2)
        assertTrue(february.isNotEmpty())
        assertTrue(february.all { it.solar.monthValue == 2 })
        assertTrue(february.any { it.name == "Tết Nguyên Đán" })

        val april = HolidayCalendar.forMonth(2027, 4)
        assertTrue(april.any { it.name == "Ngày Giải phóng miền Nam" })
        assertFalse(april.any { it.solar.monthValue != 4 })
    }

    @Test fun outOfRangeYearsReturnNoEntries() {
        assertTrue(HolidayCalendar.forYear(1800).isEmpty())
        assertTrue(HolidayCalendar.forYear(2200).isEmpty())
        assertTrue(HolidayCalendar.forMonth(1800, 1).isEmpty())
    }
}
