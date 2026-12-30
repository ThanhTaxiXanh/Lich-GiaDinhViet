package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateToolsTest {

    @Test fun solarToLunarMatchesReferenceDay() {
        val lunar = DateTools.solarToLunar(28, 12, 2026)
        assertNotNull(lunar)
        assertEquals(20, lunar!!.day)
        assertEquals(11, lunar.month)
        assertEquals(2026, lunar.year)
        assertEquals("Bính Tý", lunar.canChiDay)
        assertEquals("Bính Ngọ", lunar.canChiYear)
    }

    @Test fun solarToLunarRejectsInvalidInput() {
        assertNull(DateTools.solarToLunar(29, 2, 2026))
        assertNull(DateTools.solarToLunar(31, 4, 2026))
        assertNull(DateTools.solarToLunar(1, 1, 1700))
        assertNull(DateTools.solarToLunar(1, 1, 2200))
        assertNotNull(DateTools.solarToLunar(29, 2, 2024))
    }

    @Test fun lunarToSolarMatchesEngine() {
        assertEquals(LocalDate.of(2026, 12, 28), DateTools.lunarToSolar(20, 11, 2026))
        assertEquals(LocalDate.of(2023, 3, 22), DateTools.lunarToSolar(1, 2, 2023, isLeapMonth = true))
    }

    @Test fun lunarToSolarRejectsImpossibleDates() {
        assertNull(DateTools.lunarToSolar(31, 1, 2026))
        assertNull(DateTools.lunarToSolar(15, 2, 2024, isLeapMonth = true))
        assertNull(DateTools.lunarToSolar(0, 1, 2026))
        assertNull(DateTools.lunarToSolar(1, 13, 2026))
    }

    @Test fun conversionRoundTripsThroughBothDirections() {
        val solar = DateTools.solarDate(29, 12, 2026)
        assertNotNull(solar)
        val lunar = DateTools.solarToLunar(29, 12, 2026)
        assertNotNull(lunar)
        assertEquals(solar, DateTools.lunarToSolar(lunar!!.day, lunar.month, lunar.year, lunar.isLeapMonth))
    }

    @Test fun dayDistanceIsAbsolute() {
        val first = LocalDate.of(2026, 12, 29)
        val second = LocalDate.of(2027, 2, 6)
        assertEquals(39L, DateTools.daysBetween(first, second))
        assertEquals(39L, DateTools.daysBetween(second, first))
        assertEquals(0L, DateTools.daysBetween(first, first))
    }

    @Test fun yearCanChiFollowsSixtyYearCycle() {
        assertEquals("Giáp Tý", DateTools.yearCanChi(1984))
        assertEquals("Canh Ngọ", DateTools.yearCanChi(1990))
        assertEquals("Canh Thìn", DateTools.yearCanChi(2000))
        assertEquals("Giáp Thìn", DateTools.yearCanChi(2024))
        assertEquals("Bính Ngọ", DateTools.yearCanChi(2026))
        assertNull(DateTools.yearCanChi(1700))
        assertNull(DateTools.yearCanChi(2200))
    }

    @Test fun lunarLookupUsesTheSameCanChiYearAsTheCalendar() {
        val lunar = DateTools.solarToLunar(29, 12, 2026)
        assertNotNull(lunar)
        assertEquals(lunar!!.canChiYear, DateTools.yearCanChi(lunar.year))
        assertEquals("Đinh Sửu", lunar.canChiDay)
    }

    @Test fun lunarAnchorMatchesTheEngineWhenTheDayExists() {
        assertEquals(
            VietnameseLunarCalendar.toSolar(15, 7, 2027),
            DateTools.lunarAnchor(15, 7, 2027)
        )
        assertNull(DateTools.lunarAnchor(31, 7, 2027))
        assertNull(DateTools.lunarAnchor(0, 7, 2027))
    }

    @Test fun lunarAnchorFindsADayThirtyYearForAShortMonth() {
        // Find a lunar year whose month 4 has only 29 days.
        var shortYear = -1
        for (year in 2020..2040) {
            if (VietnameseLunarCalendar.toSolar(30, 4, year) == null) {
                shortYear = year
                break
            }
        }
        assertTrue(shortYear > 0)
        val anchor = DateTools.lunarAnchor(30, 4, shortYear)
        assertNotNull(anchor)
        val lunar = VietnameseLunarCalendar.fromSolar(anchor!!)
        assertEquals(30, lunar.day)
        assertEquals(4, lunar.month)
        // The anchor is taken from another year where the month has 30 days.
        assertTrue(lunar.year != shortYear)
    }
}
