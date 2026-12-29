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

/** Draws the lock-screen calendar as a single vintage Vietnamese calendar sheet. */
object WallpaperRenderer {
    private val paper = 0xFFF0DDB8.toInt()
    private val ink = 0xFF173B4A.toInt()
    private val red = 0xFF9F3329.toInt()
    private val muted = 0xFF70583F.toInt()
    private val rule = 0xFF9B8058.toInt()

    fun render(context: Context, date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bounds = Rect(0, 0, bitmap.width, bitmap.height)
        val paperImage = loadBitmap(context, "paper.jpg")
        if (paperImage != null) {
            canvas.drawBitmap(paperImage, null, bounds, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
            paperImage.recycle()
        } else canvas.drawColor(paper)

        canvas.drawRect(0f, 0f, 1080f, 2400f, Paint().apply { color = 0x22FFF4D9 })
        canvas.drawRoundRect(RectF(34f, 34f, 1046f, 2366f), 22f, 22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x36FFF8E8 })
        canvas.drawRoundRect(RectF(52f, 52f, 1028f, 2348f), 16f, 16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule; style = Paint.Style.STROKE; strokeWidth = 2.5f
            })
        val grain = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x18785B35 }
        for (i in 0 until 220) {
            canvas.drawCircle(76f + (i * 137 % 928), 76f + (i * 251 % 2240),
                if (i % 6 == 0) 2f else 1f, grain)
        }

        val serif = loadTypeface(context, "fonts/Playfair.ttf") ?: Typeface.create("serif", Typeface.NORMAL)
        val bold = loadTypeface(context, "fonts/BeVietnamPro-Bold.ttf") ?: Typeface.create("serif", Typeface.BOLD)
        val italic = loadTypeface(context, "fonts/Playfair-Italic.ttf") ?: Typeface.create("serif", Typeface.ITALIC)
        fun text(value: String, x: Float, y: Float, size: Float, color: Int = ink,
                 face: Typeface = serif, align: Paint.Align = Paint.Align.CENTER) {
            canvas.drawText(value, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color; typeface = face; textAlign = align
            })
        }
        fun ruleLine(y: Float, left: Float = 100f, right: Float = 980f) {
            canvas.drawLine(left, y, right, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule; strokeWidth = 2.2f
            })
        }
        fun ornament(y: Float) {
            ruleLine(y, 155f, 925f)
            canvas.drawCircle(540f, y, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red })
            canvas.drawCircle(540f, y, 15f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule; style = Paint.Style.STROKE; strokeWidth = 1.5f
            })
            canvas.drawLine(125f, y - 8f, 145f, y + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rule; strokeWidth = 2f })
            canvas.drawLine(935f, y - 8f, 955f, y + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rule; strokeWidth = 2f })
        }

        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val weekday = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale("vi", "VN"))
            .replaceFirstChar { it.uppercase(Locale("vi", "VN")) }

        // Keep the upper portion quiet: the phone's own lock-screen clock is rendered above this artwork.
        text("✦  LỊCH GIA ĐÌNH VIỆT  ✦", 540f, 485f, 30f, muted, bold)
        val artRect = RectF(145f, 535f, 935f, 1125f)
        val art = loadDailyArtwork(context, date)
        if (art != null) {
            drawCenterCrop(canvas, art, artRect)
            art.recycle()
            canvas.drawRoundRect(artRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x997B6040.toInt(); style = Paint.Style.STROKE; strokeWidth = 3f
            })
        } else {
            canvas.drawRoundRect(artRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6D2A9.toInt() })
            text("TRANH MINH HỌA THEO NGÀY", 540f, 825f, 32f, muted, bold)
        }

        ornament(1165f)
        text(weekday.uppercase(Locale("vi", "VN")), 540f, 1235f, 36f, muted, bold)
        text(date.dayOfMonth.toString(), 540f, 1515f, 250f, ink, bold)
        text("THÁNG ${date.monthValue}  ·  NĂM ${date.year}", 540f, 1580f, 36f, muted, bold)
        text("Ngày âm lịch  ${lunar.day} tháng ${lunar.month}", 540f, 1650f, 43f, red, bold)

        val canChiBox = RectF(150f, 1690f, 930f, 1790f)
        canvas.drawRoundRect(canChiBox, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x18FFFFFF; style = Paint.Style.FILL
        })
        canvas.drawRoundRect(canChiBox, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red; style = Paint.Style.STROKE; strokeWidth = 2.5f
        })
        text("CAN CHI  ·  ${lunar.canChiDay}", 540f, 1753f, 35f, red, bold)
        text("Năm ${lunar.canChiYear}" + if (lunar.isLeapMonth) "  ·  Tháng nhuận" else "", 540f, 1835f, 29f, muted)

        ornament(1885f)
        text("Gìn giữ nếp nhà, trân trọng từng ngày.", 540f, 1950f, 32f, ink, italic)
        text("SỰ KIỆN GIA ĐÌNH", 540f, 2030f, 30f, red, bold)

        val upcoming = events.mapNotNull { event ->
            val eventDate = runCatching { LocalDate.parse(event.date) }.getOrNull() ?: return@mapNotNull null
            val remaining = ChronoUnit.DAYS.between(date, eventDate)
            if (remaining < 0) null else Triple(event, eventDate, remaining)
        }.sortedBy { it.third }.take(2)
        if (upcoming.isEmpty()) {
            text("Sinh nhật  ·  Ngày giỗ  ·  Kỷ niệm", 540f, 2100f, 27f, muted)
        } else {
            upcoming.forEachIndexed { index, item ->
                val y = 2100f + index * 55f
                text(item.first.title.take(25), 155f, y, 25f, ink, bold, Paint.Align.LEFT)
                text(if (item.third == 0L) "Hôm nay" else "Còn ${item.third} ngày",
                    925f, y, 24f, red, bold, Paint.Align.RIGHT)
            }
        }
        ruleLine(2225f)
        text("Giờ tốt  ·  Tiết khí  ·  Ngày lành", 540f, 2280f, 25f, muted)
        text("LỊCH - GIA ĐÌNH VIỆT", 540f, 2330f, 20f, ink, bold)
        return bitmap
    }

    private fun drawCenterCrop(canvas: Canvas, bitmap: Bitmap, destination: RectF) {
        val sourceRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val destinationRatio = destination.width() / destination.height()
        val source = if (sourceRatio > destinationRatio) {
            val width = (bitmap.height * destinationRatio).toInt().coerceAtLeast(1)
            val left = (bitmap.width - width) / 2
            Rect(left, 0, left + width, bitmap.height)
        } else {
            val height = (bitmap.width / destinationRatio).toInt().coerceAtLeast(1)
            val top = (bitmap.height - height) / 2
            Rect(0, top, bitmap.width, top + height)
        }
        canvas.drawBitmap(bitmap, source, destination, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true; isDither = true
        })
    }

    private fun loadDailyArtwork(context: Context, date: LocalDate): Bitmap? {
        val files = runCatching { context.assets.list("art")?.toList().orEmpty() }.getOrDefault(emptyList())
        val name = CalendarArtworkSelector.select(date, files) ?: return null
        return loadBitmap(context, "art/$name")
    }

    private fun loadBitmap(context: Context, path: String): Bitmap? =
        runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull()

    private fun loadTypeface(context: Context, path: String): Typeface? =
        runCatching { Typeface.createFromAsset(context.assets, path) }.getOrNull()
}
