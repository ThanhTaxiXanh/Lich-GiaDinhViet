package vn.lich.giadinhviet

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

private enum class MainTab(val title: String) {
    TODAY("Hôm Nay"),
    MONTH("Lịch Tháng"),
    EVENTS("Sự Kiện"),
    PRAYERS("Văn Khấn"),
    SETTINGS("Cài Đặt")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CalendarAppRoot() }
    }

    // Catch up a reminder that was missed while the phone was off or the app closed.
    override fun onResume() {
        super.onResume()
        EventReminderScheduler.checkNow(this)
    }
}

/**
 * Today's date that rolls over at midnight, when the app returns to the
 * foreground after midnight, and when the device's date, time or time zone is
 * changed while the app is open, so the calendar never shows a stale day.
 */
@Composable
private fun rememberToday(): LocalDate {
    val context = LocalContext.current
    var today by remember { mutableStateOf(LocalDate.now()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                today = LocalDate.now()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    LaunchedEffect(today) {
        val waitMillis = DayRollover.millisUntilNextMidnight(LocalDateTime.now())
        delay(waitMillis + 500L)
        today = LocalDate.now()
    }
    return today
}

@Composable
private fun CalendarAppRoot() {
    val context = LocalContext.current
    val scaleStore = remember(context) { FontScaleStore(context) }
    var fontScale by remember { mutableStateOf(scaleStore.option()) }
    CalendarTheme(fontScale = fontScale.multiplier) {
        CalendarApp(
            fontScale = fontScale,
            onFontScaleChange = { option ->
                scaleStore.set(option)
                fontScale = option
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarApp(
    fontScale: FontScaleOption,
    onFontScaleChange: (FontScaleOption) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(MainTab.TODAY.name) }
    val context = LocalContext.current
    val today = rememberToday()
    val store = remember { EventStore(context) }
    val events = remember { mutableStateListOf<FamilyEvent>().also { it.addAll(store.readAll()) } }
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var monthTargetDate by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var renderingWallpaper by remember { mutableStateOf(false) }
    var applyingWallpaper by remember { mutableStateOf(false) }

    fun showWallpaperPreview() {
        if (renderingWallpaper) return
        renderingWallpaper = true
        val snapshot = events.toList()
        val dateSnapshot = today
        scope.launch {
            val rendered = withContext(Dispatchers.Default) {
                runCatching { WallpaperRenderer.render(context, dateSnapshot, snapshot) }.getOrNull()
            }
            renderingWallpaper = false
            if (rendered != null) {
                previewBitmap = rendered
            } else {
                Toast.makeText(context, "Không tạo được ảnh lịch. Hãy thử lại.", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun reloadEvents() {
        events.clear()
        events.addAll(store.readAll())
        CalendarWidgetRenderer.updateAll(context)
    }

    fun applyWallpaper(bitmap: android.graphics.Bitmap) {
        if (applyingWallpaper) return
        applyingWallpaper = true
        scope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching {
                    WallpaperManager.getInstance(context)
                        .setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                }.exceptionOrNull()
            }
            applyingWallpaper = false
            if (error == null) {
                Toast.makeText(context, "Đã đặt ảnh lịch cho màn hình khóa.", Toast.LENGTH_LONG).show()
                previewBitmap = null
            } else {
                Toast.makeText(
                    context,
                    "Không thể đặt ảnh lịch: " + (error.localizedMessage ?: "lỗi hệ thống"),
                    Toast.LENGTH_LONG
                ).show()
            }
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
                MainTab.TODAY -> TodayScreen(
                    date = today,
                    events = events,
                    onWallpaper = ::showWallpaperPreview,
                    onGoToEvents = { selected = MainTab.EVENTS.name }
                )
                MainTab.MONTH -> MonthScreen(
                    today = today,
                    events = events,
                    openDate = monthTargetDate,
                    onOpenHandled = { monthTargetDate = null }
                )
                MainTab.EVENTS -> EventsScreen(
                    today = today,
                    events = events,
                    onAdd = { event ->
                        store.add(event)
                        events.add(event)
                        CalendarWidgetRenderer.updateAll(context)
                    },
                    onUpdate = { event ->
                        store.update(event)
                        val index = events.indexOfFirst { it.id == event.id }
                        if (index >= 0) events[index] = event
                        CalendarWidgetRenderer.updateAll(context)
                    },
                    onDelete = { event ->
                        store.delete(event.id)
                        EventPhotoStore(context).deleteAll(event.id)
                        events.removeAll { it.id == event.id }
                        CalendarWidgetRenderer.updateAll(context)
                    }
                )
                MainTab.PRAYERS -> PrayersScreen()
                MainTab.SETTINGS -> SettingsScreen(
                    context = context,
                    fontScale = fontScale,
                    onFontScaleChange = onFontScaleChange,
                    onWallpaper = ::showWallpaperPreview,
                    onEventsChanged = ::reloadEvents,
                    onOpenDate = { date ->
                        monthTargetDate = date.toString()
                        selected = MainTab.MONTH.name
                    },
                    onGoToEvents = { selected = MainTab.EVENTS.name }
                )
            }
            if (renderingWallpaper || applyingWallpaper) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                )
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
