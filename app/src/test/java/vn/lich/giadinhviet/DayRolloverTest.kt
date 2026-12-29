package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class DayRolloverTest {

    @Test fun oneHourBeforeMidnightWaitsOneHour() {
        val now = LocalDateTime.of(2026, 12, 29, 23, 0, 0)
        assertEquals(3_600_000L, DayRollover.millisUntilNextMidnight(now))
    }

    @Test fun exactlyAtMidnightWaitsAFullDay() {
        val now = LocalDateTime.of(2026, 12, 29, 0, 0, 0)
        assertEquals(86_400_000L, DayRollover.millisUntilNextMidnight(now))
    }

    @Test fun lastMomentWaitsAtLeastOneSecond() {
        val now = LocalDateTime.of(2026, 12, 29, 23, 59, 59, 999_000_000)
        assertEquals(DayRollover.MIN_WAIT_MILLIS, DayRollover.millisUntilNextMidnight(now))
    }

    @Test fun monthEndRollsIntoTheFirstOfTheNextMonth() {
        val now = LocalDateTime.of(2026, 12, 31, 23, 30, 0)
        assertEquals(1_800_000L, DayRollover.millisUntilNextMidnight(now))
    }
}
