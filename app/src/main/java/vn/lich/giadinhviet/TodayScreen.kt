package vn.lich.giadinhviet

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
internal fun TodayScreen(
    date: LocalDate,
    events: List<FamilyEvent>,
    onWallpaper: () -> Unit,
    onGoToEvents: () -> Unit
) {
    val context = LocalContext.current
    val artwork = remember { availableArtwork(context) }
    val overrideStore = remember(context) { ArtworkOverrideStore(context) }
    val noteStore = remember(context) { DayNoteStore(context) }
    val eventList = events.toList()
    var artworkRevision by remember { mutableStateOf(0) }
    var noteRevision by remember { mutableStateOf(0) }
    var editingNote by remember { mutableStateOf(false) }
    val data = remember(date, eventList, artwork, artworkRevision, noteRevision) {
        CalendarDataProvider.build(
            date = date,
            events = eventList,
            availableArtwork = artwork,
            customArtwork = overrideStore.customFor(date),
            bundledArtworkOverride = overrideStore.bundledFor(date),
            dayNote = noteStore.noteFor(date)
        )
    }
    val upcoming = remember(date, eventList) {
        eventList.mapNotNull { event ->
            val occurrence = EventRecurrence.nextOccurrence(event, date) ?: return@mapNotNull null
            Triple(event, occurrence, ChronoUnit.DAYS.between(date, occurrence))
        }.sortedBy { it.third }.take(5)
    }
    var fullscreen by remember { mutableStateOf(false) }
    var shareBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderingShare by remember { mutableStateOf(false) }
    var pickingArtwork by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (pickingArtwork) {
        DayArtworkScreen(
            date = date,
            onBack = { pickingArtwork = false },
            onChanged = { artworkRevision++ }
        )
        return
    }

    Page {
        CalendarCard(data, onNoteClick = { editingNote = true })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { fullscreen = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Fullscreen, contentDescription = null)
                Text("Toàn màn hình", Modifier.padding(start = 6.dp), fontSize = 13.sp)
            }
            OutlinedButton(onClick = onWallpaper, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Wallpaper, contentDescription = null)
                Text("Ảnh khóa", Modifier.padding(start = 6.dp), fontSize = 13.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    if (!renderingShare) {
                        renderingShare = true
                        scope.launch {
                            val rendered = withContext(Dispatchers.Default) {
                                runCatching { WallpaperRenderer.render(context, date, eventList) }.getOrNull()
                            }
                            renderingShare = false
                            if (rendered != null) {
                                shareBitmap = rendered
                            } else {
                                Toast.makeText(
                                    context,
                                    "Không tạo được ảnh tờ lịch. Hãy thử lại.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Text(
                    if (renderingShare) "Đang tạo…" else "Chia sẻ",
                    Modifier.padding(start = 6.dp),
                    fontSize = 13.sp
                )
            }
            OutlinedButton(
                onClick = { pickingArtwork = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Text("Đổi ảnh", Modifier.padding(start = 6.dp), fontSize = 13.sp)
            }
        }
        OutlinedButton(
            onClick = { editingNote = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ghi chú ngày này", fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Heading("Sự kiện gia đình sắp tới")
            TextButton(onClick = onGoToEvents) { Text("Sổ sự kiện", fontSize = 13.sp) }
        }
        if (upcoming.isEmpty()) {
            Text("Chưa có sự kiện. Thêm sinh nhật, ngày giỗ hoặc kỷ niệm trong tab Sự Kiện.", color = Muted)
        }
        upcoming.forEach { (event, occurrence, days) ->
            UpcomingEventRow(event, occurrence, days)
        }
    }

    shareBitmap?.let { bitmap ->
        CalendarShareDialog(
            date = date,
            bitmap = bitmap,
            onDismiss = { shareBitmap = null },
            onShare = {
                shareBitmap = null
                scope.launch {
                    val opened = CalendarImageSharer.share(context, bitmap, date)
                    Toast.makeText(
                        context,
                        if (opened) "Đã mở khay chia sẻ." else "Không mở được khay chia sẻ.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (editingNote) {
        DayNoteDialog(
            date = date,
            initial = noteStore.noteFor(date),
            onDismiss = { editingNote = false },
            onSave = { text ->
                noteStore.save(date, text)
                noteRevision++
                editingNote = false
            }
        )
    }

    if (fullscreen) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { fullscreen = false }) { Text("Đóng") }
                    }
                    CalendarCard(data)
                    Text(
                        "Tờ lịch dùng chung dữ liệu với ảnh màn hình khóa.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingEventRow(event: FamilyEvent, occurrence: LocalDate, days: Long) {
    androidx.compose.material3.Card(
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = CardPaper)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(event.title, color = Ink, fontWeight = FontWeight.Bold)
                Text(
                    event.type.label + " · " + occurrence.dayOfMonth + "/" + occurrence.monthValue + "/" + occurrence.year,
                    color = Muted,
                    fontSize = 12.sp
                )
            }
            Text(
                if (days == 0L) "Hôm nay" else "Còn $days ngày",
                color = Red,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
