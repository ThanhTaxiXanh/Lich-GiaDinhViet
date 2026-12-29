package vn.lich.giadinhviet

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/**
 * Backup and restore of the family-event book through the system file picker,
 * opened from the "Sao lưu và quyền riêng tư" card in Settings.
 */
@Composable
internal fun BackupScreen(onBack: () -> Unit, onEventsChanged: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { EventStore(context) }
    var eventCount by remember { mutableStateOf(store.readAll().size) }
    var pendingImport by remember { mutableStateOf<List<FamilyEvent>?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(EventBackup.MIME_TYPE)
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val events = store.readAll()
        val written = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(EventBackup.exportJson(events, LocalDate.now()).toByteArray(Charsets.UTF_8))
            } ?: error("Không mở được tệp để ghi.")
        }
        if (written.isSuccess) {
            errorMessage = null
            statusMessage = "Đã xuất ${events.size} sự kiện ra tệp."
            eventCount = events.size
        } else {
            statusMessage = null
            errorMessage = "Không ghi được tệp đã chọn. Dữ liệu trong máy vẫn giữ nguyên."
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: error("Không mở được tệp.")
        }.getOrNull()
        if (text == null) {
            pendingImport = null
            statusMessage = null
            errorMessage = "Không đọc được tệp đã chọn. Dữ liệu trong máy vẫn giữ nguyên."
        } else {
            when (val parsed = EventBackup.parse(text)) {
                is BackupParseResult.Failure -> {
                    pendingImport = null
                    statusMessage = null
                    errorMessage = parsed.message + " Dữ liệu trong máy vẫn giữ nguyên."
                }
                is BackupParseResult.Success -> {
                    errorMessage = null
                    statusMessage = null
                    pendingImport = parsed.events
                }
            }
        }
    }

    Page {
        Row(
            Modifier.fillMaxWidth()
        ) {
            TextButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text("Cài đặt", Modifier.padding(start = 4.dp), fontSize = 13.sp)
            }
        }
        Heading("Sao lưu và quyền riêng tư")
        Text(
            "Xuất toàn bộ sổ sự kiện gia đình ra một tệp, rồi nhập lại từ tệp đó khi cần. " +
                "Dữ liệu chỉ nằm trên thiết bị, ứng dụng không gửi lên máy chủ.",
            color = Muted,
            fontSize = 12.sp
        )
        Card(colors = CardDefaults.cardColors(containerColor = CardPaper)) {
            Text(
                "Sổ sự kiện hiện có $eventCount sự kiện.",
                color = Ink,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(15.dp)
            )
        }

        OutlinedButton(
            onClick = { exportLauncher.launch(EventBackup.suggestedFileName(LocalDate.now())) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Xuất sổ sự kiện ra tệp", fontSize = 14.sp)
        }
        OutlinedButton(
            onClick = { importLauncher.launch(arrayOf(EventBackup.MIME_TYPE, "text/plain", "*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Nhập sổ sự kiện từ tệp", fontSize = 14.sp)
        }

        statusMessage?.let { Text(it, color = Ink, fontSize = 13.sp) }
        errorMessage?.let { Text(it, color = Red, fontSize = 13.sp) }

        Text(
            "Khi nhập, bạn sẽ được hỏi trước khi thay thế sổ sự kiện hiện có. " +
                "Nếu tệp lỗi hoặc không đúng định dạng, sự kiện trong máy được giữ nguyên.",
            color = Muted,
            fontSize = 12.sp
        )
    }

    pendingImport?.let { imported ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Ghi đè sổ sự kiện") },
            text = {
                Text(
                    "Tệp có ${imported.size} sự kiện. Nhập vào sẽ thay thế toàn bộ $eventCount sự kiện " +
                        "hiện có trên máy. Bạn có muốn tiếp tục?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val saved = runCatching { store.saveAll(imported) }
                    pendingImport = null
                    if (saved.isSuccess) {
                        eventCount = imported.size
                        statusMessage = "Đã nhập ${imported.size} sự kiện từ tệp."
                        errorMessage = null
                        onEventsChanged()
                        Toast.makeText(context, "Đã nhập ${imported.size} sự kiện.", Toast.LENGTH_SHORT).show()
                    } else {
                        statusMessage = null
                        errorMessage = "Không lưu được dữ liệu nhập. Sự kiện cũ được giữ nguyên."
                    }
                }) { Text("Ghi đè") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Hủy") } }
        )
    }
}
