package vn.lich.giadinhviet

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** File name and caption texts of the shared calendar image (no Android dependencies). */
object CalendarShareLabels {
    const val MIME_TYPE = "image/png"
    const val CHOOSER_TITLE = "Chia sẻ tờ lịch"

    fun fileName(date: LocalDate): String = "to-lich-gia-dinh-viet-" + date + ".png"

    fun subject(date: LocalDate): String =
        "Tờ lịch " + date.dayOfMonth + "/" + date.monthValue + "/" + date.year + " - Lịch Gia Đình Việt"

    fun caption(date: LocalDate): String =
        "Tờ lịch ngày " + date.dayOfMonth + "/" + date.monthValue + "/" + date.year +
            " · Lịch - Gia Đình Việt"
}

/** Writes the high-resolution calendar image to the cache and shares it through Android's share sheet. */
object CalendarImageSharer {

    fun writeImage(context: Context, bitmap: Bitmap, date: LocalDate): Uri? = runCatching {
        val directory = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(directory, CalendarShareLabels.fileName(date))
        file.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    }.getOrNull()

    /**
     * Opens the share sheet for [bitmap]. The PNG is compressed and written to
     * the cache on a background thread, so the button never blocks the UI.
     * Returns false when the image or the sheet could not be opened.
     */
    suspend fun share(context: Context, bitmap: Bitmap, date: LocalDate): Boolean {
        val uri = withContext(Dispatchers.IO) { writeImage(context, bitmap, date) } ?: return false
        val send = Intent(Intent.ACTION_SEND).apply {
            type = CalendarShareLabels.MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, CalendarShareLabels.subject(date))
            putExtra(Intent.EXTRA_TEXT, CalendarShareLabels.caption(date))
            clipData = ClipData.newRawUri(CalendarShareLabels.fileName(date), uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, CalendarShareLabels.CHOOSER_TITLE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}

/** Preview shown before the calendar image leaves the app. */
@Composable
internal fun CalendarShareDialog(date: LocalDate, bitmap: Bitmap, onDismiss: () -> Unit, onShare: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Xem trước tờ lịch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Bản xem trước tờ lịch ngày " +
                        date.dayOfMonth + "/" + date.monthValue + "/" + date.year,
                    modifier = Modifier.fillMaxWidth().height(430.dp),
                    contentScale = ContentScale.Fit
                )
                Text(
                    "Ảnh ${WallpaperRenderer.WIDTH}×${WallpaperRenderer.HEIGHT} dùng đúng dữ liệu của ảnh màn hình khóa. " +
                        "Chạm \"Chia sẻ\" để gửi ảnh hoặc lưu vào ứng dụng tệp trên máy.",
                    color = Muted,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = { TextButton(onClick = onShare) { Text("Chia sẻ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } }
    )
}
