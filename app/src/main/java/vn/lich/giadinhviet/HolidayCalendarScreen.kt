package vn.lich.giadinhviet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/**
 * New screen "Lịch đỏ và ngày lễ", opened from the card of the same name in
 * Settings: a year selector followed by one card per month listing the solar
 * holidays and the lunar observances of that month. Tapping a line opens that
 * day's tờ lịch in the Month tab.
 */
@Composable
internal fun HolidayCalendarScreen(
    onBack: () -> Unit,
    onOpenDate: (LocalDate) -> Unit
) {
    val thisYear = remember { LocalDate.now().year }
    var year by rememberSaveable {
        mutableStateOf(thisYear.coerceIn(HolidayCalendar.SUPPORTED_YEARS.first, HolidayCalendar.SUPPORTED_YEARS.last))
    }
    val entries = remember(year) { HolidayCalendar.forYear(year) }

    Page {
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text("Cài đặt", Modifier.padding(start = 4.dp), fontSize = 13.sp, color = Ink)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = {
                if (year > HolidayCalendar.SUPPORTED_YEARS.first) year -= 1
            }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Năm trước")
            }
            Text("Năm $year", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            TextButton(onClick = {
                if (year < HolidayCalendar.SUPPORTED_YEARS.last) year += 1
            }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Năm sau")
            }
        }

        if (entries.isEmpty()) {
            Text("Năm này chưa có dữ liệu ngày lễ.", color = Muted)
        }

        (1..12).forEach { month ->
            val monthEntries = entries.filter { it.solar.monthValue == month }
            if (monthEntries.isNotEmpty()) {
                MonthHolidayCard(month = month, entries = monthEntries, onOpenDate = onOpenDate)
            }
        }

        Text(
            "Ngày lễ truyền thống được tính theo âm lịch bằng cùng bộ máy lịch của tờ lịch; " +
                "ngày âm hiển thị bên dưới tên ngày lễ.",
            color = Muted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun MonthHolidayCard(month: Int, entries: List<HolidayEntry>, onOpenDate: (LocalDate) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text("Tháng $month", color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            entries.forEach { entry ->
                HolidayRow(entry, onClick = { onOpenDate(entry.solar) })
            }
        }
    }
}

@Composable
private fun HolidayRow(entry: HolidayEntry, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            entry.solar.dayOfMonth.toString() + "/" + entry.solar.monthValue,
            color = Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.width(52.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(entry.name, color = Red, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                "Âm lịch " + entry.lunar.day + "/" + entry.lunar.month + (if (entry.lunar.isLeapMonth) " (nhuận)" else ""),
                color = Muted,
                fontSize = 11.sp
            )
        }
        Text(VietnameseWeekdays.short(entry.solar), color = Muted, fontSize = 11.sp)
    }
}
