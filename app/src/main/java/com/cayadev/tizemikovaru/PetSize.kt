package com.cayadev.tizemikovaru

import kotlin.math.min

/**
 * How big the characters are. A size is a share of the short side of the screen: either one of the named
 * sizes or the percentage of the slider, which wins once it was used. No Android classes, so it is unit tested.
 */
object PetSize {
    /** The slider: a phone has room for characters that are taller than the screen is wide. */
    fun minPercent() = 20
    fun maxPercent(phone: Boolean, duo: Boolean) = when {
        phone -> if (duo) 100 else 150
        else -> if (duo) 55 else 75
    }

    /** What a phone starts with while nothing was chosen yet; watches start with the medium size. */
    const val PHONE_DEFAULT_PERCENT = 55

    private fun named(size: String?, phone: Boolean) = when (size) {
        Prefs.SIZE_SMALL -> 0.255f
        Prefs.SIZE_LARGE -> 0.40f
        Prefs.SIZE_GIANT -> 0.50f
        Prefs.SIZE_HUGE -> if (phone) 0.85f else 0.62f
        else -> 0.33f
    }

    /** The named sizes keep a sensible size in dp on small phones and on tablets. */
    private fun dpRange(size: String?): ClosedFloatingPointRange<Float>? = when (size) {
        Prefs.SIZE_SMALL -> 69f..120f
        Prefs.SIZE_LARGE -> 106f..184f
        Prefs.SIZE_GIANT -> 132f..236f
        Prefs.SIZE_HUGE -> null
        else -> 88f..152f
    }

    /**
     * Size of a character in px. [size] is null while nothing was chosen, [percent] is 0 while the slider was
     * never used. [game]: the mini games need room to move, so nobody is bigger than about half the screen there.
     */
    fun px(
        size: String?, percent: Int, phone: Boolean, round: Boolean, duo: Boolean, game: Boolean,
        screenW: Float, usableH: Float, density: Float
    ): Float {
        val short = min(screenW, usableH)
        val slider = if (percent > 0) percent else if (size == null && phone) PHONE_DEFAULT_PERCENT else 0
        var s: Float
        if (slider > 0) {
            s = short * slider.coerceIn(minPercent(), maxPercent(phone, duo)) / 100f
        } else {
            s = short * named(size, phone)
            if (duo) s = min(s, short * maxPercent(phone, true) / 100f)
            if (!round) dpRange(size)?.let { s = s.coerceIn(it.start * density, it.endInclusive * density) }
        }
        if (game) s = min(s, short * (if (phone) 0.50f else 0.40f))
        // the whole figure has to fit between the status bar and the navigation bar, also in landscape
        return min(s, usableH * 0.98f)
    }

    /** The percentage that stands for the current choice, for the slider. */
    fun percent(px: Float, screenW: Float, usableH: Float): Int =
        Math.round(px / min(screenW, usableH) * 100f)
}
