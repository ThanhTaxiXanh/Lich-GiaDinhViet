package vn.lich.giadinhviet

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun MonthScreen(
    today: LocalDate,
    events: List<FamilyEvent>,
    openDate: String? = null,
    onOpenHandled: () -> Unit = {}
) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by rememberSaveable { mutableStateOf(today.toString()) }
    LaunchedEffect(openDate) {
        val target = openDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (target != null) {
            month = YearMonth.from(target)
            selectedDate = target.toString()
        }
        if (openDate != null) onOpenHandled()
    }
    val offset = month.atDay(1).dayOfWeek.value - 1
    val cells: List<LocalDate?> = buildList {
        repeat(offset) { add(null) }
        (1..month.lengthOfMonth()).forEach { add(month.atDay(it)) }
        while (size % 7 != 0) add(null)
    }
    val eventList = events.toList()
    val context = LocalContext.current
    val artwork = remember { availableArtwork(context) }
    val noteStore = remember(context) { DayNoteStore(context) }
    var noteRevision by remember { mutableStateOf(0) }
    var editingNoteDate by remember { mutableStateOf<LocalDate?>(null) }
    var shareDate by remember { mutableStateOf<LocalDate?>(null) }
    var shareBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderingShare by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Page {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = { month = month.minusMonths(1) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Tháng trước")
            }
            Text("Tháng ${month.monthValue} năm ${month.year}", color = Ink, fontWeight = FontWeight.Bold)
            TextButton(onClick = { month = month.plusMonths(1) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Tháng sau")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Red, fontWeight = FontWeight.Bold)
            }
        }
        // Cells grow with the text scale so the lunar line and the event dot never clip.
        val cellHeight = 50.dp * LocalDensity.current.fontScale
        val gridHeight = (cellHeight + 6.dp) * (cells.size / 7).toFloat()
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().height(gridHeight),
            userScrollEnabled = false
        ) {
            items(cells) { date ->
                if (date == null) {
                    Box(Modifier.padding(3.dp).height(cellHeight))
                } else {
                    val lunar = remember(date) { VietnameseLunarCalendar.fromSolar(date) }
                    val marked = remember(date, eventList) { eventList.any { EventRecurrence.occursOn(it, date) } }
                    Column(
                        Modifier.padding(3.dp).height(cellHeight).fillMaxWidth()
                            .background(
                                if (date.toString() == selectedDate) Color(0xFFD9C18E)
                                else if (date == today) Color(0xFFEBDDC0) else CardPaper,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedDate = date.toString() }
                            .padding(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            date.dayOfMonth.toString(),
                            color = if (date == today) Red else Ink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            maxLines = 1
                        )
                        Text(lunar.day.toString(), color = Muted, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1)
                        if (marked) Text("•", color = Red, fontSize = 9.sp, lineHeight = 9.sp, maxLines = 1)
                    }
                }
            }
        }

        val picked = runCatching { LocalDate.parse(selectedDate) }.getOrDefault(today)
        val overrideStore = remember(context) { ArtworkOverrideStore(context) }
        val data = remember(picked, eventList, artwork, noteRevision) {
            CalendarDataProvider.build(
                date = picked,
                events = eventList,
                availableArtwork = artwork,
                customArtwork = overrideStore.customFor(picked),
                bundledArtworkOverride = overrideStore.bundledFor(picked),
                dayNote = noteStore.noteFor(picked)
            )
        }
        CalendarCard(data, onNoteClick = { editingNoteDate = picked })
        OutlinedButton(
            onClick = { editingNoteDate = picked },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ghi chú ngày đã chọn", fontSize = 13.sp)
        }
        OutlinedButton(
            onClick = {
                if (!renderingShare) {
                    renderingShare = true
                    scope.launch {
                        val rendered = withContext(Dispatchers.Default) {
                            runCatching { WallpaperRenderer.render(context, picked, eventList) }.getOrNull()
                        }
                        renderingShare = false
                        if (rendered != null) {
                            shareDate = picked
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
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Text(
                if (renderingShare) "Đang tạo ảnh tờ lịch…" else "Chia sẻ tờ lịch ngày đã chọn",
                Modifier.padding(start = 6.dp),
                fontSize = 13.sp
            )
        }
        if (data.eventsToday.isEmpty()) {
            Text("Chưa có sự kiện trong ngày này.", color = Muted)
        } else {
            data.eventsToday.forEach { event ->
                Text("• " + event.title + " · " + event.type.label, color = Ink)
            }
        }
    }

    val shareBitmapValue = shareBitmap
    val shareDateValue = shareDate
    if (shareBitmapValue != null && shareDateValue != null) {
        CalendarShareDialog(
            date = shareDateValue,
            bitmap = shareBitmapValue,
            onDismiss = { shareBitmap = null; shareDate = null },
            onShare = {
                shareBitmap = null
                shareDate = null
                scope.launch {
                    val opened = CalendarImageSharer.share(context, shareBitmapValue, shareDateValue)
                    Toast.makeText(
                        context,
                        if (opened) "Đã mở khay chia sẻ." else "Không mở được khay chia sẻ.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    editingNoteDate?.let { noteDate ->
        DayNoteDialog(
            date = noteDate,
            initial = noteStore.noteFor(noteDate),
            onDismiss = { editingNoteDate = null },
            onSave = { text ->
                noteStore.save(noteDate, text)
                noteRevision++
                editingNoteDate = null
            }
        )
    }
}
