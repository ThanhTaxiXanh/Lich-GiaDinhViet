package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ArtworkOverrideRulesTest {

    private val date = LocalDate.of(2026, 12, 29)

    @Test fun fileNamesAndKeysCarryTheDate() {
        assertEquals("custom-2026-12-29.jpg", ArtworkOverrideRules.customFileName(date))
        assertEquals("bundled_2026-12-29", ArtworkOverrideRules.bundledKey(date))
        assertEquals("custom_2026-12-29", ArtworkOverrideRules.customKey(date))
    }

    @Test fun smallImagesAreNotDownscaled() {
        assertEquals(1, ArtworkOverrideRules.sampleSizeFor(800, 600))
        assertEquals(1, ArtworkOverrideRules.sampleSizeFor(1600, 1600))
    }

    @Test fun largeImagesUsePowerOfTwoSampling() {
        assertEquals(2, ArtworkOverrideRules.sampleSizeFor(3200, 2400))
        assertEquals(4, ArtworkOverrideRules.sampleSizeFor(6400, 3200))
        assertEquals(2, ArtworkOverrideRules.sampleSizeFor(1200, 3000))
    }

    @Test fun invalidDimensionsFallBackToFullSize() {
        assertEquals(1, ArtworkOverrideRules.sampleSizeFor(0, 0))
        assertEquals(1, ArtworkOverrideRules.sampleSizeFor(-10, 500))
    }

    @Test fun samplingKeepsBothSidesWithinTheLimit() {
        val sample = ArtworkOverrideRules.sampleSizeFor(4032, 3024, 1600)
        assertEquals(4, sample)
        assertEquals(true, 4032 / sample <= 1600 && 3024 / sample <= 1600)
    }
}
