package vn.lich.giadinhviet

import java.time.Duration
import java.time.LocalDateTime

/** Timing helper that lets an open app roll the calendar over to the next day at midnight. */
object DayRollover {

    /** Milliseconds from [now] until the next local midnight, at least one second. */
    fun millisUntilNextMidnight(now: LocalDateTime): Long {
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(MIN_WAIT_MILLIS)
    }

    const val MIN_WAIT_MILLIS = 1_000L
}
