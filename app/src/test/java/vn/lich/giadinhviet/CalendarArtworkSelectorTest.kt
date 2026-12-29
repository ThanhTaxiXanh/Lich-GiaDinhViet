package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarArtworkSelectorTest {
    @Test fun prefersExactDayArtworkFromSuppliedPack() {
        val files = listOf("ngay_12_29.jpg", "ngay_12_30.jpg", "thang_12_0.jpg")
        assertEquals("ngay_12_29.jpg", CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), files))
    }

    @Test fun fallsBackToMonthArtworkWhenExactDayIsMissing() {
        val files = listOf("thang_4_0.jpg", "thang_4_1.jpg", "ngay_3_10.jpg")
        val selected = CalendarArtworkSelector.select(LocalDate.of(2027, 4, 10), files)
        assertNotNull(selected)
        assertTrue(selected!!.startsWith("thang_4_"))
    }

    @Test fun selectionIsDeterministicForSameDateAndAssets() {
        val date = LocalDate.of(2027, 4, 10)
        val files = listOf("thang_4_0.jpg", "thang_4_1.jpg", "ngay_3_10.jpg")
        assertEquals(CalendarArtworkSelector.select(date, files), CalendarArtworkSelector.select(date, files))
    }

    @Test fun returnsNullWhenNoImagesAreAvailable() {
        assertEquals(null, CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), emptyList()))
    }
}
