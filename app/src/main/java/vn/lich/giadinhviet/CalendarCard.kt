package vn.lich.giadinhviet

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/** Artwork names available in the bundled asset pack. */
internal fun availableArtwork(context: Context): List<String> =
    runCatching { context.assets.list("art")?.toList().orEmpty() }.getOrDefault(emptyList())

/** Illustration file of the day, either a bundled asset or a picture kept in the app files. */
@Composable
private fun rememberArtworkBitmap(path: String?, source: ArtworkSource): ImageBitmap? {
    val context = LocalContext.current
    val state = remember(path, source) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, source) {
        state.value = if (path == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val open: () -> InputStream? = {
                    if (source == ArtworkSource.USER_FILE) {
                        val file = File(File(context.filesDir, ArtworkOverrideRules.DIRECTORY), path)
                        if (file.isFile) file.inputStream() else null
                    } else {
                        context.assets.open("art/$path")
                    }
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val sample = ArtworkOverrideRules.sampleSizeFor(bounds.outWidth, bounds.outHeight, 1000)
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                open()?.use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
            }.getOrNull()
        }
    }
    return state.value
}

/**
 * The in-app "tờ lịch" card. Uses the same [CalendarDateData] as the
 * lock-screen renderer so both surfaces always show identical information.
 */
@Composable
internal fun CalendarCard(
    data: CalendarDateData,
    modifier: Modifier = Modifier,
    onNoteClick: (() -> Unit)? = null
) {
    val artwork = rememberArtworkBitmap(data.artwork, data.artworkSource)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardPaper),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (artwork != null) {
                Image(
                    bitmap = artwork,
                    contentDescription = "Tranh minh họa ngày " + data.solar.dayOfMonth,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1.45f).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(2.4f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Paper),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Tranh minh họa theo ngày", color = Muted, fontSize = 13.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The day number shrinks to fit its column at any text size, so it never clips.
                BoxWithConstraints(
                    modifier = Modifier.weight(0.30f),
                    contentAlignment = Alignment.Center
                ) {
                    val density = LocalDensity.current
                    val dayText = data.solar.dayOfMonth.toString()
                    val fittedPx = minOf(
                        with(density) { maxWidth.toPx() } / (dayText.length * 0.62f),
                        with(density) { 68.sp.toPx() }
                    )
                    Text(
                        text = dayText,
                        color = Ink,
                        fontSize = with(density) { fittedPx.toSp() },
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
                Column(modifier = Modifier.weight(0.44f)) {
                    Text(data.weekday, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Tháng ${data.solar.monthValue} năm ${data.solar.year}", color = Ink, fontSize = 12.sp, maxLines = 1)
                    Text(
                        "Âm lịch ${data.lunar.day}/${data.lunar.month}",
                        color = Red, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1
                    )
                    Text("Năm ${data.lunar.canChiYear}", color = Muted, fontSize = 12.sp, maxLines = 1)
                }
                Column(
                    modifier = Modifier.weight(0.26f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .border(2.dp, Red, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            data.lunar.canChiDay.replace(" ", "\n"),
                            color = Red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 15.sp
                        )
                    }
                    Text(
                        if (data.isHoangDao) "Hoàng đạo" else "Hắc đạo",
                        color = Muted,
                        fontSize = 10.sp,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            HorizontalDivider(color = Gold)
            Text(
                data.quote.line1,
                color = Ink,
                fontSize = 14.sp,
                fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center
            )
            Text(
                data.quote.line2,
                color = Ink,
                fontSize = 14.sp,
                fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center
            )
            HorizontalDivider(color = Gold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).background(NotePaper, RoundedCornerShape(8.dp)).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (data.upcomingEvents.isEmpty()) {
                        Text("Thêm sinh nhật, ngày giỗ, kỷ niệm", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        data.upcomingEvents.forEach { item ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(
                                    item.event.title,
                                    color = Ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (item.daysRemaining == 0L) "Hôm nay" else "${item.daysRemaining} ngày",
                                    color = Red,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(0.95f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("Tiết ${data.solarTerm}", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (data.daysToTet >= 0) {
                        Text(
                            if (data.daysToTet == 0L) "Hôm nay là Tết" else "Còn ${data.daysToTet} ngày tới Tết",
                            color = Red, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End
                        )
                    }
                    if (data.goodHours.isNotEmpty()) {
                        Text(
                            "Giờ tốt: " + data.goodHours.joinToString(", "),
                            color = Ink, fontSize = 10.sp, textAlign = TextAlign.End
                        )
                    }
                }
            }

            if (data.eventsToday.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(8.dp)).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    data.eventsToday.forEach {
                        Text("Hôm nay: " + it.title, color = Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            data.dayNote?.let { note ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(10.dp).background(Red, CircleShape))
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(NotePaper, RoundedCornerShape(8.dp))
                            .then(
                                if (onNoteClick != null) Modifier.clickable(onClick = onNoteClick)
                                else Modifier
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Ghi chú gia đình", color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            note,
                            color = Ink,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }
        }
    }
}
