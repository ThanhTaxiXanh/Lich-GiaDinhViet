package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerLibraryTest {

    private val requiredCategories = listOf(
        "gia_tien", "ram", "mung_mot", "ngay_gio", "tet", "giao_thua", "khai_truong", "nhap_trach"
    )

    @Test fun allRequiredCategoriesExist() {
        val ids = PrayerLibrary.categories.map { it.id }
        requiredCategories.forEach { required ->
            assertTrue("Missing category $required", ids.contains(required))
        }
        assertEquals(requiredCategories.size, PrayerLibrary.categories.size)
    }

    @Test fun everyCategoryHasAtLeastOnePrayer() {
        PrayerLibrary.categories.forEach { category ->
            assertTrue(
                "Category ${category.id} has no prayer",
                PrayerLibrary.prayersIn(category.id).isNotEmpty()
            )
            assertTrue(category.title.isNotBlank())
            assertTrue(category.description.isNotBlank())
        }
    }

    @Test fun everyPrayerHasCompleteTextAndNotes() {
        PrayerLibrary.prayers.forEach { prayer ->
            assertTrue("Blank title for ${prayer.id}", prayer.title.isNotBlank())
            assertTrue("Blank summary for ${prayer.id}", prayer.summary.isNotBlank())
            assertTrue("Blank occasion for ${prayer.id}", prayer.occasion.isNotBlank())
            assertTrue("Body too short for ${prayer.id}", prayer.body.length > 400)
            assertTrue("Blank source note for ${prayer.id}", prayer.sourceNote.isNotBlank())
            assertTrue("Blank variant note for ${prayer.id}", prayer.variantNote.isNotBlank())
            assertNotNull("Unknown category for ${prayer.id}", PrayerLibrary.category(prayer.categoryId))
        }
    }

    @Test fun idsAndTitlesAreUnique() {
        val ids = PrayerLibrary.prayers.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val titles = PrayerLibrary.prayers.map { it.title }
        assertEquals(titles.size, titles.toSet().size)
    }

    @Test fun filterFindsPrayerByTitle() {
        val results = PrayerLibrary.filter("giao thừa")
        assertEquals(listOf("giao_thua"), results.map { it.id })
    }

    @Test fun filterIsCaseInsensitive() {
        val results = PrayerLibrary.filter("KHAI TRƯƠNG")
        assertTrue(results.any { it.id == "khai_truong" })
    }

    @Test fun filterFindsPrayerByBodyContent() {
        val results = PrayerLibrary.filter("tài lộc hanh thông")
        assertTrue(results.isNotEmpty())
        assertTrue(results.any { it.id == "khai_truong" })
        assertTrue(results.none { it.id == "giao_thua" })
    }

    @Test fun filterFindsByCategoryName() {
        val results = PrayerLibrary.filter("nhập trạch")
        assertTrue(results.any { it.id == "nhap_trach" })
    }

    @Test fun filterReturnsEmptyForUnknownQuery() {
        assertTrue(PrayerLibrary.filter("không có từ này trong thư viện").isEmpty())
    }

    @Test fun filterHonoursFavorites() {
        val favorite = setOf("ram_15", "giao_thua")
        val favoritesOnly = PrayerLibrary.filter("", favorite, favoritesOnly = true)
        assertEquals(setOf("ram_15", "giao_thua"), favoritesOnly.map { it.id }.toSet())
        val favoriteWithQuery = PrayerLibrary.filter("khai trương", favorite, favoritesOnly = true)
        assertTrue(favoriteWithQuery.isEmpty())
    }

    @Test fun lookupByIdReturnsTextOrNull() {
        val prayer = PrayerLibrary.prayer("gio_ky_nhat")
        assertNotNull(prayer)
        assertEquals("ngay_gio", prayer?.categoryId)
        assertNull(PrayerLibrary.prayer("khong_ton_tai"))
    }
}
