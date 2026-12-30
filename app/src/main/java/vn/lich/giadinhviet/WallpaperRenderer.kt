package vn.lich.giadinhviet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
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
 * Layout follows docs/LOCKSCREEN_DESIGN_SPEC.md and the approved mockups
 * (docs/IMG_4805.png, docs/IMG_4807.png): the top band stays empty for the
 * system clock, the illustration is trimmed of its white ground and multiplied
 * into the parchment, the cloud-and-moon ornament divides it from the day
 * block, and the verse, sticky note and almanac column sit on the lower sheet
 * above the system lock-screen shortcuts.
 */
object WallpaperRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 2400

    private val paper = 0xFFD3B98E.toInt()
    private val ink = 0xFF1E3A5F.toInt()
    private val red = 0xFF9F2A1E.toInt()
    private val brown = 0xFF5E4A33.toInt()
    private val rule = 0xFF5A4C3A.toInt()
    private val notePaper = 0xFFF4E3A3.toInt()
    private val noteInk = 0xFF3A2D19.toInt()
    private val sealPaper = 0xFFF6E9CB.toInt()
    private val gold = 0xFFE6C469.toInt()

    fun render(context: Context, date: LocalDate, events: List<FamilyEvent> = emptyList()): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()

        val paperBitmap = runCatching { loadBitmap(context, "paper.jpg") }.getOrNull()
        drawBackground(canvas, paperBitmap, w, h)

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

        val artRect = RectF(w * 0.045f, h * 0.258f, w * 0.955f, h * 0.553f)
        drawArtwork(context, canvas, data.artwork, data.artworkSource, artRect, paperBitmap, w, h)
        paperBitmap?.recycle()

        val regular = loadTypeface(context, "fonts/Playfair.ttf") ?: Typeface.create("serif", Typeface.NORMAL)
        val italic = loadTypeface(context, "fonts/Playfair-Italic.ttf") ?: Typeface.create("serif", Typeface.ITALIC)

        fun paint(
            size: Float,
            color: Int,
            boldText: Boolean = false,
            italicText: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER,
            weight: Float = 0.032f
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = align
            typeface = if (italicText) italic else regular
            if (boldText) {
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = size * weight
                strokeJoin = Paint.Join.ROUND
                isFakeBoldText = true
            }
        }

        /** Draws [value] inside [maxWidth], shrinking the text until it fits. */
        fun drawText(
            value: String,
            anchorX: Float,
            baseline: Float,
            size: Float,
            color: Int,
            boldText: Boolean = false,
            italicText: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER,
            maxWidth: Float = Float.MAX_VALUE,
            weight: Float = 0.032f
        ): Float {
            var currentSize = size
            val p = paint(size, color, boldText, italicText, align, weight)
            while (p.measureText(value) > maxWidth && currentSize > size * 0.55f) {
                currentSize -= 1.5f
                p.textSize = currentSize
                if (boldText) p.strokeWidth = currentSize * weight
            }
            canvas.drawText(value, anchorX, baseline, p)
            return p.measureText(value)
        }

        fun ruleLine(centerY: Float, fromX: Float = 0.083f, toX: Float = 0.917f) {
            canvas.drawLine(w * fromX, centerY, w * toX, centerY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = rule
                alpha = 190
                strokeWidth = 2.5f
            })
        }

        // Ornament: cloud curls on both sides of a gold moon with a navy crescent.
        val ornamentY = h * 0.5565f
        ruleLine(ornamentY, 0.083f, 0.345f)
        ruleLine(ornamentY, 0.625f, 0.917f)
        val moonX = w * 0.486f
        val moonR = w * 0.030f
        canvas.drawCircle(moonX, ornamentY, moonR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
        canvas.drawCircle(
            moonX + moonR * 0.36f, ornamentY - moonR * 0.06f, moonR * 0.92f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        )
        val curl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = w * 0.0034f
            strokeCap = Paint.Cap.ROUND
        }
        // Left cloud: two stacked arcs curling away from the moon, mirrored on the right.
        canvas.drawArc(
            RectF(moonX - moonR * 2.55f, ornamentY - moonR * 1.0f, moonX - moonR * 1.05f, ornamentY + moonR * 0.15f),
            185f, 150f, false, curl
        )
        canvas.drawArc(
            RectF(moonX - moonR * 3.9f, ornamentY - moonR * 0.55f, moonX - moonR * 2.4f, ornamentY + moonR * 0.6f),
            195f, 140f, false, curl
        )
        canvas.drawArc(
            RectF(moonX + moonR * 1.05f, ornamentY - moonR * 1.0f, moonX + moonR * 2.55f, ornamentY + moonR * 0.15f),
            205f, 150f, false, curl
        )
        canvas.drawArc(
            RectF(moonX + moonR * 2.4f, ornamentY - moonR * 0.55f, moonX + moonR * 3.9f, ornamentY + moonR * 0.6f),
            205f, 140f, false, curl
        )

        // Left: big solar day number.
        drawText(
            data.solar.dayOfMonth.toString(),
            w * 0.211f, h * 0.665f, w * 0.235f, ink,
            boldText = true, align = Paint.Align.CENTER, maxWidth = w * 0.36f
        )

        // Middle column: weekday, solar month, lunar day and lunar year.
        val infoX = w * 0.424f
        val infoMax = w * 0.35f
        drawText(data.weekday, infoX, h * 0.600f, w * 0.052f, ink, boldText = true, align = Paint.Align.LEFT, maxWidth = infoMax)
        drawText("Tháng ${data.solar.monthValue} năm ${data.solar.year}", infoX, h * 0.6235f, w * 0.039f, ink, align = Paint.Align.LEFT, maxWidth = infoMax)
        val lunarLabel = "Âm lịch ${data.lunar.day}/${data.lunar.month}"
        val lunarWidth = drawText(lunarLabel, infoX, h * 0.6505f, w * 0.056f, red, boldText = true, align = Paint.Align.LEFT, maxWidth = infoMax)
        // Brush underline sweeping under the lunar line, as on the printed sheet.
        val underlineEnd = (infoX + lunarWidth + w * 0.012f).coerceAtMost(infoX + infoMax)
        val underlineY = h * 0.6635f
        val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val mainStroke = Path().apply {
            moveTo(infoX - w * 0.004f, underlineY)
            quadTo((infoX + underlineEnd) / 2f, underlineY - h * 0.0035f, underlineEnd, underlineY - h * 0.0012f)
        }
        brush.strokeWidth = w * 0.0068f
        canvas.drawPath(mainStroke, brush)
        brush.strokeWidth = w * 0.0038f
        canvas.drawLine(
            underlineEnd - w * 0.004f, underlineY - h * 0.0012f,
            (underlineEnd + w * 0.032f).coerceAtMost(w * 0.755f), underlineY - h * 0.0036f, brush
        )
        drawText("Năm ${data.lunar.canChiYear}", infoX, h * 0.675f, w * 0.034f, brown, align = Paint.Align.LEFT, maxWidth = infoMax)

        // Right: red day seal with the day's Can Chi.
        val seal = RectF(w * 0.782f, h * 0.588f, w * 0.899f, h * 0.664f)
        canvas.drawRoundRect(seal, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sealPaper })
        canvas.drawRoundRect(seal, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = red
            style = Paint.Style.STROKE
            strokeWidth = 5f
        })
        val sealParts = data.lunar.canChiDay.split(" ")
        drawText(sealParts.getOrElse(0) { "" }, seal.centerX(), seal.top + seal.height() * 0.42f, w * 0.035f, red, boldText = true, maxWidth = seal.width() * 0.86f)
        drawText(sealParts.getOrElse(1) { "" }, seal.centerX(), seal.top + seal.height() * 0.83f, w * 0.035f, red, boldText = true, maxWidth = seal.width() * 0.86f)
        drawText(
            if (data.isHoangDao) "Hoàng đạo" else "Hắc đạo",
            seal.centerX(), h * 0.6815f, w * 0.021f, brown,
            italicText = true, maxWidth = w * 0.24f
        )

        ruleLine(h * 0.6956f)

        // Two-line folk verse.
        drawText(data.quote.line1, w * 0.50f, h * 0.720f, w * 0.037f, ink, italicText = true, boldText = true, maxWidth = w * 0.82f, weight = 0.012f)
        drawText(data.quote.line2, w * 0.50f, h * 0.7415f, w * 0.037f, ink, italicText = true, boldText = true, maxWidth = w * 0.82f, weight = 0.012f)

        ruleLine(h * 0.755f)

        // Sticky note: the family note of the day (when there is one), then upcoming events.
        val noteText = data.dayNote?.trim().orEmpty()
        val noteLeft = w * 0.083f
        val noteRight = w * 0.558f
        val noteTop = h * 0.756f
        val noteInnerLeft = noteLeft + w * 0.022f
        val noteInnerRight = noteRight - w * 0.022f
        val rowHeight = h * 0.019f
        val noteTopPad = h * 0.006f
        val maxRows = 3

        val noteTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = w * 0.029f
            color = noteInk
            typeface = regular
            isFakeBoldText = true
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = textSize * 0.026f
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
            noteLeft,
            noteTop,
            noteRight,
            noteTop + noteTopPad + rowHeight * totalRows + h * 0.006f
        )
        val noteShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = notePaper
            setShadowLayer(w * 0.016f, w * 0.004f, w * 0.006f, 0x661E1408)
        }
        canvas.drawRoundRect(note, 6f, 6f, noteShadow)
        canvas.drawRoundRect(note, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = notePaper })

        // Red glossy pin, half over the top edge of the note.
        val pinX = note.centerX()
        val pinY = note.top + h * 0.0015f
        val pinR = w * 0.0112f
        canvas.drawCircle(pinX, pinY, pinR * 1.05f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = notePaper
            setShadowLayer(w * 0.008f, w * 0.002f, w * 0.003f, 0x88140C06.toInt())
        })
        canvas.drawCircle(pinX, pinY, pinR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                pinX - pinR * 0.35f, pinY - pinR * 0.4f, pinR * 1.7f,
                intArrayOf(0xFFFF9078.toInt(), 0xFFB7281C.toInt(), 0xFF6B130D.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        })

        val rowTop = note.top + noteTopPad
        if (noteLayout != null) {
            canvas.save()
            canvas.translate(noteInnerLeft, rowTop)
            noteLayout.draw(canvas)
            canvas.restore()
        }

        val daysPaint = paint(w * 0.025f, red, boldText = true, align = Paint.Align.RIGHT, weight = 0.026f)
        val titlePaint = paint(w * 0.029f, noteInk, boldText = true, align = Paint.Align.LEFT, weight = 0.026f)
        if (noteEvents.isEmpty() && noteLayout == null) {
            titlePaint.textSize = w * 0.024f
            titlePaint.strokeWidth = titlePaint.textSize * 0.026f
            canvas.drawText("Thêm sinh nhật, ngày giỗ, kỷ niệm", noteInnerLeft, rowTop + rowHeight * 0.70f, titlePaint)
        } else {
            val eventsTop = rowTop + rowHeight * noteRows
            noteEvents.forEachIndexed { index, item ->
                val baseline = eventsTop + rowHeight * (index + 0.72f)
                val label = if (item.daysRemaining == 0L) "Hôm nay" else "${item.daysRemaining} ngày"
                val labelWidth = daysPaint.measureText(label) + w * 0.014f
                val titleMax = noteInnerRight - noteInnerLeft - labelWidth
                canvas.drawText(ellipsize(titlePaint, item.event.title, titleMax), noteInnerLeft, baseline, titlePaint)
                canvas.drawText(label, noteInnerRight, baseline, daysPaint)
            }
        }

        // Right column: solar term, Tết countdown, auspicious hours.
        val rightX = w * 0.745f
        val rightMax = w * 0.34f
        drawText("Tiết ${data.solarTerm}", rightX, h * 0.780f, w * 0.041f, ink, boldText = true, maxWidth = rightMax)
        if (data.daysToTet >= 0) {
            val tetLabel = if (data.daysToTet == 0L) "Hôm nay là Tết" else "Còn ${data.daysToTet} ngày tới Tết"
            drawText(tetLabel, rightX, h * 0.8015f, w * 0.040f, red, boldText = true, maxWidth = rightMax)
        }
        val hourLines = data.goodHours.chunked(3).take(2)
        hourLines.forEachIndexed { index, lineHours ->
            val prefix = if (index == 0) "Giờ tốt: " else ""
            drawText(prefix + lineHours.joinToString(", "), rightX, h * (0.823f + index * 0.021f), w * 0.026f, ink, maxWidth = rightMax)
        }

        return bitmap
    }

    private fun drawBackground(canvas: Canvas, paperBitmap: Bitmap?, w: Float, h: Float) {
        if (paperBitmap != null) {
            drawCenterCrop(canvas, paperBitmap, RectF(0f, 0f, w, h))
        } else {
            canvas.drawColor(paper)
        }
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG)
        vignette.shader = RadialGradient(
            w * 0.5f, h * 0.42f, h * 0.66f,
            intArrayOf(0x00000000, 0x00000000, 0x5535200A),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, vignette)
    }

    /**
     * Draws the illustration blended into the parchment. The blend is prepared
     * in an off-screen bitmap that first repeats the parchment (and vignette)
     * of the same rectangle, then multiplies the drawing over it and fades all
     * four edges to transparent, so the paper texture shows through instead of
     * the illustration sitting in a white block.
     */
    private fun drawArtwork(
        context: Context,
        canvas: Canvas,
        artwork: String?,
        source: ArtworkSource,
        artRect: RectF,
        paperBitmap: Bitmap?,
        w: Float,
        h: Float
    ) {
        if (artwork == null) {
            canvas.drawRoundRect(artRect, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1AFFF2D8 })
            return
        }
        val original = loadArtworkBitmap(context, artwork, source) ?: return
        val bitmap = if (source == ArtworkSource.BUNDLED) {
            trimWhiteMargins(original).also { if (it !== original) original.recycle() }
        } else {
            original
        }
        val outW = artRect.width().toInt().coerceAtLeast(1)
        val outH = artRect.height().toInt().coerceAtLeast(16)
        val blend = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val blendCanvas = Canvas(blend)
        val local = RectF(0f, 0f, outW.toFloat(), outH.toFloat())

        // Parchment and vignette exactly as they sit under this rectangle.
        if (paperBitmap != null) {
            val src = centerCropSource(paperBitmap, w / h)
            blendCanvas.drawBitmap(
                paperBitmap,
                src,
                RectF(-artRect.left, -artRect.top, w - artRect.left, h - artRect.top),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true; isDither = true }
            )
        } else {
            blendCanvas.drawColor(paper)
        }
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG)
        vignette.shader = RadialGradient(
            w * 0.5f - artRect.left, h * 0.42f - artRect.top, h * 0.66f,
            intArrayOf(0x00000000, 0x00000000, 0x5535200A),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        blendCanvas.drawRect(local, vignette)

        // Multiply the drawing into that parchment.
        val artSrc = centerCropSource(bitmap, outW / outH.toFloat())
        blendCanvas.drawBitmap(
            bitmap,
            artSrc,
            local,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isFilterBitmap = true
                isDither = true
                xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
            }
        )
        bitmap.recycle()

        // Fade the illustration into the parchment instead of framing it.
        val horizontal = LinearGradient(
            0f, 0f, outW.toFloat(), 0f,
            intArrayOf(0x00FFFFFF, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 0.16f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        blendCanvas.drawRect(local, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = horizontal
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        val vertical = LinearGradient(
            0f, 0f, 0f, outH.toFloat(),
            intArrayOf(0x00FFFFFF, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 0.12f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        blendCanvas.drawRect(local, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = vertical
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })

        canvas.drawBitmap(blend, artRect.left, artRect.top, Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
        blend.recycle()
    }

    /**
     * The bundled illustrations sit on a white ground. Cropping to the painted
     * area lets the drawing fill the sheet the way the mockups show, instead of
     * shrinking inside its white margin. Falls back to the original when no
     * clear margin is found.
     */
    private fun trimWhiteMargins(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return source
        val pixels = runCatching { IntArray(width * height).also { source.getPixels(it, 0, width, 0, 0, width, height) } }
            .getOrNull() ?: return source
        var left = width
        var right = 0
        var top = height
        var bottom = 0
        val step = 2
        var y = 0
        while (y < height) {
            val row = y * width
            var x = 0
            while (x < width) {
                val color = pixels[row + x]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                if (r < 238 || g < 238 || b < 238) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
                x += step
            }
            y += step
        }
        if (right <= left || bottom <= top) return source
        val boxWidth = right - left + 1
        val boxHeight = bottom - top + 1
        if (boxWidth < width * 0.4f || boxHeight < height * 0.4f) return source
        val padX = (width * 0.012f).toInt()
        val padY = (height * 0.012f).toInt()
        val cropLeft = (left - padX).coerceAtLeast(0)
        val cropTop = (top - padY).coerceAtLeast(0)
        val cropRight = (right + padX).coerceAtMost(width - 1)
        val cropBottom = (bottom + padY).coerceAtMost(height - 1)
        if (cropLeft == 0 && cropTop == 0 && cropRight == width - 1 && cropBottom == height - 1) return source
        return runCatching {
            Bitmap.createBitmap(source, cropLeft, cropTop, cropRight - cropLeft + 1, cropBottom - cropTop + 1)
        }.getOrDefault(source)
    }

    /** Source rectangle of [source] kept when centre-cropping it to [destRatio]. */
    private fun centerCropSource(source: Bitmap, destRatio: Float): Rect {
        val sourceRatio = source.width.toFloat() / source.height.toFloat()
        return if (sourceRatio > destRatio) {
            val cropWidth = (source.height * destRatio).toInt().coerceAtLeast(1)
            val left = (source.width - cropWidth) / 2
            Rect(left, 0, left + cropWidth, source.height)
        } else {
            val cropHeight = (source.width / destRatio).toInt().coerceAtLeast(1)
            val top = (source.height - cropHeight) / 2
            Rect(0, top, source.width, top + cropHeight)
        }
    }

    /** Draws [source] fitted into [dest] keeping its aspect ratio (centre crop). */
    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, dest: RectF) {
        val src = centerCropSource(source, dest.width() / dest.height())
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

    private fun loadScaled(maxDimension: Int = 1600, open: () -> InputStream?): Bitmap? = runCatching {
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
