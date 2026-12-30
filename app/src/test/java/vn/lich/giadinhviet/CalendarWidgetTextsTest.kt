package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarWidgetTextsTest {

    @Test fun showsSolarLunarAndCanChiForReferenceDay() {
        val content = CalendarWidgetTexts.build(LocalDate.of(2026, 12, 29), emptyList(), true)
        assertTrue(content.enabled)
        assertEquals("Thứ Ba · 29/12/2026", content.solarLine)
        assertEquals("29", content.dayNumber)
        assertEquals("Âm lịch 21/11 · Bính Ngọ", content.lunarLine)
        assertEquals("Ngày Đinh Sửu", content.canChiLine)
    }

    @Test fun fallsBackWhenThereIsNoFamilyEvent() {
        val content = CalendarWidgetTexts.build(LocalDate.of(2026, 12, 29), emptyList(), true)
        assertEquals("Chưa có sự kiện gia đình.", content.eventLine)
    }

    @Test fun showsNearestUpcomingFamilyEventWithCountdown() {
        val events = listOf(
            FamilyEvent(title = "Giỗ ông", date = "2027-01-15"),
            FamilyEvent(title = "Sinh nhật An", date = "2027-03-01")
        )
        val content = CalendarWidgetTexts.build(LocalDate.of(2026, 12, 29), events, true)
        assertEquals("Còn 17 ngày: Giỗ ông", content.eventLine)
    }

    @Test fun marksEventHappeningToday() {
        val events = listOf(FamilyEvent(title = "Kỷ niệm cưới", date = "2026-12-29"))
        val content = CalendarWidgetTexts.build(LocalDate.of(2026, 12, 29), events, true)
        assertEquals("Hôm nay: Kỷ niệm cưới", content.eventLine)
    }

    @Test fun followsLunarEventsForTheNearestOccurrence() {
        val anchor = VietnameseLunarCalendar.toSolar(15, 7, 2020)
        val events = listOf(FamilyEvent(title = "Giỗ bà", date = anchor.toString(), isLunar = true))
        val content = CalendarWidgetTexts.build(LocalDate.of(2026, 12, 29), events, true)
        assertTrue(content.eventLine.startsWith("Còn "))
        assertTrue(content.eventLine.endsWith("ngày: Giỗ bà"))
    }

    @Test fun showsOffStateWhenTheWidgetIsDisabled() {
        val content = CalendarWidgetTexts.build(LocalDate.of(2026, 12, 29), emptyList(), false)
        assertFalse(content.enabled)
        assertEquals("29", content.dayNumber)
        assertEquals("Widget đang tắt", content.lunarLine)
        assertEquals("Bật lại trong Cài đặt", content.canChiLine)
    }
}
