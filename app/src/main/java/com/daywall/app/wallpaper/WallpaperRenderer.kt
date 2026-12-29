package com.daywall.app.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import com.daywall.app.core.LINE_HEIGHT
import com.daywall.app.core.LineCounter
import com.daywall.app.core.MAX_LINES
import com.daywall.app.core.Task
import com.daywall.app.core.layoutWallpaper
import java.time.LocalDate

object WallpaperRenderer {
    private val GREEN = Color.rgb(34, 197, 94)

    fun render(heading: String, tasks: List<Task>, today: LocalDate, width: Int, height: Int, home: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)

        val counter = LineCounter { text, size, w -> textLayout(text, size, w).lineCount }
        val layout = layoutWallpaper(tasks, width, height, home, counter)

        val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = layout.titleSize
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        // Letter spacing would break the joins between Arabic letters.
        val rtl = TextDirectionHeuristics.FIRSTSTRONG_LTR.isRtl(heading, 0, heading.length)
        title.letterSpacing = if (rtl) 0f else 0.08f
        // A long heading shrinks to stay inside the side margins.
        val maxWidth = width * 0.84f
        val measured = title.measureText(heading)
        if (measured > maxWidth) title.textSize *= maxWidth / measured
        canvas.drawText(heading, width / 2f, layout.titleBaseline, title)

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val box = layout.boxSize
        for (row in layout.rows) {
            stroke.color = Color.WHITE
            stroke.strokeWidth = box * 0.09f
            canvas.drawRoundRect(
                row.boxLeft, row.boxTop, row.boxLeft + box, row.boxTop + box,
                box * 0.15f, box * 0.15f, stroke,
            )
            if (row.task.isDone(today)) {
                stroke.color = GREEN
                stroke.strokeWidth = box * 0.17f
                val check = Path().apply {
                    moveTo(row.boxLeft + box * 0.2f, row.boxTop + box * 0.52f)
                    lineTo(row.boxLeft + box * 0.42f, row.boxTop + box * 0.74f)
                    lineTo(row.boxLeft + box * 0.82f, row.boxTop + box * 0.26f)
                }
                canvas.drawPath(check, stroke)
            }
            drawText(canvas, textLayout(row.task.title, layout.textSize, layout.textWidth), layout.textLeft, row.textTop)
        }

        if (layout.hidden > 0) {
            val more = textLayout("+${layout.hidden} مهام أخرى", layout.textSize, layout.textWidth)
            drawText(canvas, more, layout.textLeft, layout.moreTop)
        }
        return bitmap
    }

    private fun drawText(canvas: Canvas, text: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        text.draw(canvas)
        canvas.restore()
    }

    private fun textLayout(text: String, size: Float, width: Int): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        // Right-align both Arabic and Latin titles while keeping each one's own direction.
        val rtl = TextDirectionHeuristics.FIRSTSTRONG_RTL.isRtl(text, 0, text.length)
        val spacing = size * LINE_HEIGHT - paint.fontSpacing
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setAlignment(if (rtl) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE)
            .setLineSpacing(spacing, 1f)
            .setIncludePad(false)
            .setMaxLines(MAX_LINES)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }
}
