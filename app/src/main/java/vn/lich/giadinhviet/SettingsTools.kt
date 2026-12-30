package vn.lich.giadinhviet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** Day/month/year solar or lunar input, typed on the numeric keyboard. */
@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    maxLength: Int = 4
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter { it.isDigit() }.take(maxLength)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun DateFields(
    day: String,
    month: String,
    year: String,
    onDay: (String) -> Unit,
    onMonth: (String) -> Unit,
    onYear: (String) -> Unit,
    dayLabel: String = "Ngày"
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(day, onDay, dayLabel, Modifier.weight(1f), 2)
        NumberField(month, onMonth, "Tháng", Modifier.weight(1f), 2)
        NumberField(year, onYear, "Năm", Modifier.weight(1.3f), 4)
    }
}

@Composable
private fun ToolBackRow(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Text("Cài đặt", Modifier.padding(start = 4.dp), fontSize = 13.sp)
        }
    }
}

@Composable
private fun ResultCard(title: String, rows: List<Pair<String, String>>) {
    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            rows.forEach { (label, value) ->
                Row(Modifier.fillMaxWidth()) {
                    Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(0.42f))
                    Text(value, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.58f))
                }
            }
        }
    }
}

private fun formatDate(date: LocalDate): String =
    date.dayOfMonth.toString() + "/" + date.monthValue + "/" + date.year

private fun formatLunar(lunar: LunarDate): String =
    lunar.day.toString() + "/" + lunar.month + "/" + lunar.year + (if (lunar.isLeapMonth) " (nhuận)" else "")

private const val RANGE_HINT = "Năm hỗ trợ từ 1900 đến 2100."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SolarLunarToolScreen(onBack: () -> Unit) {
    var lunarToSolarMode by rememberSaveable { mutableStateOf(false) }
    var dayText by rememberSaveable { mutableStateOf("") }
    var monthText by rememberSaveable { mutableStateOf("") }
    var yearText by rememberSaveable { mutableStateOf("") }
    var leapMonth by rememberSaveable { mutableStateOf(false) }

    Page {
        ToolBackRow(onBack)
        Heading("Đổi ngày Âm ↔ Dương")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !lunarToSolarMode,
                onClick = { lunarToSolarMode = false },
                label = { Text("Dương → Âm", fontSize = 12.sp) }
            )
            FilterChip(
                selected = lunarToSolarMode,
                onClick = { lunarToSolarMode = true },
                label = { Text("Âm → Dương", fontSize = 12.sp) }
            )
        }
        Text(
            if (lunarToSolarMode) "Nhập ngày âm lịch để xem ngày dương lịch tương ứng."
            else "Nhập ngày dương lịch để xem ngày âm lịch và Can Chi.",
            color = Muted, fontSize = 12.sp
        )
        DateFields(
            day = dayText,
            month = monthText,
            year = yearText,
            onDay = { dayText = it },
            onMonth = { monthText = it },
            onYear = { yearText = it },
            dayLabel = if (lunarToSolarMode) "Ngày âm" else "Ngày"
        )
        if (lunarToSolarMode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = leapMonth, onCheckedChange = { leapMonth = it })
                Text("Tháng nhuận", color = Ink, fontSize = 13.sp)
            }
        }

        val day = dayText.toIntOrNull()
        val month = monthText.toIntOrNull()
        val year = yearText.toIntOrNull()
        if (day == null || month == null || year == null) {
            Text(
                "Nhập đủ ngày, tháng, năm bằng bàn phím số.",
                color = Muted, fontSize = 12.sp
            )
        } else if (!lunarToSolarMode) {
            val lunar = DateTools.solarToLunar(day, month, year)
            if (lunar == null) {
                Text("Ngày dương chưa hợp lệ. $RANGE_HINT", color = Red, fontSize = 12.sp)
            } else {
                ResultCard(
                    "Kết quả",
                    listOf(
                        "Ngày âm" to formatLunar(lunar),
                        "Can Chi ngày" to lunar.canChiDay,
                        "Can Chi tháng" to lunar.canChiMonth,
                        "Can Chi năm" to lunar.canChiYear
                    )
                )
            }
        } else {
            val solar = DateTools.lunarToSolar(day, month, year, leapMonth)
            if (solar == null) {
                Text(
                    "Ngày âm chưa hợp lệ: tháng âm chỉ có 29 hoặc 30 ngày, và tháng nhuận phải đúng năm. $RANGE_HINT",
                    color = Red, fontSize = 12.sp
                )
            } else {
                val lunar = VietnameseLunarCalendar.fromSolar(solar)
                ResultCard(
                    "Kết quả",
                    listOf(
                        "Ngày dương" to formatDate(solar),
                        "Thứ" to VietnameseWeekdays.full(solar),
                        "Can Chi ngày" to lunar.canChiDay
                    )
                )
            }
        }
    }
}

@Composable
internal fun DayDistanceToolScreen(onBack: () -> Unit) {
    var firstDay by rememberSaveable { mutableStateOf("") }
    var firstMonth by rememberSaveable { mutableStateOf("") }
    var firstYear by rememberSaveable { mutableStateOf("") }
    var secondDay by rememberSaveable { mutableStateOf("") }
    var secondMonth by rememberSaveable { mutableStateOf("") }
    var secondYear by rememberSaveable { mutableStateOf("") }

    Page {
        ToolBackRow(onBack)
        Heading("Khoảng cách giữa hai ngày")
        Text("Nhập hai ngày dương lịch, mỗi ngày gồm ngày, tháng, năm.", color = Muted, fontSize = 12.sp)

        Text("Ngày thứ nhất", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        DateFields(
            day = firstDay, month = firstMonth, year = firstYear,
            onDay = { firstDay = it }, onMonth = { firstMonth = it }, onYear = { firstYear = it }
        )
        Text("Ngày thứ hai", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        DateFields(
            day = secondDay, month = secondMonth, year = secondYear,
            onDay = { secondDay = it }, onMonth = { secondMonth = it }, onYear = { secondYear = it }
        )

        val first = DateTools.solarDate(
            firstDay.toIntOrNull() ?: 0,
            firstMonth.toIntOrNull() ?: 0,
            firstYear.toIntOrNull() ?: 0
        )
        val second = DateTools.solarDate(
            secondDay.toIntOrNull() ?: 0,
            secondMonth.toIntOrNull() ?: 0,
            secondYear.toIntOrNull() ?: 0
        )
        if (firstDay.isBlank() || firstMonth.isBlank() || firstYear.isBlank() ||
            secondDay.isBlank() || secondMonth.isBlank() || secondYear.isBlank()
        ) {
            Text("Nhập đủ cả hai ngày bằng bàn phím số.", color = Muted, fontSize = 12.sp)
        } else if (first == null || second == null) {
            Text("Một trong hai ngày chưa hợp lệ. $RANGE_HINT", color = Red, fontSize = 12.sp)
        } else {
            ResultCard(
                "Kết quả",
                listOf(
                    "Ngày thứ nhất" to formatDate(first),
                    "Ngày thứ hai" to formatDate(second),
                    "Khoảng cách" to DateTools.daysBetween(first, second).toString() + " ngày"
                )
            )
        }
    }
}

@Composable
internal fun CanChiToolScreen(onBack: () -> Unit) {
    var dayText by rememberSaveable { mutableStateOf("") }
    var monthText by rememberSaveable { mutableStateOf("") }
    var yearText by rememberSaveable { mutableStateOf("") }
    var birthYearText by rememberSaveable { mutableStateOf("") }

    Page {
        ToolBackRow(onBack)
        Heading("Tra Can Chi")
        Text("Can Chi của một ngày", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Nhập ngày dương lịch để xem Can Chi ngày, tháng, năm âm lịch tương ứng.", color = Muted, fontSize = 12.sp)
        DateFields(
            day = dayText, month = monthText, year = yearText,
            onDay = { dayText = it }, onMonth = { monthText = it }, onYear = { yearText = it }
        )
        val day = dayText.toIntOrNull()
        val month = monthText.toIntOrNull()
        val year = yearText.toIntOrNull()
        val solar = if (day != null && month != null && year != null) DateTools.solarDate(day, month, year) else null
        val lunar = if (solar != null) VietnameseLunarCalendar.fromSolar(solar) else null
        if (day == null || month == null || year == null) {
            Text(
                "Nhập đủ ngày, tháng, năm bằng bàn phím số.",
                color = Muted, fontSize = 12.sp
            )
        } else if (solar == null || lunar == null) {
            Text("Ngày dương chưa hợp lệ. $RANGE_HINT", color = Red, fontSize = 12.sp)
        } else {
            ResultCard(
                "Ngày " + formatDate(solar),
                listOf(
                    "Âm lịch" to formatLunar(lunar),
                    "Can Chi ngày" to lunar.canChiDay,
                    "Can Chi tháng" to lunar.canChiMonth,
                    "Can Chi năm" to lunar.canChiYear
                )
            )
        }

        Text("Can Chi năm sinh", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Nhập năm sinh dương lịch để xem Can Chi của năm tuổi.", color = Muted, fontSize = 12.sp)
        NumberField(
            value = birthYearText,
            onValueChange = { birthYearText = it },
            label = "Năm sinh",
            modifier = Modifier.fillMaxWidth(),
            maxLength = 4
        )
        val birthYear = birthYearText.toIntOrNull()
        if (birthYear == null) {
            Text("Nhập năm sinh bằng bàn phím số.", color = Muted, fontSize = 12.sp)
        } else {
            val canChi = DateTools.yearCanChi(birthYear)
            if (canChi == null) {
                Text("Năm sinh chưa hợp lệ. $RANGE_HINT", color = Red, fontSize = 12.sp)
            } else {
                ResultCard(
                    "Năm " + birthYear,
                    listOf("Can Chi năm" to canChi)
                )
            }
        }
    }
}

@Composable
internal fun GoodDayToolScreen(onBack: () -> Unit) {
    var dayText by rememberSaveable { mutableStateOf("") }
    var monthText by rememberSaveable { mutableStateOf("") }
    var yearText by rememberSaveable { mutableStateOf("") }

    Page {
        ToolBackRow(onBack)
        Heading("Tra cứu ngày tốt")
        Text(
            "Nhập ngày dương lịch để xem ngày âm, Can Chi, Trực, ngày hoàng đạo hay hắc đạo và giờ hoàng đạo. " +
                "Kết quả dùng đúng quy tắc Trực và giờ hoàng đạo của tờ lịch trong ứng dụng.",
            color = Muted, fontSize = 12.sp
        )
        DateFields(
            day = dayText, month = monthText, year = yearText,
            onDay = { dayText = it }, onMonth = { monthText = it }, onYear = { yearText = it }
        )
        val day = dayText.toIntOrNull()
        val month = monthText.toIntOrNull()
        val year = yearText.toIntOrNull()
        val date = if (day != null && month != null && year != null) {
            DateTools.solarDate(day, month, year)
        } else {
            null
        }
        if (day == null || month == null || year == null) {
            Text("Nhập đủ ngày, tháng, năm bằng bàn phím số.", color = Muted, fontSize = 12.sp)
        } else if (date == null) {
            Text("Ngày dương chưa hợp lệ. $RANGE_HINT", color = Red, fontSize = 12.sp)
        } else {
            val info = GoodDayLookup.forDate(date)
            ResultCard(
                "Ngày " + formatDate(date),
                listOf(
                    "Thứ" to VietnameseWeekdays.full(date),
                    "Âm lịch" to formatLunar(info.lunar),
                    "Can Chi ngày" to info.lunar.canChiDay,
                    "Trực" to info.truc,
                    "Đánh giá" to GoodDayLookup.qualityLabel(info.isHoangDao),
                    "Tiết khí" to info.solarTerm,
                    "Giờ hoàng đạo" to info.goodHours.joinToString(", ")
                )
            )
            val next = GoodDayLookup.nextGoodDays(date, 4)
            if (next.isNotEmpty()) {
                ResultCard(
                    "Ngày hoàng đạo sắp tới",
                    next.map { goodDate ->
                        val lunar = VietnameseLunarCalendar.fromSolar(goodDate)
                        val truc = VietnameseAlmanac.truc(
                            lunar.month, VietnameseLunarCalendar.dayChiIndex(goodDate)
                        )
                        ("Trực " + truc) to (VietnameseWeekdays.full(goodDate) + ", " + formatDate(goodDate))
                    }
                )
            }
        }
    }
}
