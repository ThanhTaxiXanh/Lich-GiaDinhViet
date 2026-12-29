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
 * Artwork and fonts are optional assets; the renderer remains functional
 * while the reference artwork pack is being reviewed and imported.
 */
object WallpaperRenderer {
    private val paper = 0xFFF0DDB8.toInt()
    private val paperLight = 0xFFF8EBCF.toInt()
    private val ink = 0xFF173B4A.toInt()
    private val red = 0xFF9F3329.toInt()
    private val muted = 0xFF70583F.toInt()
    private val rule = 0xFF9B8058.toInt()

    fun render(context: Context, date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val full = Rect(0, 0, bitmap.width, bitmap.height)

        val paperBitmap = loadBitmap(context, "paper.jpg")
        if (paperBitmap != null) {
            canvas.drawBitmap(paperBitmap, null, full, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
            paperBitmap.recycle()
        } else {
            canvas.drawColor(paper)
        }

        canvas.drawRect(
            0f, 0f, 1080f, 2400f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x30F8EBCF }
        )
        canvas.drawRoundRect(
            RectF(34f, 34f, 1046f, 2366f), 24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xBFF8EBCF.toInt() }
        )
        canvas.drawRoundRect(
            RectF(56f, 56f, 1024f, 2344f), 18f, 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )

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
            canvas.drawLine(
                90f, y, 990f, y,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rule; strokeWidth = 2.5f }
            )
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
            drawCenterCrop(canvas, art, artPanel)
            art.recycle()
            canvas.drawRoundRect(
                artPanel, 18f, 18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x668A6D49
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
            )
        } else {
            canvas.drawRoundRect(
                artPanel, 22f, 22f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6D2A9.toInt() }
            )
            text("TRANH MINH HỌA THEO NGÀY", 540f, 675f, 30f, muted, true)
            text("Kho tranh sẽ xuất hiện sau khi nhập tài nguyên", 540f, 725f, 22f, muted)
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

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, destination: RectF) {
        val sourceRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val destinationRatio = destination.width() / destination.height()
        val source = if (sourceRatio > destinationRatio) {
            val cropWidth = (bitmap.height * destinationRatio).toInt().coerceAtLeast(1)
            val left = (bitmap.width - cropWidth) / 2
            Rect(left, 0, left + cropWidth, bitmap.height)
        } else {
            val cropHeight = (bitmap.width / destinationRatio).toInt().coerceAtLeast(1)
            val top = (bitmap.height - cropHeight) / 2
            Rect(0, top, bitmap.width, top + cropHeight)
        }
        canvas.drawBitmap(
            bitmap,
            source,
            destination,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isFilterBitmap = true
                isDither = true
            }
        )
    }

    private fun loadDailyArtwork(context: Context, date: LocalDate): Bitmap? {
        val available = runCatching { context.assets.list("art")?.toList().orEmpty() }.getOrDefault(emptyList())
        val selected = CalendarArtworkSelector.select(date, available) ?: return null
        return loadBitmap(context, "art/$selected")
    }

    private fun loadBitmap(context: Context, path: String): Bitmap? =
        runCatching { context.assets.open(path).use { stream -> BitmapFactory.decodeStream(stream) } }.getOrNull()

    private fun loadTypeface(context: Context, path: String): Typeface? =
        runCatching { Typeface.createFromAsset(context.assets, path) }.getOrNull()
}
