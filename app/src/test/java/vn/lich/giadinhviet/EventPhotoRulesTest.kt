package vn.lich.giadinhviet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventPhotoRulesTest {

    @Test fun acceptsPlainJpgNames() {
        assertTrue(EventPhotoRules.isValidName("a1b2-c3.jpg"))
        assertTrue(EventPhotoRules.isValidName(EventPhotoRules.newFileName()))
    }

    @Test fun rejectsNamesWithPathsOrOtherExtensions() {
        assertFalse(EventPhotoRules.isValidName(""))
        assertFalse(EventPhotoRules.isValidName("   "))
        assertFalse(EventPhotoRules.isValidName("folder/photo.jpg"))
        assertFalse(EventPhotoRules.isValidName("folder\\photo.jpg"))
        assertFalse(EventPhotoRules.isValidName("../photo.jpg"))
        assertFalse(EventPhotoRules.isValidName("photo.png"))
    }

    @Test fun generatedNamesAreUniqueJpgFiles() {
        val first = EventPhotoRules.newFileName()
        val second = EventPhotoRules.newFileName()
        assertTrue(first.endsWith(".jpg"))
        assertTrue(first != second)
    }

    @Test fun largePhotosAreDownscaledByPowersOfTwo() {
        assertEquals(1, EventPhotoRules.sampleSizeFor(1200, 900))
        assertEquals(2, EventPhotoRules.sampleSizeFor(2400, 1800))
        assertEquals(4, EventPhotoRules.sampleSizeFor(5000, 3000))
        assertEquals(1, EventPhotoRules.sampleSizeFor(0, 0))
    }

    @Test fun codecRoundTripsAttachedPhotos() {
        val stored = listOf(
            FamilyEvent(
                id = "id-1",
                title = "Giỗ cụ",
                date = "2026-12-28",
                photos = listOf("anh-mot.jpg", "anh-hai.jpg")
            )
        )
        val decoded = EventCodec.decode(EventCodec.encode(stored))
        assertEquals(stored, decoded)
        assertEquals(listOf("anh-mot.jpg", "anh-hai.jpg"), decoded[0].photos)
    }

    @Test fun legacyEventsHaveNoPhotosAndBadNamesAreDropped() {
        val legacy = "[{\"id\":\"abc\",\"title\":\"Sinh nhật mẹ\",\"date\":\"2026-05-01\"}]"
        assertTrue(EventCodec.decode(legacy)[0].photos.isEmpty())

        val json = "[{\"id\":\"abc\",\"title\":\"Giỗ bà\",\"date\":\"2026-05-01\",\"photos\":[\"ok.jpg\",\"../bad.jpg\",\"a/b.jpg\",\"ok.jpg\",\"x.png\"]}]"
        assertEquals(listOf("ok.jpg"), EventCodec.decode(json)[0].photos)
    }

    @Test fun editSessionTellsApartAddedAndRemovedPhotos() {
        val original = listOf("a.jpg", "b.jpg")
        val current = listOf("b.jpg", "c.jpg")
        assertEquals(listOf("c.jpg"), EventPhotoRules.addedFiles(original, current))
        assertEquals(listOf("a.jpg"), EventPhotoRules.removedFiles(original, current))
        assertTrue(EventPhotoRules.addedFiles(original, original).isEmpty())
        assertTrue(EventPhotoRules.removedFiles(original, original).isEmpty())
    }
}
