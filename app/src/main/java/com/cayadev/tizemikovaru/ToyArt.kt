package com.cayadev.tizemikovaru

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/** The favourite toys: Tizemi's stage microphone and Kovaru's vinyl record. Drawn around (0, 0), about 30 units tall. */
class ToyArt {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rect = RectF()

    /** [u] is the size of one unit in px; [golden] is the rare version worth more points. */
    fun draw(canvas: Canvas, hero: Hero, look: Palette, u: Float, golden: Boolean = false) {
        if (hero == Hero.TIZEMI) microphone(canvas, look, u, golden) else record(canvas, look, u, golden)
    }

    private fun microphone(canvas: Canvas, look: Palette, u: Float, golden: Boolean) {
        val body = if (golden) 0xFFB97F18.toInt() else look.ink
        val head = if (golden) 0xFFFFC93C.toInt() else look.accent
        // light rim, so the dark handle stays visible on a black watch face
        path.reset()
        path.moveTo(-3.6f * u, -3f * u); path.lineTo(3.6f * u, -3f * u)
        path.lineTo(2.3f * u, 14f * u); path.quadTo(0f, 16.4f * u, -2.3f * u, 14f * u)
        path.close()
        line.color = look.second
        line.strokeWidth = 2.6f * u
        canvas.drawPath(path, line)
        canvas.drawCircle(0f, -9f * u, 7f * u, line)
        fill.color = body
        canvas.drawPath(path, fill)
        fill.color = head
        canvas.drawCircle(0f, -9f * u, 7f * u, fill)
        // mesh
        line.color = Color.argb(110, 0, 0, 0)
        line.strokeWidth = 0.8f * u
        for (k in -1..1) {
            val y = -9f + k * 3.4f
            val half = kotlin.math.sqrt(49f - (k * 3.4f) * (k * 3.4f))
            canvas.drawLine(-half * u, y * u, half * u, y * u, line)
            canvas.drawLine(k * 3.4f * u, (-9f - half) * u, k * 3.4f * u, (-9f + half) * u, line)
        }
        // collar and switch
        fill.color = look.second
        rect.set(-4.4f * u, -4.4f * u, 4.4f * u, -1.4f * u)
        canvas.drawRoundRect(rect, 1.4f * u, 1.4f * u, fill)
        fill.color = head
        rect.set(-1f * u, 2f * u, 1f * u, 6f * u)
        canvas.drawRoundRect(rect, 1f * u, 1f * u, fill)
        fill.color = Color.argb(150, 255, 255, 255)
        canvas.drawCircle(-2.6f * u, -11.6f * u, 1.7f * u, fill)
    }

    private fun record(canvas: Canvas, look: Palette, u: Float, golden: Boolean) {
        val r = 14f * u
        fill.color = if (golden) 0xFFB97F18.toInt() else look.ink
        canvas.drawCircle(0f, 0f, r, fill)
        line.color = look.second
        line.strokeWidth = 1.3f * u
        canvas.drawCircle(0f, 0f, r, line)
        line.color = Color.argb(if (golden) 120 else 70, 255, 255, 255)
        line.strokeWidth = 0.6f * u
        for (g in floatArrayOf(11.6f, 9.6f, 7.8f)) canvas.drawCircle(0f, 0f, g * u, line)
        // two light streaks turn with the record, so the spin is visible
        line.color = Color.argb(150, 255, 255, 255)
        line.strokeWidth = 1.5f * u
        for (a in floatArrayOf(-0.75f, 2.39f)) for (d in floatArrayOf(-0.12f, 0.12f)) {
            canvas.drawLine(cos(a + d) * 7.6f * u, sin(a + d) * 7.6f * u, cos(a + d) * 12f * u, sin(a + d) * 12f * u, line)
        }
        fill.color = if (golden) 0xFFFFC93C.toInt() else look.accent
        canvas.drawCircle(0f, 0f, 5.6f * u, fill)
        fill.color = look.second
        rect.set(-3f * u, -3.4f * u, 3f * u, -2f * u)
        canvas.drawRoundRect(rect, 0.7f * u, 0.7f * u, fill)
        canvas.drawCircle(0f, 0f, 1.3f * u, fill)
    }
}
