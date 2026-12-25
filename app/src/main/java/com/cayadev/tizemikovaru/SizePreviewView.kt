package com.cayadev.tizemikovaru

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * The screen in small with the characters at the size that is set. On a watch they are hidden while the
 * settings are open, so without this the slider would move in the dark.
 */
class SizePreviewView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var figures: List<Drawable> = emptyList()
    private var share = 0.33f
    private var shownKey = ""
    private val round = resources.configuration.isScreenRound
    private val density = resources.displayMetrics.density
    private val frame = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clip = Path()

    /** [share]: size of a character as a part of the short side of the screen. */
    fun show(heroes: List<Hero>, outfit: String, share: Float) {
        val key = heroes.joinToString() + outfit
        if (key != shownKey) figures = heroes.mapNotNull {
            val id = resources.getIdentifier(Look.drawableName(it, outfit, Pose.IDLE), "drawable", context.packageName)
            if (id == 0) null else context.getDrawable(id)
        }
        shownKey = key
        this.share = share
        invalidate()
    }

    fun setLineColor(color: Int) { frame.color = color }

    override fun onDraw(canvas: Canvas) {
        val m = resources.displayMetrics
        val line = 1.5f * density
        val h = height - line * 2f
        // a phone screen is cut to its lower part, where the characters live
        val shape = if (round) 1f else min(m.widthPixels, m.heightPixels).toFloat() / maxOf(m.widthPixels, m.heightPixels)
        val w = min(h * (if (round) 1f else maxOf(shape, 0.46f)), width.toFloat() - line * 2f)
        rect.set(width / 2f - w / 2f, line, width / 2f + w / 2f, line + h)
        val r = if (round) w / 2f else 7f * density
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val s = w * share
        val n = figures.size
        val gap = if (n < 2) 0f else min(s * 0.52f, w - s * 0.48f).coerceAtLeast(s * 0.2f)
        val feet = if (round) line + h / 2f + s * 0.47f + (h / 2f - s * 0.58f).coerceAtLeast(0f) * 0.55f else line + h * 0.97f
        figures.forEachIndexed { i, d ->
            val x = rect.centerX() + (i - (n - 1) / 2f) * gap
            d.setBounds((x - s / 2f).toInt(), (feet - s * 0.98f).toInt(), (x + s / 2f).toInt(), (feet + s * 0.02f).toInt())
            d.draw(canvas)
        }
        canvas.restore()
        frame.style = Paint.Style.STROKE
        frame.strokeWidth = line
        canvas.drawRoundRect(rect, r, r, frame)
    }
}
