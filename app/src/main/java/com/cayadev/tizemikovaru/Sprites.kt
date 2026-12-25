package com.cayadev.tizemikovaru

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.graphics.RectF
import android.util.Log
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The drawings of one character in one outfit. The small set (384 px) is always there; a character that is
 * shown larger also gets the large drawings (1280 px), scaled to just the size that is on screen and without
 * the empty border, so they stay sharp and do not waste memory.
 */
class Sprites(val hero: Hero, val outfit: String) {
    val small = HashMap<Pose, Bitmap>()
    /** Large drawings, cut to [Look.box]. Filled in the background; missing ones fall back to [small]. */
    @Volatile var large: Map<Pose, Bitmap> = emptyMap()
        private set
    /** Side of the whole square drawing the large ones were made for, 0 = none. */
    var largeSide = 0; private set

    fun loadSmall(context: Context, side: Int) {
        for (pose in Look.POSES.keys) {
            val id = context.resources.getIdentifier(Look.drawableName(hero, outfit, pose), "drawable", context.packageName)
            if (id == 0) { Log.w(TAG, "drawing missing: $hero $outfit $pose"); continue }
            val full = BitmapFactory.decodeResource(context.resources, id, BitmapFactory.Options().apply { inScaled = false }) ?: continue
            small[pose] = if (side >= full.width) full
            else Bitmap.createScaledBitmap(full, side, side, true).also { if (it !== full) full.recycle() }
        }
    }

    /** Decodes the large drawings for a square of [side] px. Slow: call it from a background thread. */
    fun decodeLarge(context: Context, side: Int, cancelled: () -> Boolean): Map<Pose, Bitmap>? {
        val map = HashMap<Pose, Bitmap>()
        for (pose in Look.POSES.keys) {
            if (cancelled()) return null
            try {
                val source = ImageDecoder.createSource(context.assets, "$FOLDER/" + Look.drawableName(hero, outfit, pose) + ".webp")
                map[pose] = ImageDecoder.decodeBitmap(source) { d, _, _ ->
                    d.setTargetSize(side, side)
                    d.crop = crop(Look.box(hero, pose), side)
                }
            } catch (e: Exception) {
                Log.w(TAG, "large drawing missing: $hero $outfit $pose", e)
            } catch (e: OutOfMemoryError) {
                Log.w(TAG, "no memory for the large drawings")
                return null
            }
        }
        return map
    }

    fun useLarge(map: Map<Pose, Bitmap>, side: Int) { large = map; largeSide = side }
    fun dropLarge() { large = emptyMap(); largeSide = 0 }

    companion object {
        private const val TAG = "TizemiKovaru"
        const val FOLDER = "buyuk"
        const val SMALL_SIDE = 384
        const val LARGE_SIDE = 1280

        private fun crop(b: Box, side: Int) = Rect(
            ((b.l + 0.5f) * side).toInt().coerceIn(0, side - 1), ((b.t + 0.5f) * side).toInt().coerceIn(0, side - 1),
            ceil((b.r + 0.5f) * side).toInt().coerceIn(1, side), ceil((b.b + 0.5f) * side).toInt().coerceIn(1, side)
        )

        /** Where a large drawing goes when the whole square is [size] px and centred on 0,0. */
        fun place(b: Box, side: Int, size: Float, out: RectF) {
            val c = crop(b, side)
            val k = size / side
            out.set(c.left * k - size / 2f, c.top * k - size / 2f, c.right * k - size / 2f, c.bottom * k - size / 2f)
        }

        /**
         * The square to decode for characters shown at [shown] px, or 0 when the small drawings are enough.
         * In steps, so that a little move of the slider does not decode everything again. [duo] keeps two sets
         * in memory (about 30 MB each at the limit), a device with little memory a smaller one.
         */
        fun largeSide(shown: Float, duo: Boolean, littleMemory: Boolean): Int {
            if (shown <= SMALL_SIDE * 1.12f) return 0
            val limit = if (littleMemory) 640 else if (duo) 960 else LARGE_SIDE
            return (ceil(shown / 128f) * 128f).roundToInt().coerceAtMost(limit)
        }
    }
}
