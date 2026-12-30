package vn.lich.giadinhviet

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventsScreen(
    today: LocalDate,
    events: List<FamilyEvent>,
    onAdd: (FamilyEvent) -> Unit,
    onUpdate: (FamilyEvent) -> Unit,
    onDelete: (FamilyEvent) -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Tất cả") }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FamilyEvent?>(null) }
    var deleting by remember { mutableStateOf<FamilyEvent?>(null) }
    var viewingPhoto by remember { mutableStateOf<Pair<FamilyEvent, String>?>(null) }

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
                onDelete = { deleting = event },
                onPhotoClick = { name -> viewingPhoto = event to name }
            )
        }
    }

    if (creating) {
        EventEditorDialog(
            initial = null,
            today = today,
            onDismiss = { creating = false },
            onSave = { event -> onAdd(event); creating = false }
        )
    }
    editing?.let { event ->
        key(event.id) {
            EventEditorDialog(
                initial = event,
                today = today,
                onDismiss = { editing = null },
                onSave = { updated -> onUpdate(updated); editing = null }
            )
        }
    }
    deleting?.let { event ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xóa sự kiện") },
            text = { Text("Xóa \"" + event.title + "\" khỏi sổ sự kiện gia đình? Ảnh đính kèm cũng bị xóa.") },
            confirmButton = {
                TextButton(onClick = { onDelete(event); deleting = null }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Hủy") } }
        )
    }

    viewingPhoto?.let { (event, photoName) ->
        EventPhotoViewerDialog(
            eventTitle = event.title,
            bitmap = rememberPhotoBitmap(event.id, photoName, 900),
            onDismiss = { viewingPhoto = null },
            onDelete = {
                EventPhotoStore(context).delete(event.id, photoName)
                onUpdate(event.copy(photos = event.photos - photoName))
                viewingPhoto = null
            }
        )
    }
}

@Composable
private fun EventRow(
    event: FamilyEvent,
    today: LocalDate,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    val context = LocalContext.current
    val anchor = event.solarDate
    val days = EventRecurrence.daysUntil(event, today)
    val photoStore = remember(context) { EventPhotoStore(context) }
    val visiblePhotos = remember(event.id, event.photos) {
        event.photos.filter { photoStore.exists(event.id, it) }
    }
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
            if (visiblePhotos.isNotEmpty()) {
                EventPhotoStrip(event.id, visiblePhotos, onPhotoClick = onPhotoClick)
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { shareEventText(context, event, today) }) { Text("Chia sẻ", fontSize = 13.sp) }
                TextButton(onClick = onEdit) { Text("Sửa", fontSize = 13.sp) }
                TextButton(onClick = onDelete) { Text("Xóa", fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun EventPhotoStrip(
    eventId: String,
    photos: List<String>,
    onPhotoClick: (String) -> Unit,
    thumbSize: Int = 68
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(photos) { name ->
            val bitmap = rememberPhotoBitmap(eventId, name, 220)
            Box(
                Modifier.size(thumbSize.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Paper)
                    .clickable { onPhotoClick(name) },
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Ảnh đính kèm của sự kiện",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("…", color = Muted)
                }
            }
        }
    }
}

@Composable
private fun rememberPhotoBitmap(eventId: String, name: String, maxSize: Int): ImageBitmap? {
    val context = LocalContext.current
    val state = remember(eventId, name, maxSize) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(eventId, name, maxSize) {
        state.value = withContext(Dispatchers.IO) {
            runCatching {
                val file = EventPhotoStore(context).file(eventId, name)
                if (!file.isFile) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                file.inputStream().use { BitmapFactory.decodeStream(it, null, bounds) }
                val sample = EventPhotoRules.sampleSizeFor(bounds.outWidth, bounds.outHeight, maxSize)
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                file.inputStream().use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
            }.getOrNull()
        }
    }
    return state.value
}

@Composable
private fun EventPhotoViewerDialog(
    eventTitle: String,
    bitmap: ImageBitmap?,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(eventTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Ảnh đính kèm của sự kiện",
                        modifier = Modifier.fillMaxWidth().height(360.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text("Không mở được ảnh này.", color = Muted)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDelete) { Text("Xóa ảnh") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventEditorDialog(
    initial: FamilyEvent?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (FamilyEvent) -> Unit
) {
    val lunarNow = remember(today) { VietnameseLunarCalendar.fromSolar(today) }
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
    val context = LocalContext.current
    val photoStore = remember(context) { EventPhotoStore(context) }
    val eventId = remember { initial?.id ?: UUID.randomUUID().toString() }
    var photos by remember { mutableStateOf(initial?.photos ?: emptyList()) }
    var viewingPhotoName by remember { mutableStateOf<String?>(null) }
    var importingPhoto by remember { mutableStateOf(false) }
    val photoScope = rememberCoroutineScope()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importingPhoto = true
        photoScope.launch {
            val name = withContext(Dispatchers.IO) { photoStore.importFromUri(eventId, uri) }
            importingPhoto = false
            if (name == null) {
                error = "Không đọc được ảnh đã chọn. Hãy thử ảnh khác."
            } else {
                photos = photos + name
                error = null
            }
        }
    }

    fun cancelDialog() {
        if (initial == null) {
            photoStore.deleteAll(eventId)
        } else {
            EventPhotoRules.addedFiles(initial.photos, photos).forEach { photoStore.delete(eventId, it) }
        }
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = { cancelDialog() },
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
                    val previewLunar = preview?.let { VietnameseLunarCalendar.fromSolar(it) }
                    val previewText = if (preview == null) {
                        "Nhập ngày và tháng âm lịch hợp lệ."
                    } else if (previewLunar != null && previewLunar.year != lunarNow.year) {
                        "Tháng này năm nay chỉ có 29 ngày; mốc được lưu là ngày " +
                            lunarDayText.trim() + " âm lịch."
                    } else {
                        "Dương lịch: " + preview.dayOfMonth + "/" + preview.monthValue + "/" + preview.year
                    }
                    Text(
                        previewText,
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
                Text("Ảnh đính kèm", color = Ink, fontSize = 13.sp)
                if (photos.isNotEmpty()) {
                    EventPhotoStrip(
                        eventId = eventId,
                        photos = photos,
                        onPhotoClick = { viewingPhotoName = it },
                        thumbSize = 64
                    )
                } else {
                    Text("Chưa có ảnh nào cho sự kiện này.", color = Muted, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { if (!importingPhoto) pickPhoto.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (importingPhoto) "Đang đọc ảnh…" else "Thêm ảnh", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = {
                        val trimmedTitle = title.trim()
                        if (trimmedTitle.isBlank()) {
                            error = "Vui lòng nhập tên sự kiện."
                            return@OutlinedButton
                        }
                        val anchor: LocalDate? = if (isLunar) {
                            lunarPreview(lunarDayText, lunarMonthText, lunarNow.year)
                        } else {
                            runCatching { LocalDate.parse(solarText.trim()) }.getOrNull()
                        }
                        if (anchor == null) {
                            error = if (isLunar) "Ngày âm chưa hợp lệ." else "Ngày chưa đúng định dạng yyyy-MM-dd."
                            return@OutlinedButton
                        }
                        shareEventText(
                            context,
                            FamilyEvent(
                                id = eventId,
                                title = trimmedTitle,
                                date = anchor.toString(),
                                type = type,
                                isLunar = isLunar,
                                repeatYearly = repeatYearly,
                                remindDays = selectedMilestones.sortedDescending(),
                                note = note.trim(),
                                photos = photos
                            ),
                            today
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Chia sẻ sự kiện", fontSize = 13.sp)
                }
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
                EventPhotoRules.removedFiles(initial?.photos ?: emptyList(), photos)
                    .forEach { photoStore.delete(eventId, it) }
                onSave(
                    FamilyEvent(
                        id = eventId,
                        title = trimmedTitle,
                        date = anchor.toString(),
                        type = type,
                        isLunar = isLunar,
                        repeatYearly = repeatYearly,
                        remindDays = remind,
                        note = note.trim(),
                        photos = photos
                    )
                )
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = { cancelDialog() }) { Text("Hủy") } }
    )

    viewingPhotoName?.let { name ->
        EventPhotoViewerDialog(
            eventTitle = title.ifBlank { "Ảnh đính kèm" },
            bitmap = rememberPhotoBitmap(eventId, name, 900),
            onDismiss = { viewingPhotoName = null },
            onDelete = {
                photos = photos - name
                viewingPhotoName = null
            }
        )
    }
}

private fun lunarPreview(dayText: String, monthText: String, lunarYear: Int): LocalDate? {
    val day = dayText.trim().toIntOrNull() ?: return null
    val month = monthText.trim().toIntOrNull() ?: return null
    if (day !in 1..30 || month !in 1..12) return null
    return DateTools.lunarAnchor(day, month, lunarYear)
}
