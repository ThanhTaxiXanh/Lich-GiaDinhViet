package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontScaleRulesTest {
    @Test fun unknownOrMissingChoiceFallsBackToStandard() {
        assertEquals(FontScaleOption.STANDARD, FontScaleRules.fromName(null))
        assertEquals(FontScaleOption.STANDARD, FontScaleRules.fromName(""))
        assertEquals(FontScaleOption.STANDARD, FontScaleRules.fromName("HUGE"))
        assertEquals(1f, FontScaleRules.multiplierFor(null), 0.0001f)
    }

    @Test fun storedNamesRoundTrip() {
        FontScaleOption.entries.forEach { option ->
            assertEquals(option, FontScaleRules.fromName(option.name))
            assertEquals(option.multiplier, FontScaleRules.multiplierFor(option.name), 0.0001f)
        }
    }

    @Test fun largerChoicesAreMeaningfullyLargerButBounded() {
        val multipliers = FontScaleRules.options.map { it.multiplier }
        assertEquals(listOf(1f, 1.15f, 1.3f), multipliers)
        assertTrue(multipliers.zipWithNext().all { (a, b) -> b > a })
        assertTrue(multipliers.last() <= 1.35f)
    }

    @Test fun labelsAreDistinctAndNonEmpty() {
        val labels = FontScaleRules.options.map { it.label }
        assertEquals(labels.size, labels.toSet().size)
        assertTrue(labels.all { it.isNotBlank() })
    }
}
