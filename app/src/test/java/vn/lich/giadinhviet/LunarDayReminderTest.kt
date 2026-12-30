package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class LunarDayReminderTest {

    @Test fun labelsOnlyForRamAndMungMot() {
        assertEquals("Rằm", LunarDayReminder.labelFor(15))
        assertEquals("Mùng Một", LunarDayReminder.labelFor(1))
        assertNull(LunarDayReminder.labelFor(2))
        assertNull(LunarDayReminder.labelFor(14))
        assertNull(LunarDayReminder.labelFor(30))
    }

    @Test fun ordinaryDaysHaveNoTrigger() {
        // 29/12/2026 is lunar 21/11.
        assertNull(LunarDayReminder.triggerFor(LocalDate.of(2026, 12, 29), emptySet()))
    }

    @Test fun ramDayTriggersWithLunarDateAndSolarTerm() {
        val ramDate = VietnameseLunarCalendar.toSolar(15, 7, 2027)
        assertNotNull(ramDate)
        val trigger = LunarDayReminder.triggerFor(ramDate!!, emptySet())
        assertNotNull(trigger)
        assertEquals("Rằm", trigger!!.label)
        assertEquals(15, trigger.lunar.day)
        assertEquals(7, trigger.lunar.month)
        assertEquals(ramDate, trigger.date)
        assertEquals(VietnameseAlmanac.solarTerm(ramDate), trigger.solarTerm)
        assertEquals(LunarDayReminder.key(ramDate), trigger.key)
    }

    @Test fun mungMotOfTetTriggers() {
        val tet = LocalDate.of(2027, 2, 6)
        val trigger = LunarDayReminder.triggerFor(tet, emptySet())
        assertNotNull(trigger)
        assertEquals("Mùng Một", trigger!!.label)
        assertEquals(1, trigger.lunar.day)
        assertEquals(1, trigger.lunar.month)
    }

    @Test fun leapMonthFirstDayAlsoTriggers() {
        val leapDay = VietnameseLunarCalendar.toSolar(1, 2, 2023, isLeapMonth = true)
        assertNotNull(leapDay)
        val trigger = LunarDayReminder.triggerFor(leapDay!!, emptySet())
        assertNotNull(trigger)
        assertEquals("Mùng Một", trigger!!.label)
        assertEquals(true, trigger.lunar.isLeapMonth)
    }

    @Test fun alreadyNotifiedDayIsNotRepeated() {
        val ramDate = VietnameseLunarCalendar.toSolar(15, 7, 2027)!!
        val key = LunarDayReminder.key(ramDate)
        assertNull(LunarDayReminder.triggerFor(ramDate, setOf(key)))
        assertNotNull(LunarDayReminder.triggerFor(ramDate, emptySet()))
    }

    @Test fun eachMonthGetsItsOwnKey() {
        val first = LunarDayReminder.key(LocalDate.of(2027, 1, 1))
        val second = LunarDayReminder.key(LocalDate.of(2027, 2, 1))
        assertNotEquals(first, second)
    }

    @Test fun everyLunarMonthHasOneRamAndOneMungMot() {
        var date = LocalDate.of(2027, 1, 1)
        val ramDays = mutableListOf<LocalDate>()
        val firstDays = mutableListOf<LocalDate>()
        while (date.year == 2027) {
            when (LunarDayReminder.labelFor(VietnameseLunarCalendar.fromSolar(date).day)) {
                "Rằm" -> ramDays.add(date)
                "Mùng Một" -> firstDays.add(date)
            }
            date = date.plusDays(1)
        }
        // A solar year holds 12 or 13 lunar months.
        assertTrue(firstDays.size in 12..13)
        assertTrue(ramDays.size in 12..13)
        // Consecutive Rằm days are one lunar month apart.
        ramDays.zipWithNext().forEach { (a, b) ->
            val gap = ChronoUnit.DAYS.between(a, b)
            assertTrue(gap in 29L..30L)
        }
        // Each Rằm falls 14 days after the mùng Một of its lunar month.
        ramDays.forEach { ram ->
            val firstOfMonth = ram.minusDays(14)
            if (firstOfMonth.year == 2027) {
                assertTrue(firstDays.contains(firstOfMonth))
            }
        }
    }
}
