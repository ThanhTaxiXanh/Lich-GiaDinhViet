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

/** Vintage paper calendar artwork composed for Android lock screens. */
object WallpaperRenderer {
    private val paper = 0xFFF0DDB8.toInt()
    private val ink = 0xFF172F3B.toInt()
    private val red = 0xFF9D3029.toInt()
    private val brown = 0xFF72583F.toInt()
    private val border = 0xFF9B8059.toInt()

    fun render(context: Context, date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val out = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paperImage = loadBitmap(context, "paper.jpg")
        if (paperImage == null) canvas.drawColor(paper) else {
            canvas.drawBitmap(paperImage, null, Rect(0, 0, 1080, 2400),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
            paperImage.recycle()
        }
        canvas.drawRect(0f, 0f, 1080f, 2400f, Paint().apply { color = 0x20FFF3D5 })
        canvas.drawRoundRect(RectF(32f, 32f, 1048f, 2368f), 18f, 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x28FFF8E9 })
        canvas.drawRoundRect(RectF(52f, 52f, 1028f, 2348f), 12f, 12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border; style = Paint.Style.STROKE; strokeWidth = 2.5f
            })
        val serif = loadTypeface(context, "fonts/Playfair.ttf") ?: Typeface.create("serif", Typeface.NORMAL)
        val bold = loadTypeface(context, "fonts/BeVietnamPro-Bold.ttf") ?: Typeface.create("serif", Typeface.BOLD)
        val italic = loadTypeface(context, "fonts/Playfair-Italic.ttf") ?: Typeface.create("serif", Typeface.ITALIC)
        fun txt(s: String, x: Float, y: Float, size: Float, color: Int = ink,
                type: Typeface = serif, align: Paint.Align = Paint.Align.CENTER) {
            canvas.drawText(s, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color; typeface = type; textAlign = align
            })
        }
        fun line(y: Float, x1: Float = 105f, x2: Float = 975f) {
            canvas.drawLine(x1, y, x2, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border; strokeWidth = 2f
            })
        }
        fun divider(y: Float) {
            line(y, 165f, 915f)
            canvas.drawCircle(540f, y, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red })
            canvas.drawCircle(540f, y, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = border; style = Paint.Style.STROKE; strokeWidth = 1.5f
            })
        }

        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val weekday = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale("vi", "VN"))
            .replaceFirstChar { it.uppercase(Locale("vi", "VN")) }

        // Leave the top safe area for the operating system clock and date.
        txt("LỊCH - GIA ĐÌNH VIỆT", 540f, 485f, 27f, brown, bold)
        val artworkBox = RectF(125f, 525f, 955f, 1110f)
        val artwork = loadDailyArtwork(context, date)
        if (artwork != null) {
            drawCenterCrop(canvas, artwork, artworkBox)
            artwork.recycle()
            canvas.drawRoundRect(artworkBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x997B6040.toInt(); style = Paint.Style.STROKE; strokeWidth = 3f
            })
        } else {
            canvas.drawRoundRect(artworkBox, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE7D5B0.toInt() })
            txt("TRANH LỊCH THEO NGÀY", 540f, 825f, 32f, brown, bold)
        }

        divider(1150f)
        txt(weekday.uppercase(Locale("vi", "VN")), 540f, 1220f, 34f, brown, bold)
        // Gregorian date is the visual anchor, as in a tear-off paper calendar.
        txt(date.dayOfMonth.toString(), 540f, 1510f, 260f, ink, bold)
        txt("THÁNG ${date.monthValue}  NĂM ${date.year}", 540f, 1575f, 34f, brown, bold)
        txt("ÂM LỊCH  ·  ${lunar.day} THÁNG ${lunar.month}", 540f, 1650f, 40f, red, bold)

        val canChi = RectF(145f, 1690f, 935f, 1785f)
        canvas.drawRoundRect(canChi, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x18FFFFFF; style = Paint.Style.FILL
        })
        canvas.drawRoundRect(canChi, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red; style = Paint.Style.STROKE; strokeWidth = 2.5f
        })
        txt("NGÀY ${lunar.canChiDay}   ·   NĂM ${lunar.canChiYear}", 540f, 1750f, 31f, red, bold)
        txt(if (lunar.isLeapMonth) "Tháng nhuận" else "Lịch Âm Việt Nam", 540f, 1830f, 25f, brown)

        divider(1875f)
        txt("Gìn giữ nếp nhà, trân trọng từng ngày.", 540f, 1940f, 30f, ink, italic)
        txt("VIỆC NHÀ & NGÀY ĐÁNG NHỚ", 540f, 2010f, 27f, red, bold)

        val upcoming = events.mapNotNull { event ->
            val eventDate = runCatching { LocalDate.parse(event.date) }.getOrNull()
                ?: return@mapNotNull null
            val days = ChronoUnit.DAYS.between(date, eventDate)
            if (days < 0) null else Triple(event, eventDate, days)
        }.sortedBy { it.third }.take(2)

        if (upcoming.isEmpty()) {
            noteCard(canvas, RectF(130f, 2040f, 950f, 2180f), border)
            txt("Sinh nhật  ·  Ngày giỗ  ·  Kỷ niệm", 540f, 2120f, 27f, brown)
        } else {
            upcoming.forEachIndexed { i, item ->
                val top = 2035f + i * 112f
                noteCard(canvas, RectF(130f, top, 950f, top + 100f), border)
                txt(item.first.title.take(28), 175f, top + 43f, 26f, ink, bold, Paint.Align.LEFT)
                txt(if (item.third == 0L) "Hôm nay" else "Còn ${item.third} ngày",
                    905f, top + 76f, 22f, red, bold, Paint.Align.RIGHT)
            }
        }
        line(2260f)
        txt("LỊCH GIA ĐÌNH VIỆT", 540f, 2315f, 21f, brown, bold)
        return out
    }

    private fun noteCard(canvas: Canvas, rect: RectF, border: Int) {
        canvas.drawRoundRect(rect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x38FFFDF4 })
        canvas.drawRoundRect(rect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border; style = Paint.Style.STROKE; strokeWidth = 1.7f
        })
        // Small red pin at the top edge gives the event panel a pinned-note appearance.
        canvas.drawCircle(rect.centerX(), rect.top + 5f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9D3029.toInt() })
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
        val selected = CalendarArtworkSelector.select(date, files) ?: return null
        return loadBitmap(context, "art/$selected")
    }

    private fun loadBitmap(context: Context, path: String): Bitmap? =
        runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull()

    private fun loadTypeface(context: Context, path: String): Typeface? =
        runCatching { Typeface.createFromAsset(context.assets, path) }.getOrNull()
}
