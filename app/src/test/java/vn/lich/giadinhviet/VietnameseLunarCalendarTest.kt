package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test fun referenceDate2026December29MatchesVietnameseCalendar() {
        val lunar = VietnameseLunarCalendar.fromSolar(LocalDate.of(2026, 12, 29))
        assertEquals(21, lunar.day)
        assertEquals(11, lunar.month)
        assertEquals(2026, lunar.year)
        assertEquals("Bính Ngọ", lunar.canChiYear)
        assertEquals("Đinh Sửu", lunar.canChiDay)
        assertEquals(false, lunar.isLeapMonth)
    }

    @Test fun solarDaysAdvanceLunarDayWithinMonth() {
        val first = VietnameseLunarCalendar.fromSolar(LocalDate.of(2024, 2, 11))
        val second = VietnameseLunarCalendar.fromSolar(LocalDate.of(2024, 2, 12))
        assertEquals(first.day + 1, second.day)
    }

    @Test fun tetNguyenDanVectorYears() {
        val expected = mapOf(
            2023 to LocalDate.of(2023, 1, 22),
            2024 to LocalDate.of(2024, 2, 10),
            2025 to LocalDate.of(2025, 1, 29),
            2026 to LocalDate.of(2026, 2, 17),
            2027 to LocalDate.of(2027, 2, 6),
            2028 to LocalDate.of(2028, 1, 26)
        )
        expected.forEach { (lunarYear, solar) ->
            val lunar = VietnameseLunarCalendar.fromSolar(solar)
            assertEquals("Tết $lunarYear day", 1, lunar.day)
            assertEquals("Tết $lunarYear month", 1, lunar.month)
            assertEquals("Tết $lunarYear year", lunarYear, lunar.year)
            assertFalse("Tết $lunarYear not leap", lunar.isLeapMonth)
            assertEquals("Tết $lunarYear back to solar", solar, VietnameseLunarCalendar.toSolar(1, 1, lunarYear))
        }
    }

    @Test fun designReferenceLunarToSolar() {
        assertEquals(LocalDate.of(2026, 12, 28), VietnameseLunarCalendar.toSolar(20, 11, 2026))
        assertEquals(LocalDate.of(2026, 12, 29), VietnameseLunarCalendar.toSolar(21, 11, 2026))
        assertEquals("Bính Tý", VietnameseLunarCalendar.fromSolar(LocalDate.of(2026, 12, 28)).canChiDay)
    }

    @Test fun leapMonth2023SecondMonth() {
        val start = LocalDate.of(2023, 3, 22)
        val lunar = VietnameseLunarCalendar.fromSolar(start)
        assertEquals(1, lunar.day)
        assertEquals(2, lunar.month)
        assertEquals(2023, lunar.year)
        assertTrue(lunar.isLeapMonth)
        assertEquals(start, VietnameseLunarCalendar.toSolar(1, 2, 2023, isLeapMonth = true))
        assertEquals(LocalDate.of(2023, 2, 20), VietnameseLunarCalendar.toSolar(1, 2, 2023))
    }

    @Test fun leapMonthsAppearOnlyInLunarLeapYears() {
        val leapDays2023 = lunarLeapDays(2023)
        val leapDays2024 = lunarLeapDays(2024)
        val leapDays2025 = lunarLeapDays(2025)
        val leapDays2026 = lunarLeapDays(2026)
        assertTrue(leapDays2023.size in 29..30)
        assertTrue(leapDays2024.isEmpty())
        assertTrue(leapDays2025.size in 29..30)
        assertTrue(leapDays2026.isEmpty())
        // Every leap day converts back to itself.
        (leapDays2023 + leapDays2025).forEach { date ->
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            assertEquals(date, VietnameseLunarCalendar.toSolar(lunar.day, lunar.month, lunar.year, lunar.isLeapMonth))
        }
    }

    @Test fun invalidLunarDatesReturnNull() {
        assertNull(VietnameseLunarCalendar.toSolar(31, 1, 2026))
        assertNull(VietnameseLunarCalendar.toSolar(0, 1, 2026))
        assertNull(VietnameseLunarCalendar.toSolar(1, 13, 2026))
        assertNull(VietnameseLunarCalendar.toSolar(1, 2, 2024, isLeapMonth = true))
    }

    @Test fun fromSolarAndToSolarRoundTripOverDecades() {
        var date = LocalDate.of(2015, 1, 1)
        val end = LocalDate.of(2040, 12, 31)
        var checked = 0
        while (!date.isAfter(end)) {
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            val back = VietnameseLunarCalendar.toSolar(lunar.day, lunar.month, lunar.year, lunar.isLeapMonth)
            assertNotNull("No solar date for $date (lunar ${lunar.day}/${lunar.month}/${lunar.year})", back)
            assertEquals("Round trip failed for $date", date, back)
            assertTrue(lunar.day in 1..30)
            assertTrue(lunar.month in 1..12)
            checked++
            date = date.plusDays(1)
        }
        assertTrue(checked > 9000)
    }

    @Test fun lunarDayStaysWithinMonthBoundaries() {
        var date = LocalDate.of(2026, 1, 1)
        var previousDay = 0
        while (date.year == 2026) {
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            if (previousDay != 0) {
                assertTrue(
                    "Lunar day jumped unexpectedly on $date: $previousDay -> ${lunar.day}",
                    lunar.day == previousDay + 1 ||
                        ((previousDay == 29 || previousDay == 30) && lunar.day == 1)
                )
            }
            previousDay = lunar.day
            date = date.plusDays(1)
        }
    }

    @Test fun canChiYearFollowsSixtyYearCycle() {
        assertEquals("Quý Mão", VietnameseLunarCalendar.fromSolar(LocalDate.of(2023, 6, 1)).canChiYear)
        assertEquals("Giáp Thìn", VietnameseLunarCalendar.fromSolar(LocalDate.of(2024, 6, 1)).canChiYear)
        assertEquals("Ất Tỵ", VietnameseLunarCalendar.fromSolar(LocalDate.of(2025, 6, 1)).canChiYear)
        assertEquals("Bính Ngọ", VietnameseLunarCalendar.fromSolar(LocalDate.of(2026, 6, 1)).canChiYear)
        assertEquals("Đinh Mùi", VietnameseLunarCalendar.fromSolar(LocalDate.of(2027, 6, 1)).canChiYear)
    }

    @Test fun canChiDayAdvancesEveryDay() {
        var date = LocalDate.of(2026, 12, 20)
        var previous = VietnameseLunarCalendar.fromSolar(date).canChiDay
        repeat(20) {
            date = date.plusDays(1)
            val current = VietnameseLunarCalendar.fromSolar(date).canChiDay
            assertTrue("Can Chi day must change daily", current != previous)
            previous = current
        }
    }

    private fun lunarLeapDays(year: Int): List<LocalDate> {
        val days = mutableListOf<LocalDate>()
        var date = LocalDate.of(year, 1, 1)
        while (date.year == year) {
            if (VietnameseLunarCalendar.fromSolar(date).isLeapMonth) days.add(date)
            date = date.plusDays(1)
        }
        return days
    }
}
