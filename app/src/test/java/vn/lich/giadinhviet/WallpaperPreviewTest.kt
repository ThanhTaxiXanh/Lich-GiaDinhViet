package vn.lich.giadinhviet

import android.graphics.Bitmap
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Renders the lock-screen image with the real Android graphics stack under
 * Robolectric and writes the PNG files used to compare the design with the
 * approved mockups (docs/IMG_4805.png, docs/IMG_4807.png).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class WallpaperPreviewTest {
    @Test fun renderReferenceDays() {
        val context = RuntimeEnvironment.getApplication()
        val outDir = File("build/preview").apply { mkdirs() }
        val events = listOf(
            FamilyEvent(id = "p1", title = "Thôi nôi Lê Thục Nhi", date = "2027-05-23", type = EventType.BIRTHDAY),
            FamilyEvent(id = "p2", title = "Sinh nhật Lê Thục Nhi", date = "2027-06-05", type = EventType.BIRTHDAY),
            FamilyEvent(id = "p3", title = "Sinh nhật Lê Thanh Vân", date = "2027-09-15", type = EventType.BIRTHDAY)
        )
        listOf(LocalDate.of(2026, 12, 29), LocalDate.of(2026, 12, 30)).forEach { date ->
            val bitmap = WallpaperRenderer.render(context, date, events)
            val file = File(outDir, "wallpaper_$date.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            println("PREVIEW_WRITTEN " + file.absolutePath)
        }
    }
}
