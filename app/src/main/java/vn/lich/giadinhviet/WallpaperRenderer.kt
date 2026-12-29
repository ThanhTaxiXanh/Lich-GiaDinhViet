package vn.lich.giadinhviet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import java.io.File
import java.io.InputStream
import java.time.LocalDate

/**
 * Renders the lock-screen calendar image (1080 × 2400) from the same
 * [CalendarDateData] the in-app calendar card uses.
 *
 * Layout follows docs/LOCKSCREEN_DESIGN_SPEC.md: the top band is left empty
 * for the system clock and date, the illustration blends into the parchment,
 * the solar day number and lunar block share a two-column row, and the bottom
 * band keeps the system lock-screen buttons clear.
 */
object WallpaperRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 2400

    private val paper = 0xFFD8C2A0.toInt()
    private val ink = 0xFF17324E.toInt()
    private val red = 0xFF9F2B21.toInt()
    private val muted = 0xFF6B563E.toInt()
    private val rule = 0xFF8A6E4A.toInt()
    private val notePaper = 0xFFF2E3B6.toInt()
    private val sealPaper = 0xFFEADFC6.toInt()

    /**
     * The bundled illustrations are drawn on a white ground. Their alpha is
     * derived from brightness so the white ground disappears and the drawing
     * sinks into the parchment instead of sitting in a white block.
     */
    private val artworkBlendFilter: ColorFilter = ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                -0.32f, -0.64f, -0.12f, 0f, 255f
            )
        )
    )

    fun render(context: Context, date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()

        drawBackground(context, canvas, w, h)

        val artworkFiles = runCatching { context.assets.list("art")?.toList().orEmpty() }.getOrDefault(emptyList())
        val overrideStore = ArtworkOverrideStore(context)
        val data = CalendarDataProvider.build(
            date = date,
            events = events,
            availableArtwork = artworkFiles,
            customArtwork = overrideStore.customFor(date),
            bundledArtworkOverride = overrideStore.bundledFor(date),
            dayNote = DayNoteStore(context).noteFor(date)
        )

        val artRect = RectF(w * 0.05f, h * 0.268f, w * 0.95f, h * 0.530f)
        drawArtwork(context, canvas, data.artwork, data.artworkSource, artRect)

        val regular = loadTypeface(context, "fonts/Playfair.ttf") ?: Typeface.create("serif", Typeface.NORMAL)
        val bold = loadTypeface(context, "fonts/BeVietnamPro-Bold.ttf") ?: Typeface.create("serif", Typeface.BOLD)
        val italic = loadTypeface(context, "fonts/Playfair-Italic.ttf") ?: Typeface.create("serif", Typeface.ITALIC)

        fun paint(size: Float, color: Int, boldText: Boolean = false, italicText: Boolean = false, align: Paint.Align = Paint.Align.CENTER) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                textAlign = align
                typeface = when {
                    italicText -> italic
                    boldText -> bold
                    else -> regular
                }
            }

        fun drawText(value: String, anchorX: Float, baseline: Float, size: Float, color: Int, boldText: Boolean = false, italicText: Boolean = false, align: Paint.Align = Paint.Align.CENTER, maxWidth: Float = Float.MAX_VALUE) {
            val p = paint(size, color, boldText, italicText, align)
            while (p.measureText(value) > maxWidth && p.textSize > size * 0.55f) p.textSize -= 2f
            canvas.drawText(value, anchorX, baseline, p)
        }

        fun ruleLine(centerY: Float, fromX: Float = 0.10f, toX: Float = 0.90f) {
            canvas.drawLine(w * fromX, centerY, w * toX, centerY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule
                strokeWidth = 2.5f
            })
        }

        // Ornament: crescent moon between two cloud lines, echoing the paper calendar header.
        val ornamentY = h * 0.552f
        ruleLine(ornamentY, 0.08f, 0.40f)
        ruleLine(ornamentY, 0.60f, 0.92f)
        canvas.drawCircle(w * 0.50f, ornamentY - 4f, w * 0.019f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink })
        canvas.drawCircle(w * 0.508f, ornamentY - 8f, w * 0.016f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paper })
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawArc(RectF(w * 0.44f, ornamentY - 18f, w * 0.48f, ornamentY + 2f), 190f, 160f, false, cloudPaint)
        canvas.drawArc(RectF(w * 0.52f, ornamentY - 18f, w * 0.56f, ornamentY + 2f), 190f, 160f, false, cloudPaint)

        // Left column: solar day number.
        drawText(
            data.solar.dayOfMonth.toString(),
            w * 0.21f, h * 0.662f, w * 0.185f, ink,
            boldText = true, maxWidth = w * 0.34f
        )

        // Right column: weekday, solar month, lunar day and lunar year.
        val infoX = w * 0.545f
        drawText(data.weekday, infoX, h * 0.606f, w * 0.037f, ink, boldText = true, maxWidth = w * 0.33f)
        drawText("Tháng ${data.solar.monthValue} năm ${data.solar.year}", infoX, h * 0.628f, w * 0.026f, ink, maxWidth = w * 0.33f)
        drawText("Âm lịch ${data.lunar.day}/${data.lunar.month}", infoX, h * 0.652f, w * 0.037f, red, boldText = true, maxWidth = w * 0.33f)
        drawText("Năm ${data.lunar.canChiYear}", infoX, h * 0.674f, w * 0.025f, muted, maxWidth = w * 0.33f)

        // Red day seal with the day's Can Chi.
        val seal = RectF(w * 0.755f, h * 0.583f, w * 0.925f, h * 0.655f)
        canvas.drawRoundRect(seal, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sealPaper })
        canvas.drawRoundRect(seal, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red
            style = Paint.Style.STROKE
            strokeWidth = 5f
        })
        val sealParts = data.lunar.canChiDay.split(" ")
        drawText(sealParts.getOrElse(0) { "" }, seal.centerX(), seal.top + seal.height() * 0.42f, w * 0.024f, red, boldText = true, maxWidth = seal.width() * 0.86f)
        drawText(sealParts.getOrElse(1) { "" }, seal.centerX(), seal.top + seal.height() * 0.82f, w * 0.024f, red, boldText = true, maxWidth = seal.width() * 0.86f)
        drawText(
            if (data.isHoangDao) "Hoàng đạo" else "Hắc đạo",
            seal.centerX(), h * 0.678f, w * 0.022f, muted,
            italicText = true, maxWidth = w * 0.20f
        )

        ruleLine(h * 0.682f)

        // Two-line folk verse.
        drawText(data.quote.line1, w * 0.50f, h * 0.704f, w * 0.033f, ink, italicText = true, maxWidth = w * 0.80f)
        drawText(data.quote.line2, w * 0.50f, h * 0.727f, w * 0.033f, ink, italicText = true, maxWidth = w * 0.80f)

        ruleLine(h * 0.744f, 0.06f, 0.94f)

        // Sticky note: the family note of the day (when there is one), then upcoming events.
        val noteText = data.dayNote?.trim().orEmpty()
        val noteEvents = if (noteText.isEmpty()) data.upcomingEvents.take(3) else data.upcomingEvents.take(2)
        val noteLeft = w * 0.07f + w * 0.014f
        val noteRight = w * 0.545f - w * 0.014f
        val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = w * 0.019f
            color = ink
            typeface = italic
        }
        val noteLayout = if (noteText.isEmpty()) null else StaticLayout.Builder.obtain(
            noteText,
            0,
            noteText.length,
            noteTextPaint,
            (noteRight - noteLeft).toInt().coerceAtLeast(1)
        )
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()
        val noteRows = noteLayout?.lineCount ?: 0
        val rows = if (noteRows + noteEvents.size == 0) 1 else noteRows + noteEvents.size
        val note = RectF(w * 0.07f, h * 0.752f, w * 0.545f, h * 0.752f + h * 0.020f + h * 0.0235f * rows)
        canvas.drawRoundRect(note, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = notePaper })
        canvas.drawCircle(note.centerX(), note.top - 2f, w * 0.009f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red })

        var rowTop = note.top + h * 0.020f
        if (noteLayout != null) {
            canvas.save()
            canvas.translate(noteLeft, rowTop)
            noteLayout.draw(canvas)
            canvas.restore()
            rowTop += h * 0.0235f * noteRows
        }

        val daysPaint = paint(w * 0.020f, red, boldText = true, align = Paint.Align.RIGHT)
        val titlePaint = paint(w * 0.020f, ink, boldText = true, align = Paint.Align.LEFT)
        if (noteEvents.isEmpty() && noteLayout == null) {
            titlePaint.textSize = w * 0.017f
            canvas.drawText("Thêm sinh nhật, ngày giỗ, kỷ niệm", noteLeft, note.top + h * 0.023f, titlePaint)
        } else {
            noteEvents.forEachIndexed { index, item ->
                val baseline = rowTop + h * 0.0235f * index + h * 0.018f
                val label = if (item.daysRemaining == 0L) "Hôm nay" else "${item.daysRemaining} ngày"
                val labelWidth = daysPaint.measureText(label) + w * 0.012f
                val titleMax = note.width() - w * 0.028f - labelWidth
                canvas.drawText(ellipsize(titlePaint, item.event.title, titleMax), noteLeft, baseline, titlePaint)
                canvas.drawText(label, noteRight, baseline, daysPaint)
            }
        }

        // Right column: solar term, Tết countdown, auspicious hours.
        val rightX = w * 0.79f
        val rightMax = w * 0.30f
        drawText("Tiết ${data.solarTerm}", rightX, h * 0.772f, w * 0.026f, ink, boldText = true, maxWidth = rightMax)
        if (data.daysToTet >= 0) {
            val tetLabel = if (data.daysToTet == 0L) "Hôm nay là Tết" else "Còn ${data.daysToTet} ngày tới Tết"
            drawText(tetLabel, rightX, h * 0.795f, w * 0.026f, red, boldText = true, maxWidth = rightMax)
        }
        val hourLines = data.goodHours.chunked(3).take(2)
        hourLines.forEachIndexed { index, lineHours ->
            val prefix = if (index == 0) "Giờ tốt: " else ""
            drawText(prefix + lineHours.joinToString(", "), rightX, h * (0.818f + index * 0.018f), w * 0.0205f, ink, maxWidth = rightMax)
        }

        return bitmap
    }

    private fun drawBackground(context: Context, canvas: Canvas, w: Float, h: Float) {
        val wallpaperPaper = loadBitmap(context, "paper.jpg")
        if (wallpaperPaper != null) {
            drawCenterCrop(canvas, wallpaperPaper, RectF(0f, 0f, w, h))
            wallpaperPaper.recycle()
        } else {
            canvas.drawColor(paper)
        }
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG)
        vignette.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x33A08560.toInt(), 0x00A08560, 0x00000000, 0x26A08560),
            floatArrayOf(0f, 0.16f, 0.80f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, vignette)
    }

    private fun drawArtwork(context: Context, canvas: Canvas, artwork: String?, source: ArtworkSource, artRect: RectF) {
        if (artwork == null) {
            canvas.drawRoundRect(artRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFF2D8 })
            return
        }
        val bitmap = loadArtworkBitmap(context, artwork, source) ?: return
        val layer = canvas.saveLayer(artRect, null)
        drawCenterCrop(canvas, bitmap, artRect, artworkBlendFilter)
        bitmap.recycle()

        // Fade the illustration into the parchment instead of framing it.
        val horizontal = LinearGradient(
            artRect.left, 0f, artRect.right, 0f,
            intArrayOf(0x00FFFFFF, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 0.14f, 0.86f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = horizontal
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        val vertical = LinearGradient(
            0f, artRect.top, 0f, artRect.bottom,
            intArrayOf(0x00FFFFFF, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 0.12f, 0.86f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = vertical
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        canvas.restoreToCount(layer)
    }

    /** Draws [source] fitted into [dest] keeping its aspect ratio (centre crop). */
    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, dest: RectF, colorFilter: ColorFilter? = null) {
        val destRatio = dest.width() / dest.height()
        val sourceRatio = source.width.toFloat() / source.height.toFloat()
        val src: Rect
        if (sourceRatio > destRatio) {
            val cropWidth = (source.height * destRatio).toInt().coerceAtLeast(1)
            val left = (source.width - cropWidth) / 2
            src = Rect(left, 0, left + cropWidth, source.height)
        } else {
            val cropHeight = (source.width / destRatio).toInt().coerceAtLeast(1)
            val top = (source.height - cropHeight) / 2
            src = Rect(0, top, source.width, top + cropHeight)
        }
        canvas.drawBitmap(source, src, dest, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true
            isDither = true
            this.colorFilter = colorFilter
        })
    }

    private fun ellipsize(paint: Paint, value: String, maxWidth: Float): String {
        if (paint.measureText(value) <= maxWidth) return value
        var end = value.length
        while (end > 1 && paint.measureText(value.substring(0, end) + "…") > maxWidth) end--
        return value.substring(0, end).trimEnd() + "…"
    }

    private fun loadArtworkBitmap(context: Context, fileName: String, source: ArtworkSource): Bitmap? =
        if (source == ArtworkSource.USER_FILE) {
            loadScaled {
                val file = File(File(context.filesDir, ArtworkOverrideRules.DIRECTORY), fileName)
                if (file.isFile) file.inputStream() else null
            }
        } else {
            loadBitmap(context, "art/$fileName")
        }

    private fun loadBitmap(context: Context, path: String): Bitmap? =
        loadScaled { context.assets.open(path) }

    private fun loadScaled(maxDimension: Int = 2000, open: () -> InputStream?): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { stream -> BitmapFactory.decodeStream(stream, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = ArtworkOverrideRules.sampleSizeFor(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        open()?.use { stream -> BitmapFactory.decodeStream(stream, null, options) }
    }.getOrNull()

    private fun loadTypeface(context: Context, path: String): Typeface? =
        runCatching { Typeface.createFromAsset(context.assets, path) }.getOrNull()
}
