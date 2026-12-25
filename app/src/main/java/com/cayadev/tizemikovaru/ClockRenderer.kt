package com.cayadev.tizemikovaru

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/**
 * Draws the floating clock in one of 6 designs, using one of 5 selectable fonts.
 * All coordinates are window-local; the window is [w] x [h] (clockW x clockH).
 *
 * Centering: each font gets a fixed text size derived from its worst-case digit pair width and
 * its digit ink height, so the size never jumps between minutes. The baseline is computed from the
 * union of the actual digit ink bounds (getTextBounds), so digits are optically centered even for
 * fonts whose glyphs sit oddly relative to the baseline (e.g. CaYa Font).
 *
 * CaYa Font has no ':' glyph, so for that font the separator is drawn as two round dots.
 */
class ClockRenderer(private val assets: AssetManager, private val density: Float) {

    var design: String = Prefs.DESIGN_CAPSULE; private set
    var font: String = Prefs.FONT_CAYA; private set
    var accent: String = Prefs.ACCENT_AUTO; private set

    private var hero = Hero.TIZEMI
    private var look = Look.palette(Hero.TIZEMI, Look.STAGE)

    // accent colours, see applyAccentPalette()
    private var acc = look.accent
    private var accGlowSoft = acc
    private var accGlowText = acc
    private var accGlowFaint = acc
    private var accNeonCore = acc
    private var accNeonOuter = acc
    private var accDot = acc

    private val typefaces = HashMap<String, Typeface>()

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.LEFT
    }
    private val rect = RectF()
    private val rect2 = RectF()
    private val bounds = Rect()
    private val path = Path()

    // layout cache (recomputed when font or window size changes)
    private var layoutKey = ""
    private var textSize = 20f
    private var baselineOffset = 0f   // baseline relative to vertical center
    private var inkTop = 0f           // digit ink top relative to baseline (negative)
    private var inkBottom = 0f
    private var pairWidth = 0f        // widest two-digit pair
    private var sepWidth = 0f
    private var synthColon = false

    private fun dp(v: Float) = v * density

    fun setAppearance(design: String?, font: String?, accent: String? = this.accent, hero: Hero = this.hero, look: Palette = this.look) {
        this.hero = hero
        this.look = look
        this.design = if (design in Prefs.CLOCK_DESIGNS) design!! else Prefs.DESIGN_CAPSULE
        this.font = if (font in Prefs.CLOCK_FONTS) font!! else Prefs.FONT_CAYA
        this.accent = if (accent in Prefs.CLOCK_ACCENTS) accent!! else Prefs.ACCENT_AUTO
        applyAccentPalette()
        layoutKey = ""
    }

    private fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

    private fun mix(c: Int, other: Int, t: Float): Int {
        val r = (Color.red(c) + (Color.red(other) - Color.red(c)) * t).toInt()
        val g = (Color.green(c) + (Color.green(other) - Color.green(c)) * t).toInt()
        val b = (Color.blue(c) + (Color.blue(other) - Color.blue(c)) * t).toInt()
        return Color.rgb(r, g, b)
    }

    private fun applyAccentPalette() {
        acc = accentColor(accent, look)
        accDot = if (accent == Prefs.ACCENT_AUTO) look.second else mix(acc, Color.WHITE, 0.6f)
        accNeonCore = mix(acc, Color.WHITE, 0.45f)
        accNeonOuter = acc
        accGlowSoft = withAlpha(acc, 0xAA)
        accGlowText = withAlpha(acc, 0xCC)
        accGlowFaint = withAlpha(acc, 0x88)
    }

    private fun typefaceFor(f: String): Typeface = typefaces.getOrPut(f) {
        try {
            when (f) {
                Prefs.FONT_CAYA -> Typeface.createFromAsset(assets, "fonts/caya_font.otf")
                Prefs.FONT_PIXEL -> Typeface.createFromAsset(assets, "fonts/pixelify_sans.ttf")
                Prefs.FONT_MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                Prefs.FONT_SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        } catch (e: Exception) {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    // ------------------------------------------------------------------ layout

    private fun inkBoundsOf(s: String): Rect {
        text.getTextBounds(s, 0, s.length, bounds)
        return Rect(bounds)
    }

    private fun ensureLayout(w: Float, h: Float) {
        val key = "$design|$font|${w}x$h"
        if (key == layoutKey) return
        text.typeface = typefaceFor(font)
        synthColon = font == Prefs.FONT_CAYA
        text.textSize = 100f

        // union of digit ink bounds
        var top = Float.MAX_VALUE; var bottom = -Float.MAX_VALUE
        for (d in '0'..'9') {
            val b = inkBoundsOf(d.toString())
            if (b.isEmpty) continue
            top = minOf(top, b.top.toFloat()); bottom = maxOf(bottom, b.bottom.toFloat())
        }
        if (top > bottom) { top = -70f; bottom = 0f }

        var pair = 0f
        for (a in '0'..'9') for (b in '0'..'9') pair = maxOf(pair, text.measureText("$a$b"))
        val sep = if (synthColon) 100f * 0.30f else maxOf(text.measureText(":"), 100f * 0.18f)
        val total = pair * 2f + sep
        val inkH = bottom - top

        // space reserved by the design's frame
        val maxTextW = w * when (design) {
            Prefs.DESIGN_NEON_GLOW, Prefs.DESIGN_MINIMAL -> 0.90f
            Prefs.DESIGN_STAGE_PASS -> 0.78f
            else -> 0.80f
        }
        val maxInkH = h * when (design) {
            Prefs.DESIGN_NEON_GLOW, Prefs.DESIGN_MINIMAL -> 0.74f
            else -> 0.60f
        }
        val size = 100f * minOf(maxTextW / total, maxInkH / inkH)
        textSize = size
        text.textSize = size
        val k = size / 100f
        inkTop = top * k; inkBottom = bottom * k
        pairWidth = pair * k; sepWidth = sep * k
        baselineOffset = -(inkTop + inkBottom) / 2f
        layoutKey = key
    }

    // ------------------------------------------------------------------ text

    /** Draws "HH:MM" centered at [cx], baseline [baseline]. Paints are configured by the caller. */
    private fun drawTime(canvas: Canvas, time: String, cx: Float, baseline: Float, paint: Paint) {
        val hh = time.substring(0, 2)
        val mm = time.substring(time.length - 2)
        val sep = sepWidth
        val total = pairWidth * 2f + sep
        var x = cx - total / 2f
        // each pair centered in its slot keeps proportional fonts balanced
        val hw = paint.measureText(hh)
        canvas.drawText(hh, x + (pairWidth - hw) / 2f, baseline, paint)
        x += pairWidth
        if (synthColon) {
            drawSynthColon(canvas, x + sep / 2f, baseline, paint)
        } else {
            val sw = paint.measureText(":")
            canvas.drawText(":", x + (sep - sw) / 2f, baseline, paint)
        }
        x += sep
        val mw = paint.measureText(mm)
        canvas.drawText(mm, x + (pairWidth - mw) / 2f, baseline, paint)
    }

    /** Two round dots matching CaYa Font's rounded marker strokes. */
    private fun drawSynthColon(canvas: Canvas, cx: Float, baseline: Float, paint: Paint) {
        val inkH = inkBottom - inkTop
        val r = inkH * 0.085f
        val top = baseline + inkTop
        val savedStyle = paint.style
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, top + inkH * 0.32f, r, paint)
        canvas.drawCircle(cx, top + inkH * 0.70f, r, paint)
        paint.style = savedStyle
    }

    private fun configureText(color: Int) {
        text.shader = null
        text.color = color
        text.style = Paint.Style.FILL
        text.clearShadowLayer()
        text.textSize = textSize
    }

    // ------------------------------------------------------------------ designs

    fun draw(canvas: Canvas, w: Float, h: Float, time: String, dragging: Boolean) {
        ensureLayout(w, h)
        text.textSize = textSize
        val cx = w / 2f
        val cy = h / 2f
        val baseline = cy + baselineOffset
        when (design) {
            Prefs.DESIGN_NEON_GLOW -> drawNeon(canvas, w, h, cx, baseline, time)
            Prefs.DESIGN_STAGE_PASS -> drawStagePass(canvas, w, h, cx, cy, baseline, time, dragging)
            Prefs.DESIGN_RETRO_LCD -> drawLcd(canvas, w, h, cx, baseline, time)
            Prefs.DESIGN_MINIMAL -> drawMinimal(canvas, cx, baseline, time)
            Prefs.DESIGN_STICKER -> drawSticker(canvas, w, h, cx, cy, baseline, time, dragging)
            else -> drawCapsule(canvas, w, h, cx, baseline, time, dragging)
        }
    }

    private fun drawCapsule(canvas: Canvas, w: Float, h: Float, cx: Float, baseline: Float, time: String, dragging: Boolean) {
        val r = h * 0.40f
        rect.set(w * 0.04f, h * 0.08f, w * 0.96f, h * 0.92f)
        // outer glow
        fill.shader = null
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = dp(1.5f)
        fill.color = acc
        fill.setShadowLayer(dp(6f), 0f, 0f, accGlowSoft)
        canvas.drawRoundRect(rect, r, r, fill)
        fill.clearShadowLayer()
        fill.style = Paint.Style.FILL
        // dark cloth of the outfit
        fill.color = withAlpha(look.ink, if (dragging) 225 else 200)
        canvas.drawRoundRect(rect, r, r, fill)
        if (hero == Hero.KOVARU) {
            // the hem of his coat: a bright band with a thin seam above it
            canvas.save()
            path.reset()
            path.addRoundRect(rect, r, r, Path.Direction.CW)
            canvas.clipPath(path)
            fill.color = acc
            canvas.drawRect(rect.left, rect.bottom - h * 0.105f, rect.right, rect.bottom, fill)
            fill.color = withAlpha(accDot, 150)
            canvas.drawRect(rect.left, rect.bottom - h * 0.150f, rect.right, rect.bottom - h * 0.130f, fill)
            canvas.restore()
        }
        stroke.shader = null
        stroke.strokeWidth = dp(1.4f)
        stroke.color = acc
        canvas.drawRoundRect(rect, r, r, stroke)
        // inner faint highlight line (glass)
        rect2.set(rect.left + dp(2.5f), rect.top + dp(2.5f), rect.right - dp(2.5f), rect.bottom - dp(2.5f))
        stroke.strokeWidth = dp(0.7f)
        stroke.color = Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(rect2, r - dp(2.5f), r - dp(2.5f), stroke)
        if (hero == Hero.TIZEMI) {
            // the clock wears her headphones: a cup at each end
            for (side in 0..1) {
                val ex = if (side == 0) rect.left else rect.right
                val hw = w * 0.034f
                rect2.set(ex - hw, h * 0.27f, ex + hw, h * 0.73f)
                fill.color = accDot
                canvas.drawRoundRect(rect2, hw, hw, fill)
                rect2.inset(dp(0.9f), dp(0.9f))
                fill.color = look.ink
                canvas.drawRoundRect(rect2, hw, hw, fill)
                rect2.inset(hw * 0.38f, h * 0.075f)
                fill.color = acc
                canvas.drawRoundRect(rect2, hw, hw, fill)
            }
        }

        configureText(Color.WHITE)
        text.setShadowLayer(dp(5f), 0f, 0f, accGlowText)
        drawTime(canvas, time, cx, baseline, text)
        text.clearShadowLayer()
        drawTime(canvas, time, cx, baseline, text)
    }

    private fun drawNeon(canvas: Canvas, w: Float, h: Float, cx: Float, baseline: Float, time: String) {
        configureText(accNeonCore)
        // wide outer glow
        text.setShadowLayer(dp(9f), 0f, 0f, accNeonOuter)
        drawTime(canvas, time, cx, baseline, text)
        // tighter glow
        text.setShadowLayer(dp(4f), 0f, 0f, acc)
        drawTime(canvas, time, cx, baseline, text)
        // crisp bright core
        text.clearShadowLayer()
        text.color = mix(acc, Color.WHITE, 0.9f)
        drawTime(canvas, time, cx, baseline, text)
    }

    private fun drawStagePass(canvas: Canvas, w: Float, h: Float, cx: Float, cy: Float, baseline: Float, time: String, dragging: Boolean) {
        val rad = dp(7f)
        rect.set(w * 0.04f, h * 0.10f, w * 0.96f, h * 0.90f)
        fill.style = Paint.Style.FILL
        fill.shader = null
        fill.color = withAlpha(look.ink, if (dragging) 245 else 232)
        canvas.drawRoundRect(rect, rad, rad, fill)
        // border from the accent to the second colour
        stroke.strokeWidth = dp(1.8f)
        stroke.color = acc // opaque: the gradient takes its transparency from here
        stroke.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, acc, accDot, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, rad, rad, stroke)
        stroke.shader = null
        // coloured edge strip and the slot for the lanyard
        rect2.set(rect.left + dp(3f), rect.top + dp(3.5f), rect.left + dp(3f) + w * 0.022f, rect.bottom - dp(3.5f))
        fill.color = acc
        canvas.drawRoundRect(rect2, w * 0.011f, w * 0.011f, fill)
        rect2.set(cx - w * 0.075f, rect.top - h * 0.045f, cx + w * 0.075f, rect.top + h * 0.045f)
        fill.color = accDot
        canvas.drawRoundRect(rect2, h * 0.045f, h * 0.045f, fill)

        configureText(Color.parseColor("#FFF4FBFF"))
        text.setShadowLayer(dp(3f), 0f, 0f, accGlowFaint)
        drawTime(canvas, time, cx, baseline, text)
        text.clearShadowLayer()

        drawBadge(canvas, rect.right - dp(7f), rect.top + dp(1f), dp(4.6f))
    }

    /** Small mark on the pass: equaliser bars for Tizemi, a record for Kovaru. */
    private fun drawBadge(canvas: Canvas, x: Float, y: Float, r: Float) {
        fill.shader = null
        fill.color = accDot
        canvas.drawCircle(x, y, r + dp(0.9f), fill)
        fill.color = look.ink
        canvas.drawCircle(x, y, r, fill)
        fill.color = acc
        if (hero == Hero.KOVARU) {
            canvas.drawCircle(x, y, r * 0.45f, fill)
            fill.color = look.ink
            canvas.drawCircle(x, y, r * 0.13f, fill)
        } else {
            val bar = r * 0.26f
            for (i in -1..1) {
                val half = r * (if (i == 0) 0.62f else if (i < 0) 0.34f else 0.46f)
                canvas.drawRect(x + i * r * 0.42f - bar / 2f, y - half, x + i * r * 0.42f + bar / 2f, y + half, fill)
            }
        }
    }

    private fun drawLcd(canvas: Canvas, w: Float, h: Float, cx: Float, baseline: Float, time: String) {
        val rad = dp(5f)
        // bezel
        rect.set(w * 0.02f, h * 0.04f, w * 0.98f, h * 0.96f)
        fill.style = Paint.Style.FILL
        fill.shader = null
        fill.color = look.ink
        canvas.drawRoundRect(rect, rad + dp(2f), rad + dp(2f), fill)
        stroke.shader = null
        stroke.strokeWidth = dp(1f)
        stroke.color = mix(look.ink, Color.WHITE, 0.35f)
        canvas.drawRoundRect(rect, rad + dp(2f), rad + dp(2f), stroke)
        // LCD glass
        rect2.set(w * 0.07f, h * 0.14f, w * 0.93f, h * 0.86f)
        val glass = Color.rgb(198, 200, 176)
        val lcdTop = mix(glass, acc, 0.42f)
        val lcdBottom = mix(Color.rgb(166, 170, 146), acc, 0.42f)
        fill.shader = LinearGradient(0f, rect2.top, 0f, rect2.bottom, lcdTop, lcdBottom, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect2, rad, rad, fill)
        fill.shader = null
        stroke.color = mix(look.ink, acc, 0.35f)
        canvas.drawRoundRect(rect2, rad, rad, stroke)
        // accent highlight line along the top of the glass
        stroke.color = withAlpha(acc, 0xB0)
        stroke.strokeWidth = dp(1.2f)
        canvas.drawLine(rect2.left + rad, rect2.top + dp(1.5f), rect2.right - rad, rect2.top + dp(1.5f), stroke)
        stroke.strokeWidth = dp(1f)

        // ghost segments
        configureText(withAlpha(look.ink, 34))
        drawTime(canvas, "88:88", cx, baseline, text)
        // live digits
        configureText(mix(look.ink, Color.BLACK, 0.35f))
        drawTime(canvas, time, cx, baseline, text)
    }

    private fun drawMinimal(canvas: Canvas, cx: Float, baseline: Float, time: String) {
        // soft accent glow behind the digits
        configureText(acc)
        text.setShadowLayer(dp(6f), 0f, 0f, withAlpha(acc, 0xCC))
        drawTime(canvas, time, cx, baseline, text)
        configureText(Color.WHITE)
        text.setShadowLayer(dp(3f), 0f, dp(1.2f), Color.argb(220, 0, 0, 0))
        drawTime(canvas, time, cx, baseline, text)
        drawTime(canvas, time, cx, baseline, text)
        text.clearShadowLayer()
    }

    private fun drawSticker(canvas: Canvas, w: Float, h: Float, cx: Float, cy: Float, baseline: Float, time: String, dragging: Boolean) {
        val outer = h * 0.46f
        // soft shadow under the sticker
        rect.set(w * 0.03f, h * 0.08f, w * 0.97f, h * 0.96f)
        fill.style = Paint.Style.FILL
        fill.shader = null
        fill.color = Color.argb(70, 0, 0, 0)
        canvas.drawRoundRect(rect, outer, outer, fill)
        // pastel sticker body
        rect.set(w * 0.03f, h * 0.04f, w * 0.97f, h * 0.92f)
        val body = mix(Color.rgb(250, 244, 236), acc, 0.30f)
        fill.color = Color.argb(if (dragging) 250 else 235, Color.red(body), Color.green(body), Color.blue(body))
        canvas.drawRoundRect(rect, outer, outer, fill)
        stroke.shader = null
        stroke.strokeWidth = dp(2f)
        stroke.color = Color.parseColor("#FFFFFFFF")
        canvas.drawRoundRect(rect, outer, outer, stroke)
        // inner border
        rect2.set(rect.left + dp(3.2f), rect.top + dp(3.2f), rect.right - dp(3.2f), rect.bottom - dp(3.2f))
        stroke.strokeWidth = dp(1.3f)
        stroke.color = mix(acc, Color.WHITE, 0.15f)
        canvas.drawRoundRect(rect2, outer - dp(3.2f), outer - dp(3.2f), stroke)

        // sparkles
        fill.color = Color.parseColor("#FFFFFFFF")
        drawSparkle(canvas, rect.left + h * 0.24f, cy - h * 0.20f, dp(3.2f))
        fill.color = acc
        drawSparkle(canvas, rect.right - h * 0.24f, cy + h * 0.18f, dp(2.8f))
        fill.color = mix(look.third, acc, 0.35f)
        canvas.drawCircle(rect.right - h * 0.30f, cy - h * 0.24f, dp(1.3f), fill)
        canvas.drawCircle(rect.left + h * 0.30f, cy + h * 0.24f, dp(1.3f), fill)

        configureText(mix(acc, look.ink, 0.78f))
        drawTime(canvas, time, cx, baseline + dp(-1f), text)
    }

    private fun drawSparkle(canvas: Canvas, x: Float, y: Float, s: Float) {
        path.reset()
        path.moveTo(x, y - s)
        path.quadTo(x, y, x + s, y)
        path.quadTo(x, y, x, y + s)
        path.quadTo(x, y, x - s, y)
        path.quadTo(x, y, x, y - s)
        path.close()
        canvas.drawPath(path, fill)
    }

    companion object {
        /** The colour a clock accent stands for; "auto" is the accent of the outfit that is on. */
        fun accentColor(accent: String, look: Palette): Int = when (accent) {
            Prefs.ACCENT_RED -> 0xFFFF4D5E.toInt()
            Prefs.ACCENT_GOLD -> 0xFFFFD166.toInt()
            Prefs.ACCENT_VIOLET -> 0xFFB388FF.toInt()
            Prefs.ACCENT_ICE -> 0xFFE4F4FF.toInt()
            Prefs.ACCENT_PINK -> 0xFFFF7FC0.toInt()
            else -> look.accent
        }
    }
}
