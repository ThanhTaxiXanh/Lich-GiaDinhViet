package vn.lich.giadinhviet

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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

@Composable
internal fun SettingsScreen(
    context: Context,
    fontScale: FontScaleOption,
    onFontScaleChange: (FontScaleOption) -> Unit,
    onWallpaper: () -> Unit,
    onEventsChanged: () -> Unit,
    onOpenDate: (LocalDate) -> Unit,
    onGoToEvents: () -> Unit
) {
    val preferences = remember(context) {
        context.getSharedPreferences("wallpaper_settings_v1", Context.MODE_PRIVATE)
    }
    var autoUpdate by remember { mutableStateOf(preferences.getBoolean("auto_update_enabled", false)) }
    var reminders by remember { mutableStateOf(EventReminderScheduler.isEnabled(context)) }
    var lunarReminders by remember { mutableStateOf(EventReminderScheduler.isLunarDaysEnabled(context)) }
    val timeStore = remember(context) { ReminderTimeStore(context) }
    var reminderHour by remember { mutableStateOf(timeStore.hour()) }
    var reminderMinute by remember { mutableStateOf(timeStore.minute()) }
    var showTimeDialog by rememberSaveable { mutableStateOf(false) }
    var openTool by rememberSaveable { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "Chưa có quyền thông báo. Bạn có thể bật lại trong phần cài đặt của điện thoại.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    when (openTool) {
        "solar_lunar" -> SolarLunarToolScreen { openTool = null }
        "distance" -> DayDistanceToolScreen { openTool = null }
        "can_chi" -> CanChiToolScreen { openTool = null }
        "good_days" -> GoodDayToolScreen { openTool = null }
        "backup" -> BackupScreen(onBack = { openTool = null }, onEventsChanged = onEventsChanged)
        "holidays" -> HolidayCalendarScreen(
            onBack = { openTool = null },
            onOpenDate = { date ->
                openTool = null
                onOpenDate(date)
            }
        )
        else -> Page {
            Heading("Cài đặt ứng dụng")
            FontScaleCard(fontScale, onFontScaleChange)
            SettingCard("Ảnh lịch màn hình khóa", "Tạo ảnh và xem trước trước khi áp dụng.", onWallpaper)

            SwitchCard(
                title = "Tự động cập nhật ảnh lịch",
                description = "Cập nhật khi sang ngày mới, khởi động lại hoặc thay đổi ngày/múi giờ. Chỉ hoạt động sau khi bạn bật.",
                checked = autoUpdate,
                onCheckedChange = { enabled ->
                    autoUpdate = enabled
                    preferences.edit().putBoolean("auto_update_enabled", enabled).apply()
                    if (enabled) CalendarRefreshScheduler.enable(context)
                    else CalendarRefreshScheduler.disable(context)
                }
            )

            SwitchCard(
                title = "Nhắc sự kiện gia đình",
                description = "Thông báo khi đến ngày sinh nhật, ngày giỗ hoặc kỷ niệm, theo các mốc nhắc đã đặt cho từng sự kiện. Gửi sau " +
                    ReminderTimeRules.label(reminderHour, reminderMinute) + ".",
                checked = reminders,
                onCheckedChange = { enabled ->
                    reminders = enabled
                    EventReminderScheduler.setEnabled(context, enabled)
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            SwitchCard(
                title = "Nhắc ngày Rằm và mùng Một",
                description = "Thông báo vào ngày Rằm (15 âm lịch) và mùng Một âm lịch hằng tháng, kèm ngày âm và tiết khí của ngày. Mặc định tắt, gửi sau " +
                    ReminderTimeRules.label(reminderHour, reminderMinute) + ".",
                checked = lunarReminders,
                onCheckedChange = { enabled ->
                    lunarReminders = enabled
                    EventReminderScheduler.setLunarDaysEnabled(context, enabled)
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            SettingCard(
                title = "Giờ nhắc trong ngày",
                description = "Đang đặt " + ReminderTimeRules.label(reminderHour, reminderMinute) +
                    ". Thông báo nhắc chỉ được gửi sau giờ này; mở ứng dụng lại sẽ gửi bù nếu lúc đó điện thoại đang tắt. Chạm để đổi giờ.",
                action = { showTimeDialog = true }
            )

            Heading("Tiện ích")
            SettingCard(
                "Đổi ngày Âm ↔ Dương",
                "Nhập ngày dương hoặc ngày âm bằng bàn phím số để đổi qua lại.",
                { openTool = "solar_lunar" }
            )
            SettingCard(
                "Khoảng cách giữa hai ngày",
                "Tính số ngày cách nhau giữa hai ngày dương lịch.",
                { openTool = "distance" }
            )
            SettingCard(
                "Xem Can Chi / tuổi",
                "Tra Can Chi của một ngày và Can Chi của năm sinh.",
                { openTool = "can_chi" }
            )
            SettingCard(
                "Tra cứu ngày tốt",
                "Xem ngày hoàng đạo hay hắc đạo, Trực, tiết khí, giờ hoàng đạo và các ngày hoàng đạo sắp tới.",
                { openTool = "good_days" }
            )
            SettingCard(
                "Lịch đỏ và ngày lễ",
                "Xem ngày lễ dương lịch và ngày lễ truyền thống theo âm lịch của từng tháng.",
                { openTool = "holidays" }
            )
            SettingCard(
                "Mốc kỷ niệm gia đình",
                "Sinh nhật, ngày giỗ và kỷ niệm của gia đình được quản lý trong tab Sự Kiện; chạm để mở.",
                onGoToEvents
            )
            WidgetSettingsCard(context)
            SettingCard(
                "Sao lưu và quyền riêng tư",
                "Xuất sổ sự kiện ra tệp, nhập lại từ tệp; dữ liệu chỉ nằm trên máy, không gửi lên máy chủ.",
                { openTool = "backup" }
            )
            Text("Phiên bản 0.2.0 · Lịch - Gia Đình Việt", color = Muted, fontSize = 12.sp)
        }
    }

    if (showTimeDialog) {
        ReminderTimeDialog(
            hour = reminderHour,
            minute = reminderMinute,
            onDismiss = { showTimeDialog = false },
            onConfirm = { hour, minute ->
                reminderHour = hour
                reminderMinute = minute
                timeStore.set(hour, minute)
                EventReminderScheduler.reschedule(context)
                showTimeDialog = false
            }
        )
    }
}

@Composable
internal fun SettingCard(title: String, description: String, action: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = action),
        colors = CardDefaults.cardColors(containerColor = CardPaper)
    ) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Text(description, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FontScaleCard(fontScale: FontScaleOption, onFontScaleChange: (FontScaleOption) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Cỡ chữ", color = Ink, fontWeight = FontWeight.Bold)
            Text(
                "Áp dụng cho toàn bộ chữ trong ứng dụng. Ảnh màn hình khóa và ảnh chia sẻ giữ nguyên bố cục.",
                color = Muted,
                fontSize = 12.sp
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontScaleRules.options.forEach { option ->
                    val padding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    if (option == fontScale) {
                        Button(
                            onClick = { onFontScaleChange(option) },
                            modifier = Modifier.weight(1f),
                            contentPadding = padding
                        ) {
                            Text(option.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onFontScaleChange(option) },
                            modifier = Modifier.weight(1f),
                            contentPadding = padding
                        ) {
                            Text(option.label, color = Ink, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetSettingsCard(context: Context) {
    var enabled by remember { mutableStateOf(CalendarWidgetSettings.isEnabled(context)) }
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val canPin = remember(appWidgetManager) { appWidgetManager.isRequestPinAppWidgetSupported }

    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Widget màn hình chính", color = Ink, fontWeight = FontWeight.Bold)
            Text(
                "Hiển thị ngày dương, ngày âm, Can Chi và sự kiện gia đình gần nhất; tự cập nhật khi sang ngày mới.",
                color = Muted,
                fontSize = 12.sp
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Bật widget lịch", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(if (enabled) "Widget đang bật." else "Widget đang tắt.", color = Muted, fontSize = 12.sp)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { value ->
                        enabled = value
                        CalendarWidgetSettings.setEnabled(context, value)
                    }
                )
            }
            if (canPin) {
                OutlinedButton(
                    onClick = {
                        val pinned = appWidgetManager.requestPinAppWidget(
                            ComponentName(context, CalendarWidgetProvider::class.java),
                            null,
                            null
                        )
                        if (!pinned) {
                            Toast.makeText(
                                context,
                                "Launcher chưa hỗ trợ thêm widget một chạm. Hãy thêm thủ công theo hướng dẫn bên dưới.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Thêm widget ra màn hình chính", fontSize = 13.sp)
                }
            }
            Text(
                "Cách thêm thủ công: chạm và giữ vùng trống trên màn hình chính → chọn Tiện ích (Widget) → chọn \"Lịch Gia Đình Việt\" → kéo widget ra màn hình.",
                color = Muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SwitchCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
        Row(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.Bold)
                Text(description, color = Muted, fontSize = 12.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
