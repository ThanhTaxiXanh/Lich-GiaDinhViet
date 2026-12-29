package vn.lich.giadinhviet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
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
 * Layout follows docs/LOCKSCREEN_DESIGN_SPEC.md and the approved mockup: the
 * top band is left empty for the system clock, the illustration multiplies
 * into the parchment below it, the moon ornament divides the artwork from the
 * almanac row, the day block sits on the left with a red Can Chi seal on the
 * right, and the bottom band carries the verse, the sticky note and the
 * almanac column while keeping the system lock-screen buttons clear.
 */
object WallpaperRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 2400

    private val paper = 0xFFD3B98E.toInt()
    private val ink = 0xFF1E3A5F.toInt()
    private val red = 0xFF9F2A1E.toInt()
    private val brown = 0xFF5E4A33.toInt()
    private val rule = 0xFF6A5439.toInt()
    private val notePaper = 0xFFF3E1A4.toInt()
    private val noteInk = 0xFF3A2D19.toInt()
    private val sealPaper = 0xFFF0E4C6.toInt()
    private val gold = 0xFFE6C469.toInt()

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

        val artRect = RectF(w * 0.055f, h * 0.272f, w * 0.945f, h * 0.528f)
        drawArtwork(context, canvas, data.artwork, data.artworkSource, artRect)

        val regular = loadTypeface(context, "fonts/Playfair.ttf") ?: Typeface.create("serif", Typeface.NORMAL)
        val italic = loadTypeface(context, "fonts/Playfair-Italic.ttf") ?: Typeface.create("serif", Typeface.ITALIC)

        fun paint(
            size: Float,
            color: Int,
            boldText: Boolean = false,
            italicText: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (italicText) italic else regular
            if (boldText) {
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = size * 0.032f
                strokeJoin = Paint.Join.ROUND
                isFakeBoldText = true
            }
        }

        fun drawText(
            value: String,
            anchorX: Float,
            baseline: Float,
            size: Float,
            color: Int,
            boldText: Boolean = false,
            italicText: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER,
            maxWidth: Float = Float.MAX_VALUE
        ) {
            var currentSize = size
            val p = paint(size, color, boldText, italicText, align)
            while (p.measureText(value) > maxWidth && currentSize > size * 0.55f) {
                currentSize -= 2f
                p.textSize = currentSize
                if (boldText) p.strokeWidth = currentSize * 0.032f
            }
            canvas.drawText(value, anchorX, baseline, p)
        }

        fun ruleLine(centerY: Float, fromX: Float = 0.083f, toX: Float = 0.915f) {
            canvas.drawLine(w * fromX, centerY, w * toX, centerY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule
                strokeWidth = 2.5f
            })
        }

        // Ornament: gold moon disc with a navy crescent and cloud curls between two lines.
        val ornamentY = h * 0.552f
        ruleLine(ornamentY, 0.083f, 0.352f)
        ruleLine(ornamentY, 0.598f, 0.915f)
        val moonX = w * 0.475f
        val moonR = w * 0.030f
        canvas.drawCircle(moonX, ornamentY, moonR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
        canvas.drawCircle(
            moonX + moonR * 0.30f, ornamentY - moonR * 0.16f, moonR * 0.80f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        )
        val curl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = w * 0.0032f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(
            RectF(moonX - moonR * 2.3f, ornamentY - moonR * 0.9f, moonX - moonR * 0.9f, ornamentY + moonR * 0.5f),
            185f, 150f, false, curl
        )
        canvas.drawArc(
            RectF(moonX + moonR * 0.9f, ornamentY - moonR * 0.9f, moonX + moonR * 2.3f, ornamentY + moonR * 0.5f),
            205f, 150f, false, curl
        )

        // Left: big solar day number.
        drawText(
            data.solar.dayOfMonth.toString(),
            w * 0.212f, h * 0.657f, w * 0.235f, ink,
            boldText = true, align = Paint.Align.CENTER, maxWidth = w * 0.36f
        )

        // Middle column: weekday, solar month, lunar day and lunar year.
        val infoX = w * 0.422f
        val infoMax = w * 0.34f
        drawText(data.weekday, infoX, h * 0.604f, w * 0.058f, ink, boldText = true, align = Paint.Align.LEFT, maxWidth = infoMax)
        drawText("Tháng ${data.solar.monthValue} năm ${data.solar.year}", infoX, h * 0.629f, w * 0.038f, ink, align = Paint.Align.LEFT, maxWidth = infoMax)
        drawText("Âm lịch ${data.lunar.day}/${data.lunar.month}", infoX, h * 0.654f, w * 0.042f, red, boldText = true, align = Paint.Align.LEFT, maxWidth = infoMax)
        drawText("Năm ${data.lunar.canChiYear}", infoX, h * 0.678f, w * 0.030f, brown, align = Paint.Align.LEFT, maxWidth = infoMax)

        // Right: red day seal with the day's Can Chi.
        val seal = RectF(w * 0.766f, h * 0.594f, w * 0.906f, h * 0.660f)
        canvas.drawRoundRect(seal, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sealPaper })
        canvas.drawRoundRect(seal, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red
            style = Paint.Style.STROKE
            strokeWidth = 5f
        })
        val sealParts = data.lunar.canChiDay.split(" ")
        drawText(sealParts.getOrElse(0) { "" }, seal.centerX(), seal.top + seal.height() * 0.42f, w * 0.030f, red, boldText = true, maxWidth = seal.width() * 0.86f)
        drawText(sealParts.getOrElse(1) { "" }, seal.centerX(), seal.top + seal.height() * 0.82f, w * 0.030f, red, boldText = true, maxWidth = seal.width() * 0.86f)
        drawText(
            if (data.isHoangDao) "Hoàng đạo" else "Hắc đạo",
            seal.centerX(), h * 0.686f, w * 0.023f, brown,
            italicText = true, maxWidth = w * 0.24f
        )

        ruleLine(h * 0.694f)

        // Two-line folk verse.
        drawText(data.quote.line1, w * 0.50f, h * 0.716f, w * 0.036f, ink, italicText = true, maxWidth = w * 0.82f)
        drawText(data.quote.line2, w * 0.50f, h * 0.739f, w * 0.036f, ink, italicText = true, maxWidth = w * 0.82f)

        ruleLine(h * 0.752f)

        // Sticky note: the family note of the day (when there is one), then upcoming events.
        val noteText = data.dayNote?.trim().orEmpty()
        val notePaperRect = RectF(w * 0.083f, h * 0.757f, w * 0.580f, h * 0.840f)
        val noteInnerLeft = notePaperRect.left + w * 0.022f
        val noteInnerRight = notePaperRect.right - w * 0.022f
        val rowHeight = h * 0.022f
        val noteTopPad = h * 0.014f
        val maxRows = 3

        val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = w * 0.023f
            color = noteInk
            typeface = regular
            isFakeBoldText = true
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = textSize * 0.028f
            strokeJoin = Paint.Join.ROUND
        }
        val noteLayout = if (noteText.isEmpty()) null else StaticLayout.Builder.obtain(
            noteText,
            0,
            noteText.length,
            noteTextPaint,
            (noteInnerRight - noteInnerLeft).toInt().coerceAtLeast(1)
        )
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()
        val noteRows = noteLayout?.lineCount ?: 0
        val noteEvents = data.upcomingEvents.take((maxRows - noteRows).coerceAtLeast(0))
        val totalRows = if (noteRows + noteEvents.size == 0) 1 else noteRows + noteEvents.size
        val note = RectF(
            notePaperRect.left,
            notePaperRect.top,
            notePaperRect.right,
            (notePaperRect.top + noteTopPad + rowHeight * totalRows + h * 0.010f).coerceAtMost(h * 0.842f)
        )
        canvas.drawRoundRect(
            RectF(note.left + w * 0.004f, note.top + h * 0.004f, note.right + w * 0.004f, note.bottom + h * 0.004f),
            10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x332A1D0A }
        )
        canvas.drawRoundRect(note, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = notePaper })
        val pinX = note.centerX()
        val pinY = note.top + h * 0.008f
        canvas.drawCircle(pinX, pinY, w * 0.010f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8A2A1E.toInt() })
        canvas.drawCircle(pinX - w * 0.003f, pinY - w * 0.003f, w * 0.003f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFE0C2 })

        val rowTop = note.top + noteTopPad
        if (noteLayout != null) {
            canvas.save()
            canvas.translate(noteInnerLeft, rowTop)
            noteLayout.draw(canvas)
            canvas.restore()
        }

        val daysPaint = paint(w * 0.022f, red, boldText = true, align = Paint.Align.RIGHT)
        val titlePaint = paint(w * 0.023f, noteInk, boldText = true, align = Paint.Align.LEFT)
        if (noteEvents.isEmpty() && noteLayout == null) {
            titlePaint.textSize = w * 0.019f
            titlePaint.strokeWidth = titlePaint.textSize * 0.028f
            canvas.drawText("Thêm sinh nhật, ngày giỗ, kỷ niệm", noteInnerLeft, rowTop + rowHeight * 0.72f, titlePaint)
        } else {
            val eventsTop = rowTop + rowHeight * noteRows
            noteEvents.forEachIndexed { index, item ->
                val baseline = eventsTop + rowHeight * (index + 0.74f)
                val label = if (item.daysRemaining == 0L) "Hôm nay" else "${item.daysRemaining} ngày"
                val labelWidth = daysPaint.measureText(label) + w * 0.012f
                val titleMax = noteInnerRight - noteInnerLeft - labelWidth
                canvas.drawText(ellipsize(titlePaint, item.event.title, titleMax), noteInnerLeft, baseline, titlePaint)
                canvas.drawText(label, noteInnerRight, baseline, daysPaint)
            }
        }

        // Right column: solar term, Tết countdown, auspicious hours.
        val rightX = w * 0.79f
        val rightMax = w * 0.33f
        drawText("Tiết ${data.solarTerm}", rightX, h * 0.776f, w * 0.034f, ink, boldText = true, maxWidth = rightMax)
        if (data.daysToTet >= 0) {
            val tetLabel = if (data.daysToTet == 0L) "Hôm nay là Tết" else "Còn ${data.daysToTet} ngày tới Tết"
            drawText(tetLabel, rightX, h * 0.799f, w * 0.034f, red, boldText = true, maxWidth = rightMax)
        }
        val hourLines = data.goodHours.chunked(3).take(2)
        hourLines.forEachIndexed { index, lineHours ->
            val prefix = if (index == 0) "Giờ tốt: " else ""
            drawText(prefix + lineHours.joinToString(", "), rightX, h * (0.821f + index * 0.019f), w * 0.025f, ink, maxWidth = rightMax)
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
        canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x16E7C27D })
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG)
        vignette.shader = RadialGradient(
            w * 0.5f, h * 0.44f, h * 0.62f,
            intArrayOf(0x00000000, 0x00000000, 0x4D33200C),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, vignette)
    }

    private fun drawArtwork(context: Context, canvas: Canvas, artwork: String?, source: ArtworkSource, artRect: RectF) {
        if (artwork == null) {
            canvas.drawRoundRect(artRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1AFFF2D8 })
            return
        }
        val bitmap = loadArtworkBitmap(context, artwork, source) ?: return
        val layer = canvas.saveLayer(
            artRect,
            Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) }
        )
        drawCenterCrop(canvas, bitmap, artRect)
        bitmap.recycle()

        // Fade the illustration into the parchment instead of framing it.
        val horizontal = LinearGradient(
            artRect.left, 0f, artRect.right, 0f,
            intArrayOf(0x00FFFFFF, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 0.18f, 0.82f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = horizontal
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        val vertical = LinearGradient(
            0f, artRect.top, 0f, artRect.bottom,
            intArrayOf(0x00FFFFFF, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 0.15f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = vertical
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        canvas.restoreToCount(layer)
    }

    /** Draws [source] fitted into [dest] keeping its aspect ratio (centre crop). */
    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, dest: RectF) {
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
