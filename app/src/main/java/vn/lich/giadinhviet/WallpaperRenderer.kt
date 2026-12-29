package vn.lich.giadinhviet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.LocalDate

object WallpaperRenderer {
    fun render(date: LocalDate): Bitmap {
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.rgb(220, 190, 142))
        val paper = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(243, 226, 190) }
        canvas.drawRoundRect(RectF(35f, 35f, 1045f, 2365f), 22f, 22f, paper)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(166, 132, 87)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(58f, 58f, 1022f, 2342f), 18f, 18f, line)
        val ink = android.graphics.Color.rgb(24, 57, 70)
        val red = android.graphics.Color.rgb(150, 49, 40)
        val muted = android.graphics.Color.rgb(94, 76, 55)
        fun draw(value: String, y: Float, size: Float, color: Int, bold: Boolean = false) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            canvas.drawText(value, 540f, y, paint)
        }
        val lunar = VietnameseLunarCalendar.fromSolar(date)
        draw("LỊCH - GIA ĐÌNH VIỆT", 220f, 48f, ink, true)
        draw(date.toString(), 330f, 38f, muted)
        draw(date.dayOfMonth.toString(), 820f, 300f, ink, true)
        draw("Tháng " + date.monthValue + " năm " + date.year, 900f, 54f, ink, true)
        canvas.drawLine(130f, 980f, 950f, 980f, line)
        draw("Âm lịch " + lunar.day + "/" + lunar.month, 1080f, 76f, red, true)
        draw("Năm " + lunar.canChiYear, 1160f, 48f, muted, true)
        draw("Ngày " + lunar.canChiDay, 1230f, 42f, muted)
        canvas.drawLine(130f, 1320f, 950f, 1320f, line)
        draw("Gìn giữ nếp nhà, trân trọng từng ngày.", 1450f, 38f, ink, true)
        draw("Ảnh lịch được tạo từ dữ liệu trên thiết bị", 2210f, 28f, muted)
        return bitmap
    }
}
