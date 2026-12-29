package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class VietnameseLunarCalendarTest {
    @Test fun tet2024IsFirstLunarDay() {
        val lunar = VietnameseLunarCalendar.fromSolar(LocalDate.of(2024, 2, 10))
        assertEquals(1, lunar.day)
        assertEquals(1, lunar.month)
        assertEquals(2024, lunar.year)
        assertEquals(false, lunar.isLeapMonth)
    }
    @Test fun tet2025IsFirstLunarDay() {
        val lunar = VietnameseLunarCalendar.fromSolar(LocalDate.of(2025, 1, 29))
        assertEquals(1, lunar.day)
        assertEquals(1, lunar.month)
        assertEquals(2025, lunar.year)
    }
    @Test fun solarDaysAdvanceLunarDayWithinMonth() {
        val first = VietnameseLunarCalendar.fromSolar(LocalDate.of(2024, 2, 11))
        val second = VietnameseLunarCalendar.fromSolar(LocalDate.of(2024, 2, 12))
        assertEquals(first.day + 1, second.day)
    }
}
