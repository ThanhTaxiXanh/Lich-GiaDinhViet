package vn.lich.giadinhviet

import java.time.LocalDate
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarArtworkSelectorTest {
    @Test fun selectsOnlyAnImageThatActuallyExists() {
        val files = listOf("ngay_10_28.jpg", "ngay_10_8.jpg", "trung_thu_1.jpg")
        val selected = CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), files)
        assertNotNull(selected)
        assertTrue(files.contains(selected))
    }

    @Test fun selectionIsDeterministicForSameDateAndAssets() {
        val date = LocalDate.of(2027, 4, 10)
        val files = listOf("ngay_4_10.jpg", "thang_4_0.jpg", "trung_thu_1.jpg")
        assertTrue(
            CalendarArtworkSelector.select(date, files) ==
                CalendarArtworkSelector.select(date, files)
        )
    }

    @Test fun fallsBackToAvailableImagesWhenNoSeasonalPrefixMatches() {
        val files = listOf("portrait_sample.jpg", "ngay_12_29.jpg")
        val selected = CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), files)
        assertNotNull(selected)
        assertTrue(files.contains(selected))
    }

    @Test fun returnsNullWhenNoImagesAreAvailable() {
        assertTrue(CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), emptyList()) == null)
    }
}
