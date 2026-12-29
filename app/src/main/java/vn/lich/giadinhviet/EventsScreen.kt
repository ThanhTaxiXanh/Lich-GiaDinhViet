package vn.lich.giadinhviet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventsScreen(
    events: List<FamilyEvent>,
    onAdd: (FamilyEvent) -> Unit,
    onUpdate: (FamilyEvent) -> Unit,
    onDelete: (FamilyEvent) -> Unit
) {
    val today = remember { LocalDate.now() }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Tất cả") }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FamilyEvent?>(null) }
    var deleting by remember { mutableStateOf<FamilyEvent?>(null) }

    val filterOptions = listOf("Tất cả") + EventType.entries.map { it.label }
    val visible = events
        .filter { filter == "Tất cả" || it.type.label == filter }
        .filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.note.contains(query, ignoreCase = true)
        }
        .sortedWith(
            compareBy({ EventRecurrence.daysUntil(it, today) ?: Long.MAX_VALUE }, { it.title })
        )

    Page {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Heading("Sổ sự kiện gia đình")
            OutlinedButton(onClick = { creating = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Thêm", Modifier.padding(start = 6.dp))
            }
        }
        Text("Lưu giữ sinh nhật, ngày giỗ, ngày cưới và những dịp sum họp của gia đình.", color = Muted)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Tìm kiếm sự kiện") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filterOptions) { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option, fontSize = 12.sp) }
                )
            }
        }
        if (visible.isEmpty()) {
            Text(
                if (events.isEmpty()) "Chưa có sự kiện nào. Hãy tạo sự kiện đầu tiên."
                else "Không tìm thấy sự kiện phù hợp.",
                color = Muted
            )
        }
        visible.forEach { event ->
            EventRow(
                event = event,
                today = today,
                onEdit = { editing = event },
                onDelete = { deleting = event }
            )
        }
    }

    if (creating) {
        EventEditorDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { event -> onAdd(event); creating = false }
        )
    }
    editing?.let { event ->
        key(event.id) {
            EventEditorDialog(
                initial = event,
                onDismiss = { editing = null },
                onSave = { updated -> onUpdate(updated); editing = null }
            )
        }
    }
    deleting?.let { event ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xóa sự kiện") },
            text = { Text("Xóa \"" + event.title + "\" khỏi sổ sự kiện gia đình?") },
            confirmButton = {
                TextButton(onClick = { onDelete(event); deleting = null }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun EventRow(
    event: FamilyEvent,
    today: LocalDate,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val anchor = event.solarDate
    val days = EventRecurrence.daysUntil(event, today)
    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(event.title, color = Ink, fontWeight = FontWeight.Bold)
                    Text(event.type.label, color = Red, fontSize = 12.sp)
                    if (event.isLunar) {
                        val lunar = anchor?.let { VietnameseLunarCalendar.fromSolar(it) }
                        Text(
                            "Âm lịch " + (lunar?.day ?: "?") + "/" + (lunar?.month ?: "?") +
                                " · Dương lịch " + (anchor?.let { it.dayOfMonth.toString() + "/" + it.monthValue + "/" + it.year } ?: event.date),
                            color = Muted, fontSize = 12.sp
                        )
                    } else {
                        Text(
                            anchor?.let { it.dayOfMonth.toString() + "/" + it.monthValue + "/" + it.year } ?: event.date,
                            color = Muted, fontSize = 12.sp
                        )
                    }
                    if (event.repeatYearly) Text("Lặp lại hằng năm", color = Muted, fontSize = 12.sp)
                    if (event.note.isNotBlank()) Text(event.note, color = Ink, fontSize = 12.sp)
                }
                days?.let { remaining ->
                    Text(
                        if (remaining == 0L) "Hôm nay" else "Còn $remaining ngày",
                        color = Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onEdit) { Text("Sửa", fontSize = 13.sp) }
                TextButton(onClick = onDelete) { Text("Xóa", fontSize = 13.sp) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventEditorDialog(
    initial: FamilyEvent?,
    onDismiss: () -> Unit,
    onSave: (FamilyEvent) -> Unit
) {
    val today = remember { LocalDate.now() }
    val lunarNow = remember { VietnameseLunarCalendar.fromSolar(today) }
    val initialLunar = remember(initial) { initial?.let { EventRecurrence.lunarDayMonth(it) } }
    val milestoneOptions = remember(initial) {
        (listOf(30, 14, 7, 3, 1, 0) + (initial?.remindDays ?: emptyList()))
            .filter { it in 0..30 }
            .distinct()
            .sortedDescending()
    }

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: EventType.BIRTHDAY) }
    var isLunar by remember { mutableStateOf(initial?.isLunar ?: false) }
    var repeatYearly by remember { mutableStateOf(initial?.repeatYearly ?: true) }
    var selectedMilestones by remember {
        mutableStateOf((initial?.remindDays ?: listOf(0)).filter { it in 0..30 }.toSet())
    }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var solarText by remember { mutableStateOf(if (initial != null && !initial.isLunar) initial.date else today.toString()) }
    var lunarDayText by remember { mutableStateOf(initialLunar?.first?.toString() ?: "") }
    var lunarMonthText by remember { mutableStateOf(initialLunar?.second?.toString() ?: "") }
    var typeMenuOpen by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Thêm sự kiện" else "Sửa sự kiện") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên sự kiện") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(onClick = { typeMenuOpen = true }) { Text(type.label) }
                    DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                        EventType.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { type = option; typeMenuOpen = false }
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isLunar, onCheckedChange = { isLunar = it })
                    Text("Sự kiện theo ngày âm lịch", color = Ink, fontSize = 13.sp)
                }
                if (isLunar) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lunarDayText,
                            onValueChange = { lunarDayText = it },
                            label = { Text("Ngày âm (1-30)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lunarMonthText,
                            onValueChange = { lunarMonthText = it },
                            label = { Text("Tháng âm (1-12)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val preview = lunarPreview(lunarDayText, lunarMonthText, lunarNow.year)
                    Text(
                        preview?.let { "Dương lịch: ${it.dayOfMonth}/${it.monthValue}/${it.year}" }
                            ?: "Nhập ngày và tháng âm lịch hợp lệ.",
                        color = if (preview == null) Muted else Red,
                        fontSize = 12.sp
                    )
                } else {
                    OutlinedTextField(
                        value = solarText,
                        onValueChange = { solarText = it },
                        label = { Text("Ngày dương (yyyy-MM-dd)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeatYearly, onCheckedChange = { repeatYearly = it })
                    Text("Lặp lại hằng năm", color = Ink, fontSize = 13.sp)
                }
                Text("Mốc nhắc trước ngày diễn ra", color = Ink, fontSize = 13.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(milestoneOptions) { day ->
                        val selected = day in selectedMilestones
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedMilestones = if (selected) selectedMilestones - day
                                else selectedMilestones + day
                            },
                            label = {
                                Text(if (day == 0) "Đúng ngày" else "Trước $day ngày", fontSize = 12.sp)
                            }
                        )
                    }
                }
                Text(
                    if (selectedMilestones.isEmpty()) "Chưa chọn mốc nhắc nào cho sự kiện này."
                    else "Đã chọn " + selectedMilestones.size + " mốc nhắc.",
                    color = Muted,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Ghi chú") },
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Red, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmedTitle = title.trim()
                if (trimmedTitle.isBlank()) {
                    error = "Vui lòng nhập tên sự kiện."
                    return@TextButton
                }
                val anchor: LocalDate? = if (isLunar) {
                    lunarPreview(lunarDayText, lunarMonthText, lunarNow.year)
                } else {
                    runCatching { LocalDate.parse(solarText.trim()) }.getOrNull()
                }
                if (anchor == null) {
                    error = if (isLunar) "Ngày âm chưa hợp lệ." else "Ngày chưa đúng định dạng yyyy-MM-dd."
                    return@TextButton
                }
                val remind = selectedMilestones.sortedDescending()
                onSave(
                    FamilyEvent(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        title = trimmedTitle,
                        date = anchor.toString(),
                        type = type,
                        isLunar = isLunar,
                        repeatYearly = repeatYearly,
                        remindDays = remind,
                        note = note.trim()
                    )
                )
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

private fun lunarPreview(dayText: String, monthText: String, lunarYear: Int): LocalDate? {
    val day = dayText.trim().toIntOrNull() ?: return null
    val month = monthText.trim().toIntOrNull() ?: return null
    if (day !in 1..30 || month !in 1..12) return null
    return VietnameseLunarCalendar.toSolar(day, month, lunarYear)
}
