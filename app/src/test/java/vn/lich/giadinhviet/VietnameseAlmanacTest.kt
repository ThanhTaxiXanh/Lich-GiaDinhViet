package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VietnameseAlmanacTest {

    @Test fun goodHoursMatchReferenceCalendarDays() {
        // Bính Tý day of the design reference (28 Dec 2026)
        assertEquals(
            listOf("Tý", "Sửu", "Mão", "Ngọ", "Thân", "Dậu"),
            VietnameseAlmanac.goodHours(LocalDate.of(2026, 12, 28))
        )
        // Đinh Sửu day of the design reference (29 Dec 2026)
        assertEquals(
            listOf("Dần", "Mão", "Tỵ", "Thân", "Tuất", "Hợi"),
            VietnameseAlmanac.goodHours(LocalDate.of(2026, 12, 29))
        )
    }

    @Test fun goodHoursAlwaysGiveSixDistinctHours() {
        var date = LocalDate.of(2026, 1, 1)
        repeat(60) {
            val hours = VietnameseAlmanac.goodHours(date)
            assertEquals(6, hours.size)
            assertEquals(6, hours.toSet().size)
            date = date.plusDays(1)
        }
    }

    @Test fun solarTermsMatchKnownDates() {
        assertEquals("Đông chí", VietnameseAlmanac.solarTerm(LocalDate.of(2026, 12, 29)))
        assertEquals("Tiểu hàn", VietnameseAlmanac.solarTerm(LocalDate.of(2026, 1, 10)))
        assertEquals("Lập xuân", VietnameseAlmanac.solarTerm(LocalDate.of(2026, 2, 10)))
        assertEquals("Tiểu thử", VietnameseAlmanac.solarTerm(LocalDate.of(2026, 7, 10)))
        assertEquals("Thu phân", VietnameseAlmanac.solarTerm(LocalDate.of(2026, 9, 25)))
    }

    @Test fun tetCountdownMatchesReferenceCalendar() {
        assertEquals(39L, VietnameseAlmanac.daysToTet(LocalDate.of(2026, 12, 29)))
        assertEquals(40L, VietnameseAlmanac.daysToTet(LocalDate.of(2026, 12, 28)))
        assertEquals(0L, VietnameseAlmanac.daysToTet(LocalDate.of(2027, 2, 6)))
    }

    /** Solar term index of a day's local midnight, 0 = Xuân phân (0° of longitude). */
    private fun termIndexAt(date: LocalDate): Int =
        (VietnameseLunarCalendar.sunLongitudeDegrees(date) / 15.0).toInt()

    @Test fun solarTermChangesOnTheDayTheSunCrossesItsBoundary() {
        var date = LocalDate.of(2026, 1, 2)
        val end = LocalDate.of(2027, 1, 1)
        var changes = 0
        var lastChange: LocalDate? = null
        while (date.isBefore(end)) {
            val crossesToday = termIndexAt(date) != termIndexAt(date.plusDays(1))
            val shownChange = VietnameseAlmanac.solarTerm(date) != VietnameseAlmanac.solarTerm(date.minusDays(1))
            assertEquals("Ngày $date", crossesToday, shownChange)
            if (crossesToday) {
                changes++
                lastChange?.let { previous ->
                    val gap = java.time.temporal.ChronoUnit.DAYS.between(previous, date)
                    assertTrue("Khoảng cách tiết khí $gap ngày tại $date", gap in 13..17)
                }
                lastChange = date
            }
            date = date.plusDays(1)
        }
        assertTrue("Số lần đổi tiết khí trong năm: $changes", changes in 23..25)
    }

    @Test fun hoangDaoFollowsTrucCycle() {
        // Lunar month 11 has the month branch Tý; a Sửu day is Trực Trừ (hoàng đạo).
        assertTrue(VietnameseAlmanac.isHoangDaoDay(11, LocalDate.of(2026, 12, 29)))
        assertFalse(VietnameseAlmanac.isHoangDaoDay(11, LocalDate.of(2026, 12, 28)))
        assertEquals("Kiến", VietnameseAlmanac.truc(1, 2))
    }
}
