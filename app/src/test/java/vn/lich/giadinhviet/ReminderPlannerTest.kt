package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderPlannerTest {

    private val birthday = FamilyEvent(
        id = "birthday-1",
        title = "Sinh nhật An",
        date = "2020-03-15",
        type = EventType.BIRTHDAY,
        remindDays = listOf(7, 1, 0)
    )

    @Test fun triggersOnlyOnTheChosenMilestones() {
        assertEquals(1, ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 8), listOf(birthday)).size)
        assertEquals(1, ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 14), listOf(birthday)).size)
        assertEquals(1, ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 15), listOf(birthday)).size)
        assertEquals(0, ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 13), listOf(birthday)).size)
        assertEquals(0, ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 16), listOf(birthday)).size)
    }

    @Test fun triggerCarriesEventOccurrenceAndMilestone() {
        val triggers = ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 8), listOf(birthday))
        val trigger = triggers.single()
        assertEquals("Sinh nhật An", trigger.event.title)
        assertEquals(LocalDate.of(2027, 3, 15), trigger.occurrence)
        assertEquals(7, trigger.daysBefore)
        assertEquals(ReminderPlanner.key("birthday-1", LocalDate.of(2027, 3, 15), 7), trigger.key)
    }

    @Test fun eventWithoutMilestonesNeverTriggers() {
        val silent = birthday.copy(remindDays = emptyList())
        assertTrue(ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 15), listOf(silent)).isEmpty())
    }

    @Test fun alreadyNotifiedMilestoneIsNotSentAgain() {
        val day = LocalDate.of(2027, 3, 8)
        val triggers = ReminderPlanner.triggersFor(day, listOf(birthday))
        val notified = setOf(triggers.single().key)
        assertTrue(ReminderPlanner.pendingTriggers(day, listOf(birthday), notified).isEmpty())
        assertTrue(ReminderPlanner.pendingTriggers(day, listOf(birthday), emptySet()).isNotEmpty())
    }

    @Test fun nextYearsOccurrenceRemindsAgain() {
        val day = LocalDate.of(2028, 3, 8)
        val keyThisYear = ReminderPlanner.key("birthday-1", LocalDate.of(2027, 3, 15), 7)
        val pending = ReminderPlanner.pendingTriggers(day, listOf(birthday), setOf(keyThisYear))
        assertEquals(1, pending.size)
        assertEquals(LocalDate.of(2028, 3, 15), pending.single().occurrence)
    }

    @Test fun lunarEventMilestonesFollowTheLunarOccurrence() {
        val anchor = VietnameseLunarCalendar.toSolar(15, 7, 2020)!!
        val gio = FamilyEvent(
            id = "gio-1",
            title = "Giỗ ông",
            date = anchor.toString(),
            type = EventType.DEATH_ANNIVERSARY,
            isLunar = true,
            remindDays = listOf(3, 0)
        )
        val occurrence = VietnameseLunarCalendar.toSolar(15, 7, 2027)!!
        assertEquals(1, ReminderPlanner.triggersFor(occurrence.minusDays(3), listOf(gio)).size)
        assertEquals(1, ReminderPlanner.triggersFor(occurrence, listOf(gio)).size)
        assertEquals(0, ReminderPlanner.triggersFor(occurrence.minusDays(2), listOf(gio)).size)
    }

    @Test fun oneOffEventOnlyRemindsBeforeItsDate() {
        val oneOff = FamilyEvent(
            id = "one-off",
            title = "Lễ giỗ",
            date = "2027-05-10",
            repeatYearly = false,
            remindDays = listOf(1, 0)
        )
        assertEquals(1, ReminderPlanner.triggersFor(LocalDate.of(2027, 5, 9), listOf(oneOff)).size)
        assertEquals(1, ReminderPlanner.triggersFor(LocalDate.of(2027, 5, 10), listOf(oneOff)).size)
        assertTrue(ReminderPlanner.triggersFor(LocalDate.of(2027, 5, 11), listOf(oneOff)).isEmpty())
        assertTrue(ReminderPlanner.triggersFor(LocalDate.of(2028, 5, 9), listOf(oneOff)).isEmpty())
    }

    @Test fun severalEventsOnTheSameDayAreAllListed() {
        val other = FamilyEvent(id = "b-2", title = "Giỗ bà", date = "2020-03-15", remindDays = listOf(0))
        val triggers = ReminderPlanner.triggersFor(LocalDate.of(2027, 3, 15), listOf(other, birthday))
        assertEquals(2, triggers.size)
    }
}
