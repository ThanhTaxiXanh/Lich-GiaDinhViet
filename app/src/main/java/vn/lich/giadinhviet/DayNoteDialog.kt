package vn.lich.giadinhviet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** Dialog opened from the note card of the tờ lịch to write or clear the note of a day. */
@Composable
internal fun DayNoteDialog(
    date: LocalDate,
    initial: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ghi chú ngày " + date.dayOfMonth + "/" + date.monthValue + "/" + date.year) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        if (value.length <= DayNoteRules.MAX_LENGTH) text = value
                    },
                    label = { Text("Việc nhà, lời nhắc, điều muốn nhớ") },
                    modifier = Modifier.fillMaxWidth().height(110.dp)
                )
                Text(
                    "Tối đa " + DayNoteRules.MAX_LENGTH + " ký tự. Để trống rồi bấm Lưu để xóa ghi chú.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(DayNoteRules.normalize(text) ?: "") }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
