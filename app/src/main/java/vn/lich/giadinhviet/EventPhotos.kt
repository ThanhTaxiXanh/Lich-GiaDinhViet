package vn.lich.giadinhviet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID

/** Rules for the photos attached to a family event. */
object EventPhotoRules {
    const val DIRECTORY = "event_photos"
    const val MAX_DIMENSION = 1280

    /** A stored photo name is a plain file name without any path component. */
    fun isValidName(name: String): Boolean {
        if (name.isBlank()) return false
        if (name.contains('/') || name.contains('\\')) return false
        if (name.contains("..")) return false
        return name.endsWith(".jpg")
    }

    fun newFileName(): String = UUID.randomUUID().toString() + ".jpg"

    /** Photos added in an edit session, to delete again when the dialog is cancelled. */
    fun addedFiles(original: List<String>, current: List<String>): List<String> =
        current.filter { it !in original }

    /** Photos removed in an edit session, to delete from disk once the change is saved. */
    fun removedFiles(original: List<String>, current: List<String>): List<String> =
        original.filter { it !in current }

    /** Power-of-two sample size keeping both sides within [maxDimension]. */
    fun sampleSizeFor(width: Int, height: Int, maxDimension: Int = MAX_DIMENSION): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (width / sample > maxDimension || height / sample > maxDimension) sample *= 2
        return sample
    }
}

/**
 * Local storage of the pictures attached to a family event: one folder per
 * event inside the app's files. Pictures are scaled down by an even factor so
 * their proportions stay unchanged.
 */
class EventPhotoStore(context: Context) {
    private val appContext = context.applicationContext

    fun directory(eventId: String): File =
        File(File(appContext.filesDir, EventPhotoRules.DIRECTORY), eventId)

    fun file(eventId: String, name: String): File = File(directory(eventId), name)

    fun exists(eventId: String, name: String): Boolean =
        EventPhotoRules.isValidName(name) && file(eventId, name).isFile

    /** Copies the picked picture into the event's folder and returns its stored name, or null. */
    fun importFromUri(eventId: String, uri: Uri): String? {
        val bitmap = decodeScaled(uri) ?: return null
        val target = file(eventId, EventPhotoRules.newFileName())
        val written = runCatching {
            target.parentFile?.mkdirs()
            target.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream)
            }
        }.isSuccess
        bitmap.recycle()
        return if (written) target.name else null
    }

    fun delete(eventId: String, name: String) {
        if (!EventPhotoRules.isValidName(name)) return
        val target = file(eventId, name)
        if (target.isFile) target.delete()
    }

    fun deleteAll(eventId: String) {
        directory(eventId).deleteRecursively()
    }

    private fun decodeScaled(uri: Uri): Bitmap? = runCatching {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val sample = EventPhotoRules.sampleSizeFor(bounds.outWidth, bounds.outHeight)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
}
