package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class GoodDayLookupTest {

    @Test fun readsTheSameValuesAsTheCalendar() {
        val date = LocalDate.of(2026, 12, 29)
        val info = GoodDayLookup.forDate(date)
        assertEquals(VietnameseLunarCalendar.fromSolar(date), info.lunar)
        assertEquals("Trừ", info.truc)
        assertTrue(info.isHoangDao)
        assertEquals(VietnameseAlmanac.solarTerm(date), info.solarTerm)
        assertEquals(VietnameseAlmanac.goodHours(date), info.goodHours)
    }

    @Test fun flagsAHacDaoDay() {
        val date = LocalDate.of(2026, 12, 28)
        val info = GoodDayLookup.forDate(date)
        assertFalse(info.isHoangDao)
        assertEquals("Kiến", info.truc)
        assertEquals("Hắc đạo", GoodDayLookup.qualityLabel(false))
        assertEquals("Tốt (hoàng đạo)", GoodDayLookup.qualityLabel(true))
    }

    @Test fun nextGoodDaysAreAfterTheGivenDateAndAllHoangDao() {
        val from = LocalDate.of(2026, 12, 28)
        val next = GoodDayLookup.nextGoodDays(from, 4)
        assertEquals(4, next.size)
        assertEquals(LocalDate.of(2026, 12, 29), next.first())
        next.forEach { date ->
            assertTrue("Ngày $date phải sau $from", date.isAfter(from))
            val lunar = VietnameseLunarCalendar.fromSolar(date)
            assertTrue(VietnameseAlmanac.isHoangDaoDay(lunar.month, date))
        }
        next.zipWithNext { first, second -> assertTrue(first.isBefore(second)) }
        assertTrue(ChronoUnit.DAYS.between(from, next.last()) <= 30)
    }

    @Test fun noGoodDaysRequestedGivesAnEmptyList() {
        assertTrue(GoodDayLookup.nextGoodDays(LocalDate.of(2026, 12, 28), 0).isEmpty())
    }
}
