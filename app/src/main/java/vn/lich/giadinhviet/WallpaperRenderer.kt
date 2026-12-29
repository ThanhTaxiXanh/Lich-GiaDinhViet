package vn.lich.giadinhviet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Renders a high-resolution Vietnamese family calendar wallpaper.
 * Artwork and fonts are loaded from app/src/main/assets when the curated
 * asset pack is imported. The renderer remains functional without that pack.
 */
object WallpaperRenderer {
    private val paper = 0xFFF0DDB8.toInt()
    private val paperLight = 0xFFF8EBCF.toInt()
    private val ink = 0xFF173B4A.toInt()
    private val red = 0xFF9F3329.toInt()
    private val muted = 0xFF70583F.toInt()
    private val rule = 0xFF9B8058.toInt()

    fun render(
        context: Context,
        date: LocalDate,
        events: List<FamilyEvent> = emptyList()
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val full = Rect(0, 0, bitmap.width, bitmap.height)

        val paperBitmap = loadBitmap(context, "paper.jpg")
        if (paperBitmap != null) {
            canvas.drawBitmap(paperBitmap, null, full, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isFilterBitmap = true
            })
            paperBitmap.recycle()
        } else {
            canvas.drawColor(paper)
        }

        val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x42F8EBCF }
        canvas.drawRect(0f, 0f, 1080f, 2400f, overlay)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xBFF8EBCF.toInt() }
        canvas.drawRoundRect(RectF(34f, 34f, 1046f, 2366f), 24f, 24f, fill)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rule
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(56f, 56f, 1024f, 2344f), 18f, 18f, border)

        val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1F785B35 }
        for (i in 0 until 260) {
            val x = 78f + ((i * 137) % 920)
            val y = 90f + ((i * 251) % 2220)
            canvas.drawCircle(x, y, if (i % 7 == 0) 2.8f else 1.4f, grain)
        }

        val regularTypeface = loadTypeface(context, "fonts/Playfair.ttf")
            ?: Typeface.create("serif", Typeface.NORMAL)
        val boldTypeface = loadTypeface(context, "fonts/BeVietnamPro-Bold.ttf")
            ?: Typeface.create("serif", Typeface.BOLD)
        val italicTypeface = loadTypeface(context, "fonts/Playfair-Italic.ttf")
            ?: Typeface.create("serif", Typeface.ITALIC)

        fun text(
            value: String,
            x: Float,
            y: Float,
            size: Float,
            color: Int,
            bold: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER,
            italic: Boolean = false
        ) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                textAlign = align
                typeface = when {
                    italic -> italicTypeface
                    bold -> boldTypeface
                    else -> regularTypeface
                }
            }
            canvas.drawText(value, x, y, paint)
        }

        fun line(y: Float) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rule; strokeWidth = 2.5f }
            canvas.drawLine(90f, y, 990f, y, paint)
        }

        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val weekday = date.dayOfWeek.getDisplayName(
            java.time.format.TextStyle.FULL,
            Locale("vi", "VN")
        ).replaceFirstChar { it.uppercase(Locale("vi", "VN")) }

        text(weekday + ", " + date.dayOfMonth + " tháng " + date.monthValue, 540f, 190f, 39f, muted, true)
        text("LỊCH - GIA ĐÌNH VIỆT", 540f, 252f, 28f, ink, true)

        val artPanel = RectF(105f, 320f, 975f, 1055f)
        val art = loadDailyArtwork(context, date)
        if (art != null) {
            canvas.drawBitmap(
                art,
                null,
                RectF(artPanel.left, artPanel.top, artPanel.right, artPanel.bottom),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    isFilterBitmap = true
                    isDither = true
                }
            )
            art.recycle()
        } else {
            val artFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6D2A9.toInt() }
            canvas.drawRoundRect(artPanel, 22f, 22f, artFill)
            text("TRANH MINH HỌA THEO NGÀY", 540f, 675f, 30f, muted, true)
            text("Đang chờ tích hợp bộ tranh gốc", 540f, 725f, 23f, muted)
        }

        line(1090f)
        text(date.dayOfMonth.toString(), 250f, 1460f, 300f, ink, true)
        text(weekday, 650f, 1190f, 58f, muted, true)
        text("Tháng " + date.monthValue + " năm " + date.year, 650f, 1260f, 40f, muted, true)
        text("Âm lịch " + lunar.day + "/" + lunar.month, 650f, 1345f, 58f, red, true)
        text("Năm " + lunar.canChiYear, 650f, 1420f, 38f, muted, true)
        text("Ngày " + lunar.canChiDay, 650f, 1480f, 34f, muted)
        text(if (lunar.isLeapMonth) "Tháng nhuận" else "Lịch âm Việt Nam · UTC+7", 650f, 1530f, 25f, muted)
        line(1585f)

        text("Gìn giữ nếp nhà, trân trọng từng ngày.", 540f, 1660f, 35f, ink, italic = true)

        val upcoming = events.mapNotNull { event ->
            val eventDate = runCatching { LocalDate.parse(event.date) }.getOrNull()
                ?: return@mapNotNull null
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

    private fun loadDailyArtwork(context: Context, date: LocalDate): Bitmap? {
        val exact = "art/ngay_${date.monthValue}_${date.dayOfMonth}.jpg"
        loadBitmap(context, exact)?.let { return it }

        val special = when {
            date.monthValue == 1 && date.dayOfMonth == 1 -> "art/nam_moi.jpg"
            date.monthValue == 2 && date.dayOfMonth in 4..5 -> "art/banh_chung.jpg"
            date.monthValue == 3 && date.dayOfMonth == 8 -> "art/phu_nu.jpg"
            date.monthValue == 4 && date.dayOfMonth == 30 -> "art/thong_nhat.jpg"
            date.monthValue == 5 && date.dayOfMonth == 1 -> "art/lao_dong.jpg"
            date.monthValue == 6 && date.dayOfMonth in 1..2 -> "art/thieu_nhi.jpg"
            date.monthValue == 9 && date.dayOfMonth == 2 -> "art/quoc_khanh.jpg"
            date.monthValue == 12 && date.dayOfMonth == 24 -> "art/giang_sinh_1.jpg"
            else -> "art/gia_dinh.jpg"
        }
        return loadBitmap(context, special)
    }

    private fun loadBitmap(context: Context, path: String): Bitmap? =
        runCatching { context.assets.open(path).use { stream -> BitmapFactory.decodeStream(stream) } }.getOrNull()

    private fun loadTypeface(context: Context, path: String): Typeface? =
        runCatching { Typeface.createFromAsset(context.assets, path) }.getOrNull()
}
