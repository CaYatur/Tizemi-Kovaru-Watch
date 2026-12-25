package com.cayadev.tizemikovaru

import com.cayadev.tizemikovaru.Stance.Companion.CHEST
import com.cayadev.tizemikovaru.Stance.Companion.HAND_L
import com.cayadev.tizemikovaru.Stance.Companion.HAND_R
import com.cayadev.tizemikovaru.Stance.Companion.HEAD
import com.cayadev.tizemikovaru.Stance.Companion.HIPS
import com.cayadev.tizemikovaru.Stance.Companion.LOWER_ARM_L
import com.cayadev.tizemikovaru.Stance.Companion.LOWER_ARM_R
import com.cayadev.tizemikovaru.Stance.Companion.NECK
import com.cayadev.tizemikovaru.Stance.Companion.SHOULDER_L
import com.cayadev.tizemikovaru.Stance.Companion.SHOULDER_R
import com.cayadev.tizemikovaru.Stance.Companion.SPINE
import com.cayadev.tizemikovaru.Stance.Companion.UPPER_ARM_L
import com.cayadev.tizemikovaru.Stance.Companion.UPPER_ARM_R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * How the 3D bodies move: the stance behind each of the 16 drawings, a walk that swings between two of them,
 * and the idling and dancing of the author's own models. All in the notation of [Stance].
 */
object Moves3D {
    val stances: Map<Pose, Stance> = HashMap<Pose, Stance>().apply {
        put(Pose.IDLE, Stance().bone(HIPS, 0f, 4f, 0f).bone(CHEST, -3f, -3f, 0f).bone(HEAD, 2f, 3f, -5f)
            .bone(UPPER_ARM_L, 2f, 0f, -10f).bone(UPPER_ARM_R, 2f, 0f, 10f).bone(LOWER_ARM_L, -14f, 0f, 6f).bone(LOWER_ARM_R, -14f, 0f, -6f)
            .footL(0.035f, 0f, 0.01f, 4f).footR(-0.035f, 0f, 0f, -12f).fists(0.35f, 0.35f))
        put(Pose.BLINK, get(Pose.IDLE)!!)
        put(Pose.WAVE, Stance().bone(HIPS, 0f, 4f, -4f).bone(SPINE, 0f, 0f, 5f).bone(CHEST, -4f, 0f, 3f).bone(HEAD, 0f, 4f, -9f)
            .bone(UPPER_ARM_L, -14f, 0f, 62f).bone(LOWER_ARM_L, -8f, 0f, 40f).bone(HAND_L, 0f, 0f, -6f)
            .bone(UPPER_ARM_R, 6f, 0f, 6f).bone(LOWER_ARM_R, -20f, 0f, -8f)
            .footL(0.045f, 0f, 0.01f, 6f).footR(-0.035f, 0f, 0f, -12f).fists(0.02f, 0.35f))
        put(Pose.WALK1, Stance().bone(HIPS, 3f, -8f, 0f).bone(SPINE, 2f, 5f, 0f).bone(CHEST, 0f, 8f, 0f).bone(HEAD, -3f, 2f, 2f)
            .bone(UPPER_ARM_L, 30f, 0f, -12f).bone(LOWER_ARM_L, -26f, 0f, 0f).bone(UPPER_ARM_R, -34f, 0f, 12f).bone(LOWER_ARM_R, -40f, 0f, 0f)
            .footL(0f, 0.02f, 0.30f, 2f, -16f).footR(0f, 0.10f, -0.28f, -2f, 36f).fists(0.5f, 0.5f))
        put(Pose.WALK2, Stance().bone(HIPS, 3f, 8f, 0f).bone(SPINE, 2f, -5f, 0f).bone(CHEST, 0f, -8f, 0f).bone(HEAD, -3f, 2f, -2f)
            .bone(UPPER_ARM_L, -34f, 0f, -12f).bone(LOWER_ARM_L, -40f, 0f, 0f).bone(UPPER_ARM_R, 30f, 0f, 12f).bone(LOWER_ARM_R, -26f, 0f, 0f)
            .footL(0f, 0.10f, -0.28f, 2f, 36f).footR(0f, 0.02f, 0.30f, -2f, -16f).fists(0.5f, 0.5f))
        put(Pose.HAPPY, Stance().hip(0f, 0.16f, 0f).bone(HIPS, 0f, 0f, 3f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -6f, 0f, 5f)
            .bone(UPPER_ARM_L, -12f, 0f, 72f).bone(LOWER_ARM_L, -6f, 0f, 30f).bone(UPPER_ARM_R, -12f, 0f, -72f).bone(LOWER_ARM_R, -6f, 0f, -30f)
            .footL(0.09f, 0.20f, -0.10f, 6f, 22f).footR(-0.05f, 0.12f, 0f, -14f, 20f).fists(0.95f, 0.95f))
        put(Pose.SIT, Stance().hip(0f, -0.40f, -0.05f).bone(HIPS, -4f, 0f, 0f).bone(SPINE, 4f, 0f, 0f).bone(CHEST, -2f, 0f, 0f).bone(HEAD, 2f, 4f, -5f)
            .bone(UPPER_ARM_L, 10f, 0f, 2f).bone(LOWER_ARM_L, -10f, 0f, -6f).bone(UPPER_ARM_R, 10f, 0f, -2f).bone(LOWER_ARM_R, -10f, 0f, 6f)
            .footL(-0.02f, 0.02f, 0.42f, 6f, 8f).footR(0.02f, 0f, 0.40f, -6f, 8f).fists(0.15f, 0.15f))
        put(Pose.SLEEP, Stance().hip(0f, -0.74f, -0.05f).bone(HIPS, -10f, 0f, 0f).bone(SPINE, 12f, 0f, 0f).bone(CHEST, 6f, 0f, 0f)
            .bone(NECK, -8f, 0f, 0f).bone(HEAD, -4f, 8f, 16f).bone(UPPER_ARM_L, 0f, -66f, 16f).bone(LOWER_ARM_L, 0f, -40f, 0f)
            .bone(UPPER_ARM_R, 0f, 66f, -16f).bone(LOWER_ARM_R, 0f, 40f, 0f)
            .footL(-0.02f, 0f, 0.44f, 4f).footR(0.02f, 0f, 0.40f, -4f).fists(0.4f, 0.4f))
        put(Pose.HELD, Stance().bone(HIPS, 6f, 0f, 0f).bone(SPINE, -2f, 0f, 0f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -4f, 0f, 4f)
            .bone(UPPER_ARM_L, -10f, 0f, 80f).bone(LOWER_ARM_L, -6f, 0f, 22f).bone(UPPER_ARM_R, -10f, 0f, -80f).bone(LOWER_ARM_R, -6f, 0f, -22f)
            .footL(0.06f, 0.20f, 0.16f, 12f, 30f).footR(-0.05f, 0.05f, 0.02f, -14f, 40f).fists(0.05f, 0.05f))
        put(Pose.GRAB, Stance().hip(0f, -0.04f, 0.05f).bone(HIPS, 10f, 0f, 0f).bone(SPINE, 6f, 0f, 0f).bone(CHEST, 2f, 0f, 0f)
            .bone(NECK, -6f, 0f, 0f).bone(HEAD, -8f, -6f, 0f).bone(UPPER_ARM_L, 0f, -50f, 48f).bone(LOWER_ARM_L, 0f, -10f, 4f)
            .bone(UPPER_ARM_R, 0f, 100f, -34f).bone(LOWER_ARM_R, 0f, 4f, 0f)
            .footL(0.04f, 0f, 0.24f, 6f).footR(-0.03f, 0.05f, -0.28f, -8f, 26f).fists(0.12f, 0.12f))
        put(Pose.PUSH, Stance().hip(0f, -0.07f, 0.04f).bone(HIPS, 14f, 0f, 0f).bone(SPINE, 6f, 0f, 0f).bone(CHEST, 2f, 0f, 0f)
            .bone(NECK, -6f, 0f, 0f).bone(HEAD, -10f, -4f, 0f).bone(UPPER_ARM_L, 0f, -58f, 48f).bone(LOWER_ARM_L, 0f, -4f, 10f).bone(HAND_L, 0f, -4f, 64f)
            .bone(UPPER_ARM_R, 0f, 104f, -46f).bone(LOWER_ARM_R, 0f, 4f, -8f).bone(HAND_R, 0f, 4f, -64f)
            .footL(0.03f, 0f, 0.18f, 6f).footR(-0.03f, 0.06f, -0.40f, -8f, 32f).fists(0.02f, 0.02f))
        put(Pose.POKE, Stance().bone(HIPS, 0f, 0f, 2f).bone(SPINE, 0f, 0f, -2f).bone(CHEST, 2f, 0f, 0f).bone(HEAD, 6f, 0f, 5f)
            .bone(SHOULDER_L, 0f, 0f, 5f).bone(SHOULDER_R, 0f, 0f, -5f).bone(UPPER_ARM_L, 10f, 0f, 16f).bone(LOWER_ARM_L, 0f, 0f, -88f)
            .bone(UPPER_ARM_R, 10f, 0f, -16f).bone(LOWER_ARM_R, 0f, 0f, 88f)
            .footL(0.07f, 0f, 0.01f, 12f).footR(-0.07f, 0f, 0f, -12f).fists(0.95f, 0.95f))
        put(Pose.BONK, Stance().hip(0f, -0.02f, 0f).bone(HIPS, 0f, 0f, 4f).bone(SPINE, 2f, 0f, 3f).bone(CHEST, 2f, 0f, 3f).bone(HEAD, 6f, 0f, 12f)
            .bone(UPPER_ARM_R, 0f, 34f, -84f).bone(LOWER_ARM_R, 0f, 20f, -64f).bone(UPPER_ARM_L, 4f, 0f, 4f).bone(LOWER_ARM_L, -30f, 0f, 4f)
            .footL(0.07f, 0f, -0.02f, 14f).footR(-0.03f, 0f, 0.04f, 14f).fists(0.3f, 0.2f))
        put(Pose.FLUNG, Stance().bone(HIPS, -8f, 0f, 0f).bone(SPINE, -4f, 0f, 0f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -6f, 0f, -6f)
            .bone(UPPER_ARM_L, 0f, -20f, 70f).bone(LOWER_ARM_L, 0f, -14f, 14f).bone(UPPER_ARM_R, 0f, 20f, -66f).bone(LOWER_ARM_R, 0f, 14f, -10f)
            .footL(0.10f, 0.34f, 0.38f, 14f, -20f).footR(-0.06f, 0.18f, 0.30f, -10f, -14f).fists(0.05f, 0.05f))
        put(Pose.DANCE1, Stance().hip(0.02f, -0.02f, 0f).bone(HIPS, 0f, 6f, 6f).bone(SPINE, 0f, -3f, -6f).bone(CHEST, -4f, -3f, -4f).bone(HEAD, 0f, 0f, 8f)
            .bone(UPPER_ARM_L, -10f, 0f, 82f).bone(LOWER_ARM_L, -6f, 0f, 40f).bone(UPPER_ARM_R, 10f, 0f, -16f).bone(LOWER_ARM_R, 0f, 0f, 88f)
            .footL(0.10f, 0f, 0.02f, 16f).footR(-0.04f, 0.05f, 0f, -16f, 26f).fists(0.95f, 0.9f))
        put(Pose.DANCE2, Stance().hip(-0.02f, -0.02f, 0f).bone(HIPS, 0f, -6f, -6f).bone(SPINE, 0f, 3f, 6f).bone(CHEST, -4f, 3f, 4f).bone(HEAD, 0f, 0f, -8f)
            .bone(UPPER_ARM_R, -10f, 0f, -82f).bone(LOWER_ARM_R, -6f, 0f, -40f).bone(UPPER_ARM_L, 10f, 0f, 16f).bone(LOWER_ARM_L, 0f, 0f, -88f)
            .footL(0.04f, 0.05f, 0f, 16f, 26f).footR(-0.10f, 0f, 0.02f, -16f).fists(0.9f, 0.95f))
    }

    /** Eyes and mouth of each pose: cells of the face pictures. */
    enum class Eyes { OPEN, HALF, CLOSED, HAPPY, WINK, WIDE, FOCUS, SOFT }
    enum class Mouth { SMILE, A, I, U, E, O, GRIN, REST }
    fun eyes(p: Pose) = when (p) {
        Pose.WAVE, Pose.DANCE1 -> Eyes.HAPPY
        Pose.HAPPY -> Eyes.WINK
        Pose.SIT -> Eyes.SOFT
        Pose.SLEEP, Pose.BONK, Pose.BLINK -> Eyes.CLOSED
        Pose.HELD, Pose.FLUNG -> Eyes.WIDE
        Pose.GRAB, Pose.PUSH, Pose.POKE -> Eyes.FOCUS
        else -> Eyes.OPEN
    }
    fun mouth(p: Pose) = when (p) {
        Pose.WAVE, Pose.HELD, Pose.DANCE2 -> Mouth.A
        Pose.HAPPY, Pose.GRAB, Pose.DANCE1 -> Mouth.GRIN
        Pose.SLEEP -> Mouth.REST
        Pose.PUSH -> Mouth.E
        Pose.POKE, Pose.BONK, Pose.FLUNG -> Mouth.O
        else -> Mouth.SMILE
    }

    private const val PI = Math.PI.toFloat()
    private fun pulse(b: Float) = Math.pow(0.5 + 0.5 * cos(2f * PI * b), 1.6).toFloat()

    /** [phase] in radians, one full turn = two steps. The foot that comes forward is lifted. */
    fun walk(phase: Float, out: Stance) {
        out.set(stances.getValue(Pose.WALK1))
        out.mix(stances.getValue(Pose.WALK2), 0.5f - 0.5f * cos(phase))
        val swing = sin(phase)
        // from WALK2 (left foot behind) to WALK1 the left foot swings, and the other way round
        out.v[if (swing < 0f) Stance.FOOT_L + 1 else Stance.FOOT_R + 1] += 0.07f * abs(swing)
        out.v[Stance.HIP + 1] += 0.012f * abs(swing)
    }

    /** Breathing and shifting the weight, on top of the standing pose. */
    fun idle(hero: Hero, t: Float, out: Stance) {
        val tizemi = hero == Hero.TIZEMI
        val s = sin(t * (if (tizemi) 0.7f else 0.6f)); val br = sin(t * (if (tizemi) 1.9f else 1.7f))
        val hips = if (tizemi) 2.2f else 1.2f
        out.v[Stance.HIP] += (if (tizemi) 0.016f else 0.012f) * s
        out.add(HIPS, 0f, 3f * s, hips * s).add(SPINE, br * 0.8f, -2f * s, -1.2f * hips * s).add(CHEST, -br, -1.5f * s, -0.5f * hips * s)
            .add(NECK, 0f, 2f * s, s).add(HEAD, sin(t * 0.8f) * 1.8f, 6f * sin(t * 0.42f), -1.5f * s)
            .add(SHOULDER_L, 0f, 0f, br).add(SHOULDER_R, 0f, 0f, -br).add(UPPER_ARM_L, 0f, 0f, br).add(UPPER_ARM_R, 0f, 0f, -br)
    }

    /** Four bars: side steps, hands in the air, singing along. [b] counts beats. */
    fun dance(hero: Hero, b: Float, out: Stance) {
        val bar = b.mod(24f)
        when {
            bar < 12f -> step(hero, b, out)
            bar < 18f -> hype(hero, b, out)
            else -> sing(hero, b, out)
        }
    }

    private fun step(hero: Hero, b: Float, o: Stance) {
        val c = b / 2f; val f = c - floor(c); val left = floor(c).toInt() % 2 == 0
        val x = -cos(PI * c); val p = pulse(b); val a = sin(PI * b)
        val up = max(0f, sin(2f * PI * f)) * 0.07f
        val upL = if (left) up else 0f; val upR = if (left) 0f else up
        o.clear()
        if (hero == Hero.KOVARU) o.hip(0.075f * x, -0.030f - 0.030f * p, 0.01f).bone(HIPS, 3f, 7f * a, 3f * x).bone(SPINE, 4f, -5f * a, -3f * x)
            .bone(CHEST, 3f - 6f * p, -8f * a, -2f * x).bone(NECK, 0f, 4f * a, x).bone(HEAD, -3f + 7f * p, 6f * a, 3f * x)
            .bone(SHOULDER_L, 0f, 0f, 5f * p).bone(SHOULDER_R, 0f, 0f, -5f * p)
            .bone(UPPER_ARM_L, -20f - 26f * a, 0f, -8f + 8f * p).bone(LOWER_ARM_L, -82f + 14f * a, -8f, 0f)
            .bone(UPPER_ARM_R, -20f + 26f * a, 0f, 8f - 8f * p).bone(LOWER_ARM_R, -82f - 14f * a, 8f, 0f)
            .footL(0.055f, upL * 0.5f, 0f, 18f, upL * 120f).footR(-0.055f, upR * 0.5f, 0f, -18f, upR * 120f).fists(0.62f, 0.62f)
        else o.hip(0.085f * x, -0.022f - 0.026f * p, 0.01f).bone(HIPS, 2f, 8f * a, 6f * x).bone(SPINE, 3f, -6f * a, -6f * x)
            .bone(CHEST, 2f - 5f * p, -7f * a, -3f * x).bone(NECK, 0f, 5f * a, 2f * x).bone(HEAD, -2f + 6f * p, 6f * a, 5f * x)
            .bone(SHOULDER_L, 0f, 0f, 5f * p).bone(SHOULDER_R, 0f, 0f, -5f * p)
            .bone(UPPER_ARM_L, -26f - 30f * a, 0f, -16f + 6f * p).bone(LOWER_ARM_L, -88f + 14f * a, -12f, 0f)
            .bone(UPPER_ARM_R, -26f + 30f * a, 0f, 16f - 6f * p).bone(LOWER_ARM_R, -88f - 14f * a, 12f, 0f)
            .footL(0.035f - 0.02f * min(0f, x), upL * 0.5f, 0f, 14f, upL * 120f)
            .footR(-0.035f - 0.02f * max(0f, x), upR * 0.5f, 0f, -14f, upR * 120f).fists(0.44f, 0.50f)
    }

    private fun hype(hero: Hero, b: Float, o: Stance) {
        val p = pulse(b); val s = sin(PI * b)
        o.clear()
        if (hero == Hero.KOVARU) o.hip(0.02f * s, -0.026f - 0.036f * p, 0f).bone(HIPS, 0f, 5f * s, 3f * s).bone(SPINE, -1f, -3f * s, -4f * s)
            .bone(CHEST, -7f + 7f * p, 8f, -3f).bone(NECK, -2f, 0f, 1f).bone(HEAD, -9f + 10f * p, 4f * s, 3f * s)
            .bone(SHOULDER_R, 0f, 0f, -18f).bone(UPPER_ARM_R, -24f, 0f, -104f + 12f * p).bone(LOWER_ARM_R, -34f - 22f * p, 0f, -8f)
            .bone(SHOULDER_L, 0f, 0f, 4f).bone(UPPER_ARM_L, -30f - 10f * p, 0f, -14f).bone(LOWER_ARM_L, -100f + 14f * p, -34f, 0f)
            .footL(0.070f, 0f, 0.02f, 20f, 8f * p).footR(-0.065f, 0f, -0.02f, -20f, 8f * p).fists(0.95f, 0.98f)
        else o.hip(0.03f * s, -0.02f - 0.034f * p, 0f).bone(HIPS, 0f, 6f * s, 5f * s).bone(SPINE, -2f, -3f * s, -5f * s)
            .bone(CHEST, -8f + 6f * p, -3f * s, -3f * s).bone(NECK, -2f, 0f, 1f).bone(HEAD, -10f + 9f * p, 5f * s, 6f * s)
            .bone(SHOULDER_L, 0f, 0f, 16f).bone(SHOULDER_R, 0f, 0f, -16f)
            .bone(UPPER_ARM_L, -20f, 0f, 92f + 12f * s).bone(LOWER_ARM_L, -10f, 0f, 26f + 14f * s).bone(HAND_L, 0f, 0f, 10f * s)
            .bone(UPPER_ARM_R, -20f, 0f, -92f + 12f * s).bone(LOWER_ARM_R, -10f, 0f, -26f + 14f * s).bone(HAND_R, 0f, 0f, 10f * s)
            .footL(0.04f, 0f, 0f, 16f, 10f * p).footR(-0.04f, 0f, 0f, -16f, 10f * p).fists(0.05f, 0.05f)
    }

    private fun sing(hero: Hero, b: Float, o: Stance) {
        val p = pulse(b); val s = sin(PI * b); val q = 0.5f + 0.5f * sin(2f * PI * b / 8f - 0.6f); val turn = sin(2f * PI * b / 8f)
        o.clear()
        if (hero == Hero.KOVARU) o.hip(0.018f * s, -0.014f - 0.016f * p, 0f).bone(HIPS, 1f, 5f * s, 2f * s).bone(SPINE, 3f * p, -3f * s, -2f * s)
            .bone(CHEST, -3f - 4f * q, -8f * q + 3f * s, -1.5f * s).bone(NECK, 1f, 2f * s, s).bone(HEAD, -2f - 4f * q + 3f * p, 5f * turn, 3f * s)
            .bone(SHOULDER_R, 0f, 0f, -4f * q).bone(UPPER_ARM_R, -40f - 24f * q, -10f - 16f * q, 8f - 18f * q)
            .bone(LOWER_ARM_R, -84f + 50f * q, 26f - 26f * q, 0f).bone(HAND_R, -10f + 8f * p, 0f, -6f)
            .bone(UPPER_ARM_L, -4f - 6f * p, 0f, -17f).bone(LOWER_ARM_L, -44f - 8f * p, -10f, 0f).bone(HAND_L, 0f, 0f, 4f)
            .footL(0.050f, 0f, 0.02f, 18f).footR(-0.045f, 0f, -0.02f, -18f).fists(0.55f, 0.14f + 0.2f * (1f - q))
        else o.hip(0.026f * s, -0.010f - 0.016f * p, 0f).bone(HIPS, 0f, 7f * s, 4f * s).bone(SPINE, 2f * p, -4f * s, -4f * s)
            .bone(CHEST, -3f - 3f * q, -4f * s, -2f * s).bone(NECK, 1f, 3f * s, 2f * s).bone(HEAD, -3f - 4f * q + 3f * p, 6f * turn, 4f * s)
            .bone(SHOULDER_L, 0f, 0f, 4f * q).bone(UPPER_ARM_L, -46f - 26f * q, 12f + 24f * q, -10f + 26f * q)
            .bone(LOWER_ARM_L, -78f + 46f * q, -30f + 34f * q, 0f).bone(HAND_L, -12f + 8f * p, 0f, 8f)
            .bone(UPPER_ARM_R, -10f - 6f * p, 0f, 24f).bone(LOWER_ARM_R, -58f - 8f * p, 18f, 0f).bone(HAND_R, 0f, 0f, -6f)
            .footL(0.02f, 0f, 0f, 14f).footR(-0.02f, 0f, 0.02f, -12f).fists(0.12f + 0.2f * (1f - q), 0.42f)
    }
}
