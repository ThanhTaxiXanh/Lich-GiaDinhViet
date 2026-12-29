package vn.lich.giadinhviet

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EventShareTextTest {

    private val today = LocalDate.of(2026, 12, 29)

    @Test fun repeatingEventSharesNextOccurrenceDatesAndCountdown() {
        val event = FamilyEvent(
            id = "g-1",
            title = "Giỗ ông",
            date = "2020-01-15",
            type = EventType.DEATH_ANNIVERSARY,
            note = "Cúng tại nhà thờ họ"
        )
        val text = EventShareText.build(event, today)
        assertTrue(text.startsWith("Giỗ ông"))
        assertTrue(text.contains("Loại: Ngày giỗ"))
        assertTrue(text.contains("Dương lịch: 15/1/2027"))
        assertTrue(text.contains("Âm lịch: "))
        assertTrue(text.contains("Còn 17 ngày"))
        assertTrue(text.contains("Ghi chú: Cúng tại nhà thờ họ"))
        assertTrue(text.contains("Lịch - Gia Đình Việt"))
    }

    @Test fun eventTodaySaysHomNay() {
        val event = FamilyEvent(id = "b-1", title = "Sinh nhật An", date = "2026-12-29")
        val text = EventShareText.build(event, today)
        assertTrue(text.contains("Hôm nay"))
        assertTrue(text.contains("Dương lịch: 29/12/2026"))
    }

    @Test fun pastOneOffEventSaysDaQua() {
        val event = FamilyEvent(
            id = "o-1",
            title = "Lễ giỗ",
            date = "2026-01-01",
            repeatYearly = false
        )
        val text = EventShareText.build(event, today)
        assertTrue(text.contains("Đã qua 362 ngày"))
        assertTrue(text.contains("Dương lịch: 1/1/2026"))
    }

    @Test fun lunarEventSharesItsLunarDate() {
        val anchor = VietnameseLunarCalendar.toSolar(15, 7, 2020)!!
        val event = FamilyEvent(
            id = "l-1",
            title = "Giỗ bà",
            date = anchor.toString(),
            isLunar = true,
            repeatYearly = true
        )
        val text = EventShareText.build(event, today)
        assertTrue(text.contains("Âm lịch: 15/7/2027"))
    }

    @Test fun noteIsOmittedWhenBlank() {
        val event = FamilyEvent(id = "n-1", title = "Họp mặt", date = "2027-01-02")
        val text = EventShareText.build(event, today)
        assertTrue(!text.contains("Ghi chú:"))
    }
}
