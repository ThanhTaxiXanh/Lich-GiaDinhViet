package vn.lich.giadinhviet

import android.content.Context
import android.content.Intent
import android.widget.Toast
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Plain-text description of an event that can be shared through the Android share sheet. */
object EventShareText {

    fun build(event: FamilyEvent, today: LocalDate): String {
        val lines = mutableListOf<String>()
        lines.add(event.title)
        lines.add("Loại: " + event.type.label)

        val occurrence = EventRecurrence.nextOccurrence(event, today) ?: event.solarDate
        if (occurrence != null) {
            lines.add("Dương lịch: " + occurrence.dayOfMonth + "/" + occurrence.monthValue + "/" + occurrence.year)
            val lunar = VietnameseLunarCalendar.fromSolar(occurrence)
            lines.add(
                "Âm lịch: " + lunar.day + "/" + lunar.month + "/" + lunar.year +
                    (if (lunar.isLeapMonth) " (nhuận)" else "")
            )
            val days = ChronoUnit.DAYS.between(today, occurrence)
            lines.add(
                when {
                    days == 0L -> "Hôm nay"
                    days > 0L -> "Còn " + days + " ngày"
                    else -> "Đã qua " + (-days) + " ngày"
                }
            )
        }
        if (event.note.isNotBlank()) lines.add("Ghi chú: " + event.note)
        lines.add("Lịch - Gia Đình Việt")
        return lines.joinToString("\n")
    }
}

/** Opens the Android share sheet with the text of [event]. */
internal fun shareEventText(context: Context, event: FamilyEvent, today: LocalDate) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, event.title)
        putExtra(Intent.EXTRA_TEXT, EventShareText.build(event, today))
    }
    val chooser = Intent.createChooser(send, "Chia sẻ sự kiện").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
        .onFailure {
            Toast.makeText(context, "Không mở được khay chia sẻ.", Toast.LENGTH_SHORT).show()
        }
}
