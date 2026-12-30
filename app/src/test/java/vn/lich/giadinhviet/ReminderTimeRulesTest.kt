package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ReminderTimeRulesTest {

    @Test fun labelPadsHourAndMinute() {
        assertEquals("07:00", ReminderTimeRules.label(7, 0))
        assertEquals("00:05", ReminderTimeRules.label(0, 5))
        assertEquals("23:59", ReminderTimeRules.label(23, 59))
    }

    @Test fun labelClampsOutOfRangeValues() {
        assertEquals("00:59", ReminderTimeRules.label(-3, 99))
        assertEquals("23:00", ReminderTimeRules.label(30, -1))
    }

    @Test fun defaultTimeIsSevenInTheMorning() {
        assertEquals(
            LocalDateTime.of(2027, 2, 6, 7, 0),
            ReminderTimeRules.dueAt(LocalDateTime.of(2027, 2, 6, 18, 30), 7, 0)
        )
    }

    @Test fun earlyMorningIsNotDueBeforeChosenTime() {
        val now = LocalDateTime.of(2027, 2, 6, 6, 59, 59)
        assertFalse(ReminderTimeRules.isDue(now, 7, 0))
    }

    @Test fun exactChosenTimeIsDue() {
        val now = LocalDateTime.of(2027, 2, 6, 7, 0)
        assertTrue(ReminderTimeRules.isDue(now, 7, 0))
    }

    @Test fun laterInTheDayIsDue() {
        val now = LocalDateTime.of(2027, 2, 6, 18, 30)
        assertTrue(ReminderTimeRules.isDue(now, 7, 0))
    }

    @Test fun waitUntilDueIsPositiveBeforeAndZeroAfter() {
        val before = LocalDateTime.of(2027, 2, 6, 6, 45)
        assertEquals(15 * 60 * 1000L, ReminderTimeRules.millisUntilDue(before, 7, 0))
        val after = LocalDateTime.of(2027, 2, 6, 9, 0)
        assertEquals(0L, ReminderTimeRules.millisUntilDue(after, 7, 0))
    }

    @Test fun waitUntilDueHandlesLateEveningChoice() {
        val now = LocalDateTime.of(2027, 12, 31, 23, 30)
        assertEquals(29 * 60 * 1000L, ReminderTimeRules.millisUntilDue(now, 23, 59))
    }
}
