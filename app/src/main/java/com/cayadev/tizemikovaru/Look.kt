package com.cayadev.tizemikovaru

/**
 * Everything that makes the characters themselves: names, drawings, colours, temper and the place
 * where hats and headphones sit. The drawings are © 2026 Çağan Turgut, CC BY 4.0 (see README).
 */
enum class Hero(val id: String, val shownName: String) {
    TIZEMI("tizemi", "Tizemi"),
    KOVARU("kovaru", "Kovaru");

    val other: Hero get() = if (this == TIZEMI) KOVARU else TIZEMI

    /** Tizemi is quick and lively, Kovaru calm: walking speed and how often tricks happen. */
    val pace: Float get() = if (this == TIZEMI) 1.12f else 0.92f
    val trickChance: Float get() = if (this == TIZEMI) 0.17f else 0.09f

    companion object {
        fun of(id: String?): Hero = values().firstOrNull { it.id == id } ?: TIZEMI
    }
}

/** Colours taken from the outfits of the two models. [ink] is the darkest cloth, [light] and [second] go with [accent]. */
class Palette(val accent: Int, val light: Int, val second: Int, val third: Int, val ink: Int) {
    val glows = intArrayOf(accent, second, third)
}

/** Where the top of the head is in a drawing: offset from the middle in sprite sizes, and its tilt in degrees. */
class Head(val x: Float, val y: Float, val tilt: Float)

/** Left, top, right and bottom of the figure in its square drawing, in sprite sizes from the middle. */
class Box(val l: Float, val t: Float, val r: Float, val b: Float)

object Look {
    const val STAGE = "sahne"
    const val MIDNIGHT = "gece"
    const val DAYLIGHT = "gunduz"
    const val NEON = "neon"
    const val GOLD = "altin"
    val OUTFITS = listOf(STAGE, MIDNIGHT, DAYLIGHT, NEON, GOLD)

    val POSES = mapOf(
        Pose.IDLE to "idle", Pose.WAVE to "wave", Pose.WALK1 to "walk1", Pose.WALK2 to "walk2", Pose.GRAB to "grab",
        Pose.HELD to "held", Pose.FLUNG to "flung", Pose.POKE to "poke", Pose.HAPPY to "happy",
        Pose.PUSH to "push", Pose.SIT to "sit", Pose.BONK to "bonk", Pose.SLEEP to "sleep",
        Pose.BLINK to "blink", Pose.DANCE1 to "dance1", Pose.DANCE2 to "dance2"
    )

    fun outfitOrDefault(outfit: String?): String = if (outfit in OUTFITS) outfit!! else STAGE

    /** Drawings are <hero>_<outfit>_<pose>, 384 x 384 px, standing feet on the same line. */
    fun drawableName(hero: Hero, outfit: String, pose: Pose): String =
        hero.id + "_" + outfitOrDefault(outfit) + "_" + POSES.getValue(pose)

    private fun p(accent: Long, light: Long, second: Long, third: Long, ink: Long) =
        Palette(accent.toInt(), light.toInt(), second.toInt(), third.toInt(), ink.toInt())

    private val tizemi = mapOf(
        STAGE to p(0xFFF23A52, 0xFFFF9A9A, 0xFFF6F1EC, 0xFFB3A1D0, 0xFF1D1B22),
        MIDNIGHT to p(0xFF9B7BFF, 0xFFD0C2FF, 0xFFDFE2F2, 0xFF7D5FE6, 0xFF171A33),
        DAYLIGHT to p(0xFFFF8A5C, 0xFFFFC56B, 0xFFFFFAF0, 0xFF8FD6F0, 0xFF26394F),
        NEON to p(0xFFC8F53A, 0xFFE3FF7A, 0xFF9CC4AA, 0xFFC0F032, 0xFF101216),
        GOLD to p(0xFFE9B23C, 0xFFFFDF8F, 0xFFFFF8EA, 0xFFE8A08A, 0xFF3A1420)
    )
    private val kovaru = mapOf(
        STAGE to p(0xFFF2A516, 0xFFFFC64A, 0xFFEFE9DE, 0xFFD3D6DD, 0xFF23252D),
        MIDNIGHT to p(0xFF5FD0FF, 0xFFBFEAFF, 0xFFCFD6FF, 0xFF8FA5E6, 0xFF1A2140),
        DAYLIGHT to p(0xFFE97B50, 0xFFFFB45E, 0xFFFFF6E4, 0xFFC8D67A, 0xFF2C2A20),
        NEON to p(0xFFFF5FB0, 0xFFFFB0DA, 0xFFDFE6EA, 0xFFFF86C6, 0xFF0F1115),
        GOLD to p(0xFFE0AC3E, 0xFFFFDF8F, 0xFFFFF7E6, 0xFF6FBFA6, 0xFF102E2A)
    )

    fun palette(hero: Hero, outfit: String): Palette =
        (if (hero == Hero.TIZEMI) tizemi else kovaru).getValue(outfitOrDefault(outfit))

    private val heads = mapOf(
        Hero.TIZEMI to mapOf(
            Pose.IDLE to Head(0.029f, -0.441f, 4.8f),
            Pose.WALK1 to Head(-0.004f, -0.427f, -1.2f),
            Pose.WALK2 to Head(0.029f, -0.413f, 3.4f),
            Pose.WAVE to Head(0.020f, -0.440f, 4.2f),
            Pose.HAPPY to Head(-0.059f, -0.426f, -8.1f),
            Pose.SIT to Head(0.008f, -0.378f, 4.1f),
            Pose.SLEEP to Head(-0.096f, -0.328f, -12.3f),
            Pose.HELD to Head(-0.025f, -0.458f, -4.0f),
            Pose.GRAB to Head(0.058f, -0.425f, 2.9f),
            Pose.PUSH to Head(0.071f, -0.409f, 3.9f),
            Pose.POKE to Head(-0.027f, -0.441f, -4.0f),
            Pose.BONK to Head(-0.163f, -0.406f, -22.2f),
            Pose.FLUNG to Head(-0.261f, -0.291f, -38.0f),
            Pose.BLINK to Head(0.029f, -0.441f, 4.8f),
            Pose.DANCE1 to Head(-0.012f, -0.431f, -4.0f),
            Pose.DANCE2 to Head(0.012f, -0.431f, 4.0f)
        ),
        Hero.KOVARU to mapOf(
            Pose.IDLE to Head(0.028f, -0.410f, 4.8f),
            Pose.WALK1 to Head(-0.004f, -0.401f, -1.2f),
            Pose.WALK2 to Head(0.028f, -0.390f, 3.4f),
            Pose.WAVE to Head(0.019f, -0.409f, 4.2f),
            Pose.HAPPY to Head(-0.058f, -0.396f, -8.1f),
            Pose.SIT to Head(0.008f, -0.374f, 4.1f),
            Pose.SLEEP to Head(-0.055f, -0.322f, -15.4f),
            Pose.HELD to Head(-0.025f, -0.425f, -4.0f),
            Pose.GRAB to Head(0.057f, -0.398f, 2.9f),
            Pose.PUSH to Head(0.069f, -0.386f, 3.9f),
            Pose.POKE to Head(-0.027f, -0.410f, -4.0f),
            Pose.BONK to Head(-0.160f, -0.377f, -22.2f),
            Pose.FLUNG to Head(-0.243f, -0.284f, -37.9f),
            Pose.BLINK to Head(0.028f, -0.410f, 4.8f),
            Pose.DANCE1 to Head(-0.011f, -0.401f, -4.0f),
            Pose.DANCE2 to Head(0.011f, -0.401f, 4.0f)
        )
    )

    fun head(hero: Hero, pose: Pose): Head = heads.getValue(hero).getValue(pose)

    /** The part of the square drawing that the figure really fills, over all outfits. */
    private val boxes = mapOf(
        Hero.TIZEMI to mapOf(
            Pose.IDLE to Box(-0.203f, -0.453f, 0.219f, 0.477f),
            Pose.WALK1 to Box(-0.201f, -0.430f, 0.193f, 0.487f),
            Pose.WALK2 to Box(-0.187f, -0.421f, 0.252f, 0.491f),
            Pose.WAVE to Box(-0.208f, -0.451f, 0.263f, 0.477f),
            Pose.HAPPY to Box(-0.263f, -0.445f, 0.229f, 0.495f),
            Pose.SIT to Box(-0.219f, -0.389f, 0.195f, 0.453f),
            Pose.SLEEP to Box(-0.249f, -0.345f, 0.249f, 0.345f),
            Pose.HELD to Box(-0.260f, -0.466f, 0.260f, 0.469f),
            Pose.GRAB to Box(-0.159f, -0.430f, 0.323f, 0.484f),
            Pose.PUSH to Box(-0.159f, -0.414f, 0.302f, 0.479f),
            Pose.POKE to Box(-0.214f, -0.451f, 0.201f, 0.477f),
            Pose.BONK to Box(-0.305f, -0.461f, 0.237f, 0.479f),
            Pose.FLUNG to Box(-0.362f, -0.367f, 0.362f, 0.370f),
            Pose.BLINK to Box(-0.203f, -0.453f, 0.219f, 0.477f),
            Pose.DANCE1 to Box(-0.198f, -0.438f, 0.229f, 0.487f),
            Pose.DANCE2 to Box(-0.229f, -0.438f, 0.208f, 0.487f)
        ),
        Hero.KOVARU to mapOf(
            Pose.IDLE to Box(-0.201f, -0.461f, 0.214f, 0.474f),
            Pose.WALK1 to Box(-0.211f, -0.445f, 0.190f, 0.487f),
            Pose.WALK2 to Box(-0.198f, -0.439f, 0.271f, 0.490f),
            Pose.WAVE to Box(-0.206f, -0.461f, 0.307f, 0.474f),
            Pose.HAPPY to Box(-0.302f, -0.445f, 0.271f, 0.495f),
            Pose.SIT to Box(-0.205f, -0.424f, 0.193f, 0.453f),
            Pose.SLEEP to Box(-0.221f, -0.365f, 0.224f, 0.365f),
            Pose.HELD to Box(-0.305f, -0.474f, 0.305f, 0.477f),
            Pose.GRAB to Box(-0.159f, -0.445f, 0.344f, 0.484f),
            Pose.PUSH to Box(-0.154f, -0.432f, 0.328f, 0.482f),
            Pose.POKE to Box(-0.206f, -0.456f, 0.190f, 0.474f),
            Pose.BONK to Box(-0.286f, -0.438f, 0.258f, 0.474f),
            Pose.FLUNG to Box(-0.346f, -0.370f, 0.346f, 0.372f),
            Pose.BLINK to Box(-0.201f, -0.461f, 0.214f, 0.474f),
            Pose.DANCE1 to Box(-0.182f, -0.448f, 0.271f, 0.492f),
            Pose.DANCE2 to Box(-0.271f, -0.453f, 0.193f, 0.492f)
        )
    )

    fun box(hero: Hero, pose: Pose): Box = boxes.getValue(hero).getValue(pose)
}
