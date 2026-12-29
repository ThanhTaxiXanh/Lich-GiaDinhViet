package vn.lich.giadinhviet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Generates the printable calendar layer for the lock screen.
 * The system clock remains Android's own lock-screen clock; this bitmap
 * contains the calendar artwork and family information below it.
 */
object WallpaperRenderer {
    private val paper = 0xFFF0DDB8.toInt()
    private val paperLight = 0xFFF8EBCF.toInt()
    private val ink = 0xFF173B4A.toInt()
    private val red = 0xFF9F3329.toInt()
    private val muted = 0xFF70583F.toInt()
    private val rule = 0xFF9B8058.toInt()

    fun render(date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(paper)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paperLight }
        canvas.drawRoundRect(RectF(34f, 34f, 1046f, 2366f), 24f, 24f, fill)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rule
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(56f, 56f, 1024f, 2344f), 18f, 18f, border)

        // Fine paper grain, deterministic so previews do not flicker.
        val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1F785B35 }
        for (i in 0 until 260) {
            val x = 78f + ((i * 137) % 920)
            val y = 90f + ((i * 251) % 2220)
            canvas.drawCircle(x, y, if (i % 7 == 0) 2.8f else 1.4f, grain)
        }

        fun text(
            value: String,
            x: Float,
            y: Float,
            size: Float,
            color: Int,
            bold: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER
        ) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                textAlign = align
                typeface = Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            canvas.drawText(value, x, y, paint)
        }

        fun line(y: Float) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rule; strokeWidth = 2.5f }
            canvas.drawLine(90f, y, 990f, y, paint)
        }

        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val weekday = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("vi", "VN"))
            .replaceFirstChar { it.uppercase(java.util.Locale("vi", "VN")) }

        text("LỊCH - GIA ĐÌNH VIỆT", 540f, 190f, 42f, ink, true)
        text(weekday + ", ngày " + date.dayOfMonth + " tháng " + date.monthValue, 540f, 255f, 32f, muted)

        // Reserved illustration panel. Supplied artwork is integrated in the next asset-import phase.
        val artPanel = RectF(112f, 330f, 968f, 1040f)
        val artFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6D2A9.toInt() }
        canvas.drawRoundRect(artPanel, 22f, 22f, artFill)
        val artBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x668A6D49
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(artPanel, 22f, 22f, artBorder)
        text("TRANH MINH HỌA THEO NGÀY", 540f, 675f, 30f, muted, true)
        text("Kho tranh truyền thống sẽ được tích hợp", 540f, 725f, 23f, muted)

        line(1090f)
        text(date.dayOfMonth.toString(), 250f, 1460f, 300f, ink, true)
        text(weekday, 650f, 1190f, 58f, muted, true)
        text("Tháng " + date.monthValue + " năm " + date.year, 650f, 1260f, 40f, muted, true)
        text("Âm lịch " + lunar.day + "/" + lunar.month, 650f, 1345f, 58f, red, true)
        text("Năm " + lunar.canChiYear, 650f, 1420f, 38f, muted, true)
        text("Ngày " + lunar.canChiDay, 650f, 1480f, 34f, muted)
        text(if (lunar.isLeapMonth) "Tháng nhuận" else "Lịch âm Việt Nam · UTC+7", 650f, 1530f, 25f, muted)
        line(1585f)

        text("Gìn giữ nếp nhà, trân trọng từng ngày.", 540f, 1660f, 35f, ink, true)

        val upcoming = events.mapNotNull { event ->
            val eventDate = runCatching { LocalDate.parse(event.date) }.getOrNull() ?: return@mapNotNull null
            val remaining = ChronoUnit.DAYS.between(date, eventDate)
            if (remaining < 0) null else Triple(event, eventDate, remaining)
        }.sortedBy { it.third }.take(3)

        text("SỰ KIỆN GIA ĐÌNH", 540f, 1780f, 35f, red, true)
        if (upcoming.isEmpty()) {
            text("Thêm sinh nhật, ngày giỗ và kỷ niệm", 540f, 1850f, 29f, muted)
            text("trong mục Sự Kiện của ứng dụng.", 540f, 1895f, 29f, muted)
        } else {
            upcoming.forEachIndexed { index, item ->
                val y = 1835f + index * 76f
                val label = if (item.third == 0L) "Hôm nay" else "Còn " + item.third + " ngày"
                text(item.first.title.take(27), 120f, y, 29f, ink, true, Paint.Align.LEFT)
                text(label, 950f, y, 27f, red, true, Paint.Align.RIGHT)
            }
        }

        line(2100f)
        text("Chúc gia đình một ngày bình an, thuận hòa.", 540f, 2190f, 29f, muted, true)
        text("LỊCH - GIA ĐÌNH VIỆT", 540f, 2280f, 24f, ink)
        return bitmap
    }
}
