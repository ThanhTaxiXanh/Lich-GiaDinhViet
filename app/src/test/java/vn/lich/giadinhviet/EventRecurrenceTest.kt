package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EventRecurrenceTest {

    @Test fun solarEventRepeatsEveryYear() {
        val event = FamilyEvent(title = "Sinh nhật An", date = "2020-03-15")
        val from = LocalDate.of(2026, 12, 29)
        assertEquals(LocalDate.of(2027, 3, 15), EventRecurrence.nextOccurrence(event, from))
        assertEquals(76L, EventRecurrence.daysUntil(event, from))
        assertTrue(EventRecurrence.occursOn(event, LocalDate.of(2028, 3, 15)))
        assertFalse(EventRecurrence.occursOn(event, LocalDate.of(2028, 3, 16)))
    }

    @Test fun leapDayFallsBackToTwentyEighthOfFebruary() {
        val event = FamilyEvent(title = "Kỷ niệm", date = "2020-02-29")
        val from = LocalDate.of(2027, 1, 1)
        assertEquals(LocalDate.of(2027, 2, 28), EventRecurrence.nextOccurrence(event, from))
        assertTrue(EventRecurrence.occursOn(event, LocalDate.of(2028, 2, 29)))
        assertTrue(EventRecurrence.occursOn(event, LocalDate.of(2027, 2, 28)))
    }

    @Test fun nonRepeatingEventDisappearsAfterItsDate() {
        val event = FamilyEvent(title = "Lễ giỗ", date = "2026-01-01", repeatYearly = false)
        assertNull(EventRecurrence.nextOccurrence(event, LocalDate.of(2026, 12, 29)))
        assertTrue(EventRecurrence.occursOn(event, LocalDate.of(2026, 1, 1)))
        assertFalse(EventRecurrence.occursOn(event, LocalDate.of(2027, 1, 1)))
    }

    @Test fun lunarEventFollowsLunarDayAndMonthEachYear() {
        // Giỗ ông: 15 tháng 7 âm lịch, anchored in 2020.
        val anchor = VietnameseLunarCalendar.toSolar(15, 7, 2020)
        assertNotNull(anchor)
        val event = FamilyEvent(
            title = "Giỗ ông",
            date = anchor.toString(),
            type = EventType.DEATH_ANNIVERSARY,
            isLunar = true
        )
        val from = LocalDate.of(2026, 12, 29)
        val occurrence = EventRecurrence.nextOccurrence(event, from)
        assertNotNull(occurrence)
        val lunar = VietnameseLunarCalendar.fromSolar(occurrence!!)
        assertEquals(15, lunar.day)
        assertEquals(7, lunar.month)
        assertEquals(2027, lunar.year)
        assertEquals(occurrence, VietnameseLunarCalendar.toSolar(15, 7, 2027))
        assertTrue(EventRecurrence.occursOn(event, occurrence))
        assertFalse(EventRecurrence.occursOn(event, occurrence.plusDays(1)))
    }

    @Test fun lunarEventDoesNotMatchLeapMonthDay() {
        // Lunar day 15 of month 2, anchored before the 2023 leap month.
        val anchor = VietnameseLunarCalendar.toSolar(15, 2, 2023)
        assertNotNull(anchor)
        val event = FamilyEvent(title = "Giỗ bà", date = anchor.toString(), isLunar = true)
        val leapMonthDay = VietnameseLunarCalendar.toSolar(15, 2, 2023, isLeapMonth = true)
        assertNotNull(leapMonthDay)
        assertTrue(EventRecurrence.occursOn(event, anchor!!))
        assertFalse(EventRecurrence.occursOn(event, leapMonthDay!!))
    }

    @Test fun lunarEventBeforeTetCountsToNextLunarYear() {
        // Tết 1/1 — an event anchored in 2024 must resolve to the next lunar year's Tết.
        val anchor = LocalDate.of(2024, 2, 10)
        val event = FamilyEvent(title = "Tết", date = anchor.toString(), isLunar = true)
        assertEquals(LocalDate.of(2027, 2, 6), EventRecurrence.nextOccurrence(event, LocalDate.of(2026, 12, 29)))
    }

    @Test fun codecKeepsLegacyEventsAndNewFields() {
        val legacy = "[{\"id\":\"abc\",\"title\":\"Sinh nhật mẹ\",\"date\":\"2026-05-01\"}]"
        val decodedLegacy = EventCodec.decode(legacy)
        assertEquals(1, decodedLegacy.size)
        assertEquals("abc", decodedLegacy[0].id)
        assertEquals(EventType.CUSTOM, decodedLegacy[0].type)
        assertEquals(false, decodedLegacy[0].isLunar)
        assertEquals(true, decodedLegacy[0].repeatYearly)
        // v0.1 events reminded on the day itself.
        assertEquals(listOf(0), decodedLegacy[0].remindDays)

        val stored = listOf(
            FamilyEvent(
                id = "id-1",
                title = "Giỗ cụ",
                date = "2026-12-28",
                type = EventType.DEATH_ANNIVERSARY,
                isLunar = true,
                repeatYearly = true,
                remindDays = listOf(7, 1, 0),
                note = "Cúng tại nhà thờ họ"
            )
        )
        val decoded = EventCodec.decode(EventCodec.encode(stored))
        assertEquals(stored, decoded)
    }

    @Test fun codecMigratesTheSingleLegacyReminderDay() {
        val legacy = "[{\"id\":\"abc\",\"title\":\"Giỗ bà\",\"date\":\"2026-05-01\",\"remindDaysBefore\":5}]"
        val decoded = EventCodec.decode(legacy)
        assertEquals(1, decoded.size)
        assertEquals(listOf(5), decoded[0].remindDays)
    }

    @Test fun codecKeepsSeveralMilestonesAndDropsInvalidOnes() {
        val json = "[{\"id\":\"abc\",\"title\":\"Giỗ bà\",\"date\":\"2026-05-01\",\"remindDays\":[7,1,0,99,-2,7]}]"
        val decoded = EventCodec.decode(json)
        assertEquals(1, decoded.size)
        assertEquals(listOf(7, 1, 0), decoded[0].remindDays)
    }

    @Test fun codecToleratesBrokenInput() {
        assertTrue(EventCodec.decode("not json").isEmpty())
        assertTrue(EventCodec.decode("[]").isEmpty())
        val missingTitle = "[{\"id\":\"x\",\"date\":\"2026-01-01\"}]"
        assertTrue(EventCodec.decode(missingTitle).isEmpty())
    }

    @Test fun lunarDayThirtyFallsBackToLastDayOfShortMonth() {
        // Find a lunar month that has 30 days in one year and only 29 in a later year.
        var anchor: LocalDate? = null
        var month = 0
        var shortYear = -1
        loop@ for (m in 1..12) {
            var fullYear = -1
            for (y in 2020..2040) {
                if (VietnameseLunarCalendar.toSolar(30, m, y) != null) {
                    if (fullYear < 0) fullYear = y
                } else if (fullYear > 0) {
                    anchor = VietnameseLunarCalendar.toSolar(30, m, fullYear)
                    month = m
                    shortYear = y
                    break@loop
                }
            }
        }
        assertNotNull(anchor)
        val expected = VietnameseLunarCalendar.toSolar(29, month, shortYear)
        assertNotNull(expected)
        val event = FamilyEvent(
            title = "Giỗ cụ",
            date = anchor!!.toString(),
            type = EventType.DEATH_ANNIVERSARY,
            isLunar = true
        )
        val from = expected!!.minusDays(20)
        assertEquals(expected, EventRecurrence.nextOccurrence(event, from))
        assertTrue(EventRecurrence.occursOn(event, expected))
        assertFalse(EventRecurrence.occursOn(event, expected.minusDays(1)))
    }
}
