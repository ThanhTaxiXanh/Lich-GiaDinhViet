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

/** Reference-led vintage calendar composition for Android lock screens. */
object WallpaperRenderer {
    private val paper = 0xFFE7D0A4.toInt()
    private val ink = 0xFF102D3A.toInt()
    private val red = 0xFF96352B.toInt()
    private val brown = 0xFF62452F.toInt()
    private val rule = 0xFF806442.toInt()

    fun render(context: Context, date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val out = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        loadBitmap(context, "paper.jpg")?.let { image ->
            canvas.drawBitmap(image, null, Rect(0, 0, 1080, 2400),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
            image.recycle()
        } ?: canvas.drawColor(paper)

        // Subtle warm wash and a fine aged-paper frame; keep the center uncluttered.
        canvas.drawColor(0x16F8E7C6)
        canvas.drawRect(55f, 45f, 1025f, 2355f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55835F3C; style = Paint.Style.STROKE; strokeWidth = 2f
        })
        canvas.drawLine(540f, 0f, 540f, 2400f, Paint().apply {
            color = 0x18835F3C; strokeWidth = 2f
        })
        canvas.drawLine(0f, 1180f, 1080f, 1180f, Paint().apply {
            color = 0x12835F3C; strokeWidth = 2f
        })

        val serif = font(context, "fonts/Playfair.ttf", Typeface.create("serif", Typeface.NORMAL))
        val bold = font(context, "fonts/BeVietnamPro-Bold.ttf", Typeface.create("sans-serif", Typeface.BOLD))
        val italic = font(context, "fonts/Playfair-Italic.ttf", Typeface.create("serif", Typeface.ITALIC))
        fun text(value: String, x: Float, y: Float, size: Float, color: Int = ink,
                 face: Typeface = serif, align: Paint.Align = Paint.Align.CENTER) {
            canvas.drawText(value, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color; typeface = face; textAlign = align
            })
        }
        fun strokeLine(x1: Float, y: Float, x2: Float, width: Float = 2f) {
            canvas.drawLine(x1, y, x2, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule; strokeWidth = width
            })
        }
        fun ornament(y: Float) {
            strokeLine(88f, y, 992f, 2f)
            canvas.drawCircle(540f, y, 19f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE7D0A4.toInt(); style = Paint.Style.FILL
            })
            canvas.drawCircle(540f, y, 17f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink; style = Paint.Style.STROKE; strokeWidth = 2f
            })
            canvas.drawArc(RectF(526f, y - 14f, 554f, y + 14f), -90f, 180f, true,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB58B38.toInt() })
            text("⌒  ❧  ⌒", 540f, y - 19f, 28f, ink, serif)
        }

        val lunar = VietnameseLunarCalendar.fromSolar(date)
        val vi = Locale("vi", "VN")
        val weekday = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, vi)
            .replaceFirstChar { it.uppercase(vi) }

        // The OS owns the clock/date/status icons. The artwork begins below their safe area.
        val art = loadDailyArtwork(context, date)
        if (art != null) {
            val target = RectF(70f, 575f, 1010f, 1260f)
            drawArtworkBlend(canvas, art, target)
            art.recycle()
        }

        ornament(1300f)

        // Asymmetric two-column date block from the supplied reference.
        text(date.dayOfMonth.toString(), 285f, 1740f, 330f, ink, bold)
        text(weekday, 700f, 1430f, 58f, brown, serif)
        text("Tháng ${date.monthValue} năm ${date.year}", 700f, 1505f, 39f, brown, serif)
        text("Âm lịch ${lunar.day}/${lunar.month}", 700f, 1575f, 43f, red, bold)
        strokeLine(475f, 1600f, 925f, 3f)

        val badge = RectF(835f, 1630f, 995f, 1785f)
        canvas.drawRoundRect(badge, 15f, 15f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red; style = Paint.Style.STROKE; strokeWidth = 5f
        })
        text(lunar.canChiDay, 915f, 1695f, 37f, red, bold)
        text("Ngày", 915f, 1740f, 24f, brown, serif)
        text("Năm ${lunar.canChiYear}", 700f, 1655f, 30f, brown, serif)

        text("Hoàng đạo", 915f, 1825f, 25f, brown, italic)
        text("Gìn giữ nếp nhà, trân trọng từng ngày.", 540f, 1885f, 34f, ink, italic)
        strokeLine(85f, 1910f, 995f, 2f)

        // Lower section: pinned family note at left, factual calendar panel at right.
        val upcoming = events.mapNotNull { event ->
            val eventDate = runCatching { LocalDate.parse(event.date) }.getOrNull()
                ?: return@mapNotNull null
            val days = ChronoUnit.DAYS.between(date, eventDate)
            if (days < 0) null else Triple(event, eventDate, days)
        }.sortedBy { it.third }.take(3)

        pinnedNote(canvas, RectF(82f, 1970f, 610f, 2245f))
        if (upcoming.isEmpty()) {
            text("Việc nhà & ngày đáng nhớ", 346f, 2040f, 28f, red, bold)
            text("Sinh nhật · Ngày giỗ · Kỷ niệm", 346f, 2140f, 24f, brown, serif)
        } else {
            upcoming.forEachIndexed { index, item ->
                val y = 2035f + index * 65f
                val title = item.first.title.take(23)
                text(title, 112f, y, 23f, brown, bold, Paint.Align.LEFT)
                val countdown = if (item.third == 0L) "Hôm nay" else "${item.third} ngày"
                text(countdown, 575f, y, 22f, red, bold, Paint.Align.RIGHT)
            }
        }

        text("LỊCH TIẾT KHÍ", 800f, 2025f, 29f, red, bold)
        text("Ngày ${date.dayOfMonth} tháng ${date.monthValue}", 800f, 2090f, 25f, brown, serif)
        text("Năm ${date.year}", 800f, 2140f, 25f, brown, serif)
        text("LỊCH GIA ĐÌNH VIỆT", 540f, 2320f, 22f, brown, bold)
        return out
    }

    private fun pinnedNote(canvas: Canvas, rect: RectF) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF3DFA7.toInt() }
        canvas.drawRoundRect(rect, 8f, 8f, fill)
        canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9B7847.toInt(); style = Paint.Style.STROKE; strokeWidth = 2f
        })
        canvas.drawCircle(rect.centerX(), rect.top + 5f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9D3029.toInt()
        })
        canvas.drawCircle(rect.centerX() - 3f, rect.top + 1f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFC4A0.toInt()
        })
    }

    /** Preserve illustration aspect ratio while avoiding the former white picture-card frame. */
    private fun drawArtworkBlend(canvas: Canvas, bitmap: Bitmap, destination: RectF) {
        val sourceRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val destRatio = destination.width() / destination.height()
        val src = if (sourceRatio > destRatio) {
            val w = (bitmap.height * destRatio).toInt().coerceAtLeast(1)
            val left = (bitmap.width - w) / 2
            Rect(left, 0, left + w, bitmap.height)
        } else {
            val h = (bitmap.width / destRatio).toInt().coerceAtLeast(1)
            val top = (bitmap.height - h) / 2
            Rect(0, top, bitmap.width, top + h)
        }
        canvas.drawBitmap(bitmap, src, destination, Paint(Paint.ANTI_ALIAS_FLAG).apply {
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

    private fun font(context: Context, path: String, fallback: Typeface): Typeface =
        runCatching { Typeface.createFromAsset(context.assets, path) }.getOrDefault(fallback)
}
