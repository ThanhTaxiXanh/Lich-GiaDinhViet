package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DayNoteRulesTest {

    private val date = LocalDate.of(2026, 12, 29)

    @Test fun trimsAndKeepsShortNotes() {
        assertEquals("Đi chợ Tết", DayNoteRules.normalize("  Đi chợ Tết \n"))
    }

    @Test fun emptyOrBlankNoteRemovesIt() {
        assertNull(DayNoteRules.normalize(""))
        assertNull(DayNoteRules.normalize("   \n  "))
    }

    @Test fun longNoteIsCutToTheLimit() {
        val longText = "a".repeat(DayNoteRules.MAX_LENGTH + 50)
        val normalized = DayNoteRules.normalize(longText)
        assertEquals(DayNoteRules.MAX_LENGTH, normalized?.length)
    }

    @Test fun calendarDataCarriesTheDayNote() {
        val data = CalendarDataProvider.build(date, emptyList(), emptyList(), dayNote = "Thắp hương ông")
        assertEquals("Thắp hương ông", data.dayNote)

        val withoutNote = CalendarDataProvider.build(date, emptyList(), emptyList())
        assertNull(withoutNote.dayNote)
    }

    @Test fun dayNoteDoesNotChangeTheOtherCalendarData() {
        val events = listOf(FamilyEvent(title = "Giỗ ông", date = "2026-12-29"))
        val plain = CalendarDataProvider.build(date, events, emptyList())
        val withNote = CalendarDataProvider.build(date, events, emptyList(), dayNote = "Giỗ ông – cúng tại nhà")
        assertEquals(plain.lunar, withNote.lunar)
        assertEquals(plain.goodHours, withNote.goodHours)
        assertEquals(plain.eventsToday.size, withNote.eventsToday.size)
        assertEquals("Giỗ ông – cúng tại nhà", withNote.dayNote)
        assertNull(plain.dayNote)
    }
}
