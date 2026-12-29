package vn.lich.giadinhviet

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun MonthScreen(today: LocalDate, events: List<FamilyEvent>) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by rememberSaveable { mutableStateOf(today.toString()) }
    val offset = month.atDay(1).dayOfWeek.value - 1
    val cells: List<LocalDate?> = buildList {
        repeat(offset) { add(null) }
        (1..month.lengthOfMonth()).forEach { add(month.atDay(it)) }
        while (size % 7 != 0) add(null)
    }
    val eventList = events.toList()
    val context = LocalContext.current
    val artwork = remember { availableArtwork(context) }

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
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().height(350.dp),
            userScrollEnabled = false
        ) {
            items(cells) { date ->
                if (date == null) {
                    Box(Modifier.padding(3.dp).height(48.dp))
                } else {
                    val lunar = remember(date) { VietnameseLunarCalendar.fromSolar(date) }
                    val marked = remember(date, eventList) { eventList.any { EventRecurrence.occursOn(it, date) } }
                    Column(
                        Modifier.padding(3.dp).height(48.dp).fillMaxWidth()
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
                        Text(date.dayOfMonth.toString(), color = if (date == today) Red else Ink, fontWeight = FontWeight.Bold)
                        Text(lunar.day.toString(), color = Muted, fontSize = 9.sp)
                        if (marked) Text("•", color = Red, fontSize = 10.sp, lineHeight = 10.sp)
                    }
                }
            }
        }

        val picked = runCatching { LocalDate.parse(selectedDate) }.getOrDefault(today)
        val data = remember(picked, eventList, artwork) {
            CalendarDataProvider.build(picked, eventList, artwork)
        }
        CalendarCard(data)
        if (data.eventsToday.isEmpty()) {
            Text("Chưa có sự kiện trong ngày này.", color = Muted)
        } else {
            data.eventsToday.forEach { event ->
                Text("• " + event.title + " · " + event.type.label, color = Ink)
            }
        }
    }
}
