package vn.lich.giadinhviet

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarArtworkSelectorTest {
    @Test
    fun selectsOnlyFromAvailableSeasonalArtwork() {
        val files = listOf("winter_bep_lua_que_nha.jpg", "spring_buffalo_flute.jpg", "tet_blossom.jpg")
        val selected = CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), files)
        assertEquals("winter_bep_lua_que_nha.jpg", selected)
    }

    @Test
    fun selectionIsDeterministicForSameDateAndAssets() {
        val date = LocalDate.of(2027, 4, 10)
        val files = listOf("spring_hoa_ban_tay_bac.jpg", "spring_village_banyan.jpg", "vn_ho_guom_thap_rua.jpg")
        assertEquals(
            CalendarArtworkSelector.select(date, files),
            CalendarArtworkSelector.select(date, files)
        )
    }

    @Test
    fun fallsBackToAllArtworkWhenNoSeasonalMatchExists() {
        val files = listOf("portrait_sample.jpg", "plant_mai_vang.jpg")
        val selected = CalendarArtworkSelector.select(LocalDate.of(2026, 12, 29), files)
        assertEquals("plant_mai_vang.jpg", selected)
    }

    @Test
    fun returnsNullWhenAssetDirectoryIsEmpty() {
        assertNull(CalendarArtworkSelector.select(LocalDate.now(), emptyList()))
    }
}
