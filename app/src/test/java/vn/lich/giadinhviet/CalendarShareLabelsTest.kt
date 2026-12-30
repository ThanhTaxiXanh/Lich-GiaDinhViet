package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarShareLabelsTest {

    private val date = LocalDate.of(2026, 12, 29)

    @Test fun fileNameCarriesTheDate() {
        assertEquals("to-lich-gia-dinh-viet-2026-12-29.png", CalendarShareLabels.fileName(date))
    }

    @Test fun mimeTypeIsPng() {
        assertEquals("image/png", CalendarShareLabels.MIME_TYPE)
    }

    @Test fun captionAndSubjectCarryDayMonthYear() {
        assertTrue(CalendarShareLabels.caption(date).contains("29/12/2026"))
        assertTrue(CalendarShareLabels.caption(date).contains("Lịch - Gia Đình Việt"))
        assertTrue(CalendarShareLabels.subject(date).contains("29/12/2026"))
    }

    @Test fun chooserTitleIsSet() {
        assertTrue(CalendarShareLabels.CHOOSER_TITLE.isNotBlank())
    }
}
