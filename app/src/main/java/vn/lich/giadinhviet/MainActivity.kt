package vn.lich.giadinhviet

import android.app.WallpaperManager
import android.os.Bundle
import android.widget.Toast
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Paper = Color(0xFFF4E8CD)
private val CardPaper = Color(0xFFFFF8E8)
private val Ink = Color(0xFF173B4A)
private val Red = Color(0xFF9F3329)
private val Muted = Color(0xFF705F4B)
private enum class MainTab(val title: String) {
    TODAY("Hôm Nay"), MONTH("Lịch Tháng"), EVENTS("Sự Kiện"), PRAYERS("Văn Khấn"), SETTINGS("Cài Đặt")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { CalendarApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarApp() {
    var selected by rememberSaveable { mutableStateOf(MainTab.TODAY.name) }
    val context = LocalContext.current
    val today = LocalDate.now()
    val store = remember { EventStore(context) }
    val events = remember { mutableStateListOf<FamilyEvent>().also { it.addAll(store.readAll()) } }
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    fun showWallpaperPreview() {
        previewBitmap = WallpaperRenderer.render(context, today, events.toList())
    }
    fun applyWallpaper(bitmap: android.graphics.Bitmap) {
        try {
            WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
            Toast.makeText(context, "Đã đặt ảnh lịch cho màn hình khóa.", Toast.LENGTH_LONG).show()
            previewBitmap = null
        } catch (e: Exception) {
            Toast.makeText(context, "Không thể đặt ảnh lịch: " + (e.localizedMessage ?: "lỗi hệ thống"), Toast.LENGTH_LONG).show()
        }
    }
    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("Lịch - Gia Đình Việt", color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    Text("Giữ nếp nhà, gìn giữ thời gian", color = Muted, fontSize = 11.sp)
                }
            }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper))
        },
        bottomBar = {
            NavigationBar(containerColor = CardPaper) {
                MainTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        MainTab.TODAY -> Icons.Default.Today
                        MainTab.MONTH -> Icons.Default.CalendarMonth
                        MainTab.EVENTS -> Icons.Default.Event
                        MainTab.PRAYERS -> Icons.Default.MenuBook
                        MainTab.SETTINGS -> Icons.Default.Settings
                    }
                    NavigationBarItem(
                        selected = selected == tab.name,
                        onClick = { selected = tab.name },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 10.sp, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (MainTab.valueOf(selected)) {
                MainTab.TODAY -> TodayScreen(today, events, ::showWallpaperPreview)
                MainTab.MONTH -> MonthScreen(today, events)
                MainTab.EVENTS -> EventsScreen(events) { title, date ->
                    val event = FamilyEvent(title = title, date = date)
                    store.add(event)
                    events.add(event)
                }
                MainTab.PRAYERS -> PrayersScreen()
                MainTab.SETTINGS -> SettingsScreen(context, ::showWallpaperPreview)
            }
        }
    }
    previewBitmap?.let { bitmap ->
        WallpaperPreviewDialog(
            bitmap = bitmap,
            onDismiss = { previewBitmap = null },
            onApply = { applyWallpaper(bitmap) }
        )
    }
}

@Composable
private fun WallpaperPreviewDialog(
    bitmap: android.graphics.Bitmap,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Xem trước ảnh màn hình khóa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Bản xem trước tờ lịch gia đình",
                    modifier = Modifier.fillMaxWidth().height(430.dp),
                    contentScale = ContentScale.Fit
                )
                Text("Ảnh chỉ được áp dụng sau khi bạn nhấn nút bên dưới.", color = Muted, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = onApply) { Text("Đặt màn hình khóa") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Đóng") } }
    )
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun TodayScreen(date: LocalDate, events: List<FamilyEvent>, onWallpaper: () -> Unit) {
    val lunar = remember(date) { VietnameseLunarCalendar.fromSolar(date) }
    val dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE, dd 'tháng' MM yyyy", Locale("vi", "VN")))
    Page {
        Card(colors = CardDefaults.cardColors(containerColor = CardPaper), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dateLabel.replaceFirstChar { it.uppercase(Locale("vi", "VN")) }, color = Muted)
                Text(date.dayOfMonth.toString(), color = Ink, fontSize = 88.sp, fontWeight = FontWeight.Bold)
                Text("Tháng " + date.monthValue + " năm " + date.year, color = Ink, fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                Text("Âm lịch " + lunar.day + "/" + lunar.month, color = Red, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Năm " + lunar.canChiYear + " · Ngày " + lunar.canChiDay, color = Muted)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE7D4AA))) {
            Column(Modifier.padding(16.dp)) {
                Heading("TỜ LỊCH CỦA GIA ĐÌNH")
                Text("Phong cách giấy cổ điển · Tranh minh họa theo ngày", color = Muted)
                OutlinedButton(onClick = onWallpaper, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Wallpaper, contentDescription = null)
                    Text("Đặt ảnh lịch màn hình khóa", Modifier.padding(start = 8.dp))
                }
            }
        }
        Heading("Sự kiện gia đình sắp tới")
        if (events.isEmpty()) Text("Chưa có sự kiện. Thêm sinh nhật, ngày giỗ hoặc kỷ niệm trong tab Sự Kiện.", color = Muted)
        events.sortedBy { it.date }.take(5).forEach { EventCard(it) }
    }
}

@Composable
private fun MonthScreen(today: LocalDate, events: List<FamilyEvent>) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by rememberSaveable { mutableStateOf(today.toString()) }
    val offset = month.atDay(1).dayOfWeek.value % 7
    val cells: List<LocalDate?> = buildList {
        repeat(offset) { add(null) }
        (1..month.lengthOfMonth()).forEach { add(month.atDay(it)) }
        while (size % 7 != 0) add(null)
    }
    Page {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ChevronLeft, null) }
            Text(month.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("vi", "VN")) + " " + month.year, color = Ink, fontWeight = FontWeight.Bold)
            TextButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ChevronRight, null) }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, color = Red, fontWeight = FontWeight.Bold)
            }
        }
        LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.fillMaxWidth().height(350.dp), userScrollEnabled = false) {
            items(cells) { date ->
                if (date == null) Box(Modifier.padding(3.dp).height(48.dp))
                else {
                    val lunar = remember(date) { VietnameseLunarCalendar.fromSolar(date) }
                    val marked = events.any { it.date == date.toString() }
                    Column(
                        Modifier.padding(3.dp).height(48.dp).fillMaxWidth()
                            .background(
                                if (date.toString() == selectedDate) Color(0xFFD9C18E)
                                else if (date == today) Color(0xFFEBDDC0) else CardPaper,
                                RoundedCornerShape(8.dp)
                            ).clickable { selectedDate = date.toString() }.padding(3.dp),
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
        val lunar = VietnameseLunarCalendar.fromSolar(picked)
        Heading("Ngày " + picked.dayOfMonth + "/" + picked.monthValue + "/" + picked.year)
        Text("Âm lịch " + lunar.day + "/" + lunar.month + "/" + lunar.year + " · " + lunar.canChiDay, color = Ink)
        val selectedEvents = events.filter { it.date == picked.toString() }
        if (selectedEvents.isEmpty()) Text("Chưa có sự kiện trong ngày này.", color = Muted)
        selectedEvents.forEach { EventCard(it) }
    }
}

@Composable
private fun EventsScreen(events: List<FamilyEvent>, onAdd: (String, String) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    Page {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Heading("Sổ sự kiện gia đình")
            OutlinedButton(onClick = { showDialog = true }) { Icon(Icons.Default.Add, null); Text("Thêm") }
        }
        Text("Lưu giữ sinh nhật, ngày giỗ, thôi nôi và những dịp sum họp.", color = Muted)
        if (events.isEmpty()) Text("Chưa có sự kiện nào. Hãy tạo sự kiện đầu tiên.", color = Muted)
        events.sortedBy { it.date }.forEach { EventCard(it) }
    }
    if (showDialog) AddEventDialog(
        onDismiss = { showDialog = false },
        onSave = { title, date -> onAdd(title, date); showDialog = false }
    )
}

@Composable
private fun AddEventDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm sự kiện") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Tên sự kiện") }, singleLine = true)
                OutlinedTextField(date, { date = it }, label = { Text("Ngày (yyyy-MM-dd)") }, singleLine = true)
                error?.let { Text(it, color = Red) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = runCatching { LocalDate.parse(date).toString() }.getOrNull()
                when {
                    title.isBlank() -> error = "Vui lòng nhập tên sự kiện."
                    parsed == null -> error = "Ngày chưa đúng định dạng yyyy-MM-dd."
                    else -> onSave(title.trim(), parsed)
                }
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun PrayersScreen() {
    val groups = listOf("Văn khấn gia tiên", "Ngày mùng Một và ngày Rằm", "Lễ, Tết truyền thống", "Cưới hỏi và việc hiếu", "Lễ tại đền, chùa")
    var query by rememberSaveable { mutableStateOf("") }
    Page {
        Heading("Thư viện Văn Khấn")
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Tìm kiếm danh mục") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
        Text("Nội dung sẽ được biên tập theo nguồn, dị bản và phong tục vùng miền trước khi phát hành.", color = Muted)
        groups.filter { it.contains(query, ignoreCase = true) }.forEach { SettingCard(it, "Danh mục đang được chuẩn hóa nội dung.", {}) }
    }
}

@Composable
private fun SettingsScreen(context: Context, onWallpaper: () -> Unit) {
    val utilities = listOf("Đổi ngày Âm ↔ Dương", "Tra cứu ngày tốt", "Khoảng cách giữa hai ngày", "Xem Can Chi / tuổi", "Lịch đỏ và ngày lễ", "Mốc kỷ niệm gia đình")
    val preferences = remember(context) { context.getSharedPreferences("wallpaper_settings_v1", Context.MODE_PRIVATE) }
    var autoUpdate by remember { mutableStateOf(preferences.getBoolean("auto_update_enabled", false)) }
    Page {
        Heading("Cài đặt ứng dụng")
        SettingCard("Ảnh lịch màn hình khóa", "Tạo ảnh và xem trước trước khi áp dụng.", onWallpaper)
        Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
            Row(
                Modifier.fillMaxWidth().padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Tự động cập nhật ảnh lịch", color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        "Cập nhật khi sang ngày mới, khởi động lại hoặc thay đổi ngày/múi giờ. Chỉ hoạt động sau khi bạn bật.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = autoUpdate,
                    onCheckedChange = { enabled ->
                        autoUpdate = enabled
                        preferences.edit().putBoolean("auto_update_enabled", enabled).apply()
                        if (enabled) CalendarRefreshScheduler.enable(context)
                        else CalendarRefreshScheduler.disable(context)
                    }
                )
            }
        }
        Heading("Tiện ích")
        utilities.forEach { SettingCard(it, "Công cụ được mở rộng trong các giai đoạn tiếp theo.", {}) }
        SettingCard("Widget màn hình chính", "Hướng dẫn thêm widget từ launcher; khả năng hiển thị tùy thiết bị.", {})
        SettingCard("Thông báo và nhắc lịch", "Cấu hình thông báo sau khi triển khai bộ lập lịch nhắc.", {})
        SettingCard("Sao lưu và quyền riêng tư", "Dữ liệu sự kiện ở phiên bản này được lưu cục bộ trên thiết bị.", {})
        Text("Phiên bản 0.1.0 · Lịch - Gia Đình Việt", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SettingCard(title: String, description: String, action: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = action), colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Text(description, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EventCard(event: FamilyEvent) {
    val date = runCatching { LocalDate.parse(event.date) }.getOrNull()
    val days = date?.toEpochDay()?.minus(LocalDate.now().toEpochDay())
    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(event.title, color = Ink, fontWeight = FontWeight.Bold)
                Text(event.date, color = Muted, fontSize = 12.sp)
            }
            days?.let { remaining ->
                val label = if (remaining >= 0) "Còn " + remaining + " ngày" else "Đã qua " + (-remaining) + " ngày"
                Text(label, color = Red, fontSize = 12.sp)
            }
        }
    }
}
