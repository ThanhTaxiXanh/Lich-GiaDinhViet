package vn.lich.giadinhviet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.time.LocalDate

/** File names, preference keys and downscaling rule of the per-day illustration overrides. */
object ArtworkOverrideRules {
    const val DIRECTORY = "artwork_overrides"
    const val MAX_DIMENSION = 1600

    fun customFileName(date: LocalDate): String = "custom-$date.jpg"

    fun bundledKey(date: LocalDate): String = "bundled_$date"

    fun customKey(date: LocalDate): String = "custom_$date"

    /** Power-of-two sample size that keeps both sides within [maxDimension]. */
    fun sampleSizeFor(width: Int, height: Int, maxDimension: Int = MAX_DIMENSION): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (width / sample > maxDimension || height / sample > maxDimension) sample *= 2
        return sample
    }
}

/**
 * Local storage of the illustration chosen for a single day: either a name of
 * a bundled artwork or a picture copied from the device into the app's files.
 */
class ArtworkOverrideStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences =
        appContext.getSharedPreferences("artwork_overrides_v1", Context.MODE_PRIVATE)

    fun bundledFor(date: LocalDate): String? =
        preferences.getString(ArtworkOverrideRules.bundledKey(date), null)

    fun customFor(date: LocalDate): String? =
        preferences.getString(ArtworkOverrideRules.customKey(date), null)
            ?.takeIf { file(it).isFile }

    /**
     * Copies the picked picture into the app, scaled down by an even factor so
     * its proportions stay unchanged. Returns the stored file name, or null.
     */
    fun importFromUri(date: LocalDate, uri: Uri): String? {
        val bitmap = decodeScaled(uri) ?: return null
        val target = file(ArtworkOverrideRules.customFileName(date))
        val written = runCatching {
            target.parentFile?.mkdirs()
            target.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            }
        }.isSuccess
        bitmap.recycle()
        return if (written) target.name else null
    }

    fun applyBundled(date: LocalDate, fileName: String) {
        deleteCustomFile(date)
        preferences.edit()
            .putString(ArtworkOverrideRules.bundledKey(date), fileName)
            .remove(ArtworkOverrideRules.customKey(date))
            .apply()
    }

    fun applyCustom(date: LocalDate, fileName: String) {
        preferences.edit()
            .putString(ArtworkOverrideRules.customKey(date), fileName)
            .remove(ArtworkOverrideRules.bundledKey(date))
            .apply()
    }

    /** Returns the day to the artwork the app shows without any override. */
    fun clear(date: LocalDate) {
        deleteCustomFile(date)
        preferences.edit()
            .remove(ArtworkOverrideRules.bundledKey(date))
            .remove(ArtworkOverrideRules.customKey(date))
            .apply()
    }

    private fun deleteCustomFile(date: LocalDate) {
        val file = file(ArtworkOverrideRules.customFileName(date))
        if (file.isFile) file.delete()
    }

    private fun file(name: String): File =
        File(File(appContext.filesDir, ArtworkOverrideRules.DIRECTORY), name)

    private fun decodeScaled(uri: Uri): Bitmap? = runCatching {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val sample = ArtworkOverrideRules.sampleSizeFor(bounds.outWidth, bounds.outHeight)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
}
