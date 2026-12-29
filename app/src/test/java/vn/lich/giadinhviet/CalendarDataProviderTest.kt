package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarDataProviderTest {

    @Test fun referenceDayMatchesDesignData() {
        val data = CalendarDataProvider.build(LocalDate.of(2026, 12, 29), emptyList(), emptyList())
        assertEquals("Thứ Ba", data.weekday)
        assertEquals(29, data.solar.dayOfMonth)
        assertEquals(21, data.lunar.day)
        assertEquals(11, data.lunar.month)
        assertEquals("Đinh Sửu", data.lunar.canChiDay)
        assertEquals("Bính Ngọ", data.lunar.canChiYear)
        assertEquals("Đông chí", data.solarTerm)
        assertEquals(39L, data.daysToTet)
        assertTrue(data.isHoangDao)
        assertTrue(data.quote.line1.isNotBlank())
        assertTrue(data.quote.line2.isNotBlank())
        assertEquals(6, data.goodHours.size)
        assertNull(data.artwork)
    }

    @Test fun artworkIsSelectedWhenAvailable() {
        val files = listOf("ngay_12_29.jpg", "thang_12_0.jpg")
        val data = CalendarDataProvider.build(LocalDate.of(2026, 12, 29), emptyList(), files)
        assertEquals("ngay_12_29.jpg", data.artwork)
        assertEquals(ArtworkSource.BUNDLED, data.artworkSource)
    }

    @Test fun artworkOverridesWinOverTheDefaultSelection() {
        val date = LocalDate.of(2026, 12, 29)
        val files = listOf("ngay_12_29.jpg", "thang_12_0.jpg")
        val custom = CalendarDataProvider.build(date, emptyList(), files, customArtwork = "custom-2026-12-29.jpg")
        assertEquals("custom-2026-12-29.jpg", custom.artwork)
        assertEquals(ArtworkSource.USER_FILE, custom.artworkSource)

        val bundled = CalendarDataProvider.build(date, emptyList(), files, bundledArtworkOverride = "thang_12_0.jpg")
        assertEquals("thang_12_0.jpg", bundled.artwork)
        assertEquals(ArtworkSource.BUNDLED, bundled.artworkSource)

        val both = CalendarDataProvider.build(
            date, emptyList(), files,
            customArtwork = "custom-2026-12-29.jpg",
            bundledArtworkOverride = "thang_12_0.jpg"
        )
        assertEquals("custom-2026-12-29.jpg", both.artwork)
        assertEquals(ArtworkSource.USER_FILE, both.artworkSource)
    }

    @Test fun upcomingEventsAreOrderedByDaysRemaining() {
        val events = listOf(
            FamilyEvent(title = "Sinh nhật An", date = "2027-03-01"),
            FamilyEvent(title = "Giỗ ông", date = "2027-01-15"),
            FamilyEvent(title = "Kỷ niệm cưới", date = "2026-12-29")
        )
        val data = CalendarDataProvider.build(LocalDate.of(2026, 12, 29), events, emptyList())
        assertEquals(3, data.upcomingEvents.size)
        assertEquals("Kỷ niệm cưới", data.upcomingEvents[0].event.title)
        assertEquals(0L, data.upcomingEvents[0].daysRemaining)
        assertEquals("Giỗ ông", data.upcomingEvents[1].event.title)
        assertEquals(17L, data.upcomingEvents[1].daysRemaining)
        assertEquals(1, data.eventsToday.size)
    }

    @Test fun dataIsDeterministicForTheSameDate() {
        val date = LocalDate.of(2027, 4, 10)
        val first = CalendarDataProvider.build(date, emptyList(), emptyList())
        val second = CalendarDataProvider.build(date, emptyList(), emptyList())
        assertEquals(first.quote, second.quote)
        assertEquals(first.goodHours, second.goodHours)
        assertEquals(first.solarTerm, second.solarTerm)
    }

    @Test fun weekdayNamesAreVietnamese() {
        assertEquals("Thứ Hai", VietnameseWeekdays.full(LocalDate.of(2026, 12, 28)))
        assertEquals("Chủ Nhật", VietnameseWeekdays.full(LocalDate.of(2027, 1, 3)))
        assertEquals("CN", VietnameseWeekdays.short(LocalDate.of(2027, 1, 3)))
    }

    @Test fun everyDayOfTheYearHasAQuote() {
        var date = LocalDate.of(2026, 1, 1)
        val seen = mutableSetOf<String>()
        while (date.year == 2026) {
            val quote = CalendarQuotes.forDate(date)
            assertTrue(quote.line1.isNotBlank() && quote.line2.isNotBlank())
            seen.add(quote.line1)
            date = date.plusDays(1)
        }
        assertNotNull(seen.firstOrNull())
        assertFalse(seen.isEmpty())
    }
}
