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
            .hip(0f, -0.03f, 0f).footL(0.03f, 0.12f, -0.44f, 2f, 44f).footR(-0.02f, 0.02f, 0.40f, -2f, -18f).fists(0.5f, 0.5f))
        put(Pose.HAPPY, Stance().hip(0f, 0.16f, 0f).bone(HIPS, 0f, 0f, 3f).bone(CHEST, -8f, 0f, 0f).bone(HEAD, -6f, 0f, 5f)
            .bone(UPPER_ARM_L, -12f, 0f, 72f).bone(LOWER_ARM_L, -6f, 0f, 30f).bone(UPPER_ARM_R, -12f, 0f, -72f).bone(LOWER_ARM_R, -6f, 0f, -30f)
            .footL(0.09f, 0.20f, -0.10f, 6f, 22f).footR(-0.05f, 0.12f, 0f, -14f, 20f).fists(0.95f, 0.95f))
        put(Pose.SIT, Stance().hip(0f, -0.27f, -0.06f).bone(HIPS, -4f, 2f, 0f).bone(SPINE, 4f, 0f, 0f).bone(CHEST, -3f, 0f, 0f).bone(HEAD, 2f, -8f, -5f)
            .bone(UPPER_ARM_L, 8f, 0f, -6f).bone(LOWER_ARM_L, -16f, 0f, -2f).bone(UPPER_ARM_R, 8f, 0f, 6f).bone(LOWER_ARM_R, -16f, 0f, 2f)
            .footL(0f, 0.04f, 0.36f, 8f, -4f).footR(0f, 0f, 0.27f, -8f, 6f).fists(0.2f, 0.2f))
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

    /** Tizemi wears a skirt: she sleeps with her legs stretched out in front of her. */
    private val herSleep = Stance().hip(0f, -0.75f, -0.16f).bone(HIPS, -6f, 0f, 0f).bone(SPINE, 8f, 0f, 0f).bone(CHEST, 6f, 0f, 0f)
        .bone(NECK, -6f, 0f, 0f).bone(HEAD, 0f, 8f, 16f).bone(UPPER_ARM_L, -14f, 0f, -8f).bone(LOWER_ARM_L, -44f, -34f, 0f)
        .bone(UPPER_ARM_R, -14f, 0f, 8f).bone(LOWER_ARM_R, -44f, 34f, 0f)
        .footL(0.03f, 0.02f, 0.60f, 14f, -62f).footR(-0.03f, 0.02f, 0.56f, -14f, -62f).fists(0.3f, 0.3f)

    fun stance(hero: Hero, p: Pose): Stance = if (p == Pose.SLEEP && hero == Hero.TIZEMI) herSleep else stances.getValue(p)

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

    private fun ease(x: Float): Float { val k = x.coerceIn(0f, 1f); return k * k * (3f - 2f * k) }
    private fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k

    // ---------------------------------------------------------------- walking

    /** Part of a step cycle in which a foot is on the ground; above one half both are for a moment. */
    private const val GROUND = 0.60f

    /** Half the way a foot goes, in metres of the real body, for a speed in metres of the picture per second. */
    fun stride(speed: Float) = (0.15f + 0.17f * speed).coerceIn(0.16f, 0.34f)

    /** How far the body gets in one cycle of two steps, so that a foot on the ground stays where it is. */
    fun cycle(stride: Float, legs: Float) = 2f * stride * legs / GROUND

    /** How much an ankle goes up when its heel is raised, in metres of the real body; the small body has bigger feet. */
    fun ball(small: Boolean) = if (small) 0.26f else 0.145f

    /** One foot at [p] of its cycle, 0 = the heel touches the ground in front. Writes y, z, heel into [o]. */
    private fun step(p: Float, stride: Float, lift: Float, ball: Float, o: FloatArray) {
        val heel: Float; val z: Float; var up = 0f
        if (p < GROUND) {
            val g = p / GROUND
            z = stride * (1f - 2f * g)
            heel = if (g < 0.22f) lerp(-17f, 0f, ease(g / 0.22f)) else 34f * ease((g - 0.58f) / 0.42f)
        } else {
            val g = (p - GROUND) / (1f - GROUND)
            // leaves the ground with the speed it had and is slowed down just before it touches again
            z = stride * (-1f + 2f * ease(g)) 
            heel = if (g < 0.35f) lerp(34f, 40f, ease(g / 0.35f)) else lerp(40f, -17f, ease((g - 0.35f) / 0.65f))
            up = lift * sin(PI * g)
        }
        // the heel rises around the ball of the foot, the toes around the heel
        o[0] = up + if (heel > 0f) ball * sin(heel * PI / 180f) else 0.05f * sin(-heel * PI / 180f)
        o[1] = z; o[2] = heel
    }
    private val foot = FloatArray(3)

    /**
     * [phase] 0..1 is one cycle: at 0 the left heel touches the ground. The hips sink when both feet are down and
     * swing over the standing leg, the shoulders turn against the hips and the arms swing against the legs.
     * [side]: 1 walks to the right, -1 to the left; the head stays turned a little to the viewer.
     */
    fun walk(hero: Hero, phase: Float, stride: Float, side: Float, ball: Float, out: Stance) {
        val tizemi = hero == Hero.TIZEMI
        val a = 2f * PI * phase; val c = cos(a); val s = sin(a)
        val late = cos(a - 0.35f); val much = stride / 0.30f
        out.clear()
        legs(hero, phase, stride, ball, out)
        val yaw = (if (tizemi) 9f else 7f) * much
        out.bone(HIPS, if (tizemi) 2f else 4f, -yaw * c, (if (tizemi) 4.5f else 2.5f) * s)
            .bone(SPINE, 1f, yaw * 0.7f * c, (if (tizemi) -4.5f else -2.5f) * s)
            .bone(CHEST, -1f - 1.2f * cos(2f * a), yaw * 1.0f * late, (if (tizemi) -1.5f else -1f) * s)
            .bone(NECK, 1f, -yaw * 0.35f * late - 4f * side, 0f)
            .bone(HEAD, -2f + 1.6f * cos(2f * a - 0.8f), -yaw * 0.35f * late - 9f * side, (if (tizemi) 2f else 1f) * sin(a - 0.4f))
        val swing = (if (tizemi) 27f else 23f) * much
        val out0 = if (tizemi) 23f else 17f
        out.bone(UPPER_ARM_L, 3f + swing * late, 0f, -out0).bone(UPPER_ARM_R, 3f - swing * late, 0f, out0)
            .bone(LOWER_ARM_L, -30f + 14f * cos(a - 0.7f) * much, 0f, 5f).bone(LOWER_ARM_R, -30f - 14f * cos(a - 0.7f) * much, 0f, -5f)
            .bone(HAND_L, -4f + 8f * cos(a - 1.1f), 0f, 3f).bone(HAND_R, -4f - 8f * cos(a - 1.1f), 0f, -3f)
            .fists(0.38f, 0.38f)
    }

    /** Only hips and feet of [walk]: also used while pushing or carrying something. */
    fun legs(hero: Hero, phase: Float, stride: Float, ball: Float, out: Stance) {
        val a = 2f * PI * phase
        val narrow = if (hero == Hero.TIZEMI) 0.030f else 0.012f
        out.v[Stance.HIP] = (if (hero == Hero.TIZEMI) 0.020f else 0.016f) * sin(a - 0.3f)
        out.v[Stance.HIP + 1] = -0.012f - stride * stride * (0.34f + 0.30f * cos(2f * a))
        out.v[Stance.HIP + 2] = 0.01f
        val turn = if (hero == Hero.TIZEMI) 4f else 10f
        step(phase, stride, 0.035f, ball, foot); out.footL(-narrow, foot[0], foot[1], turn, foot[2])
        step((phase + 0.5f).mod(1f), stride, 0.035f, ball, foot); out.footR(narrow, foot[0], foot[1], -turn, foot[2])
    }

    // ---------------------------------------------------------------- standing

    /** An arm in the notation of the left one; the right one is its mirror image. */
    private fun Stance.arm(left: Boolean, k: Float, ux: Float, uy: Float, uz: Float, lx: Float, ly: Float, lz: Float, hx: Float = 0f, hy: Float = 0f, hz: Float = 0f): Stance {
        val m = if (left) 1f else -1f
        toward(if (left) UPPER_ARM_L else UPPER_ARM_R, ux, uy * m, uz * m, k)
        toward(if (left) LOWER_ARM_L else LOWER_ARM_R, lx, ly * m, lz * m, k)
        return toward(if (left) HAND_L else HAND_R, hx, hy * m, hz * m, k)
    }

    /**
     * Relaxed standing: the weight is on one leg ([weight] 1 left, -1 right), that hip is higher, the shoulders tilt
     * the other way, the free knee is soft and its foot stands a little out. The arms hang close to the body with
     * bent elbows. [t] in seconds moves the breath.
     */
    fun stand(hero: Hero, t: Float, weight: Float, ball: Float, out: Stance) {
        val tizemi = hero == Hero.TIZEMI
        val w = weight
        val br = sin(t * (if (tizemi) 1.9f else 1.6f)); val slow = sin(t * 0.47f)
        val tilt = if (tizemi) 7f else 4.6f
        val free = 0.5f - 0.5f * w // 1 = the left leg is free
        out.clear()
        out.hip((if (tizemi) 0.040f else 0.034f) * w, -0.014f + 0.0025f * br, 0.004f * slow)
            .bone(HIPS, 0f, 5f * w, tilt * w).bone(SPINE, 1.5f + 0.7f * br, -3f * w, -1.15f * tilt * w)
            .bone(CHEST, -2f - 1.1f * br, -3f * w, -0.45f * tilt * w).bone(NECK, 2f, 1.5f * w, 0.4f * tilt * w)
            .bone(HEAD, 1.5f + 1.3f * sin(t * 0.83f), 3f * sin(t * 0.41f), 0.35f * tilt * w + 1.2f * slow)
            .bone(SHOULDER_L, 0f, 0f, 1.1f * br).bone(SHOULDER_R, 0f, 0f, -1.1f * br)
        val near = if (tizemi) 27f else 21f
        // the arm on the side of the standing leg hangs straighter, the other one rests in front of the thigh
        out.bone(UPPER_ARM_L, 2f - 5f * free + 1.2f * slow, 0f, -near + br).bone(LOWER_ARM_L, -17f - 11f * free - 1.5f * br, -4f * free, 7f)
            .bone(UPPER_ARM_R, 2f - 5f * (1f - free) - 1.2f * slow, 0f, near - br).bone(LOWER_ARM_R, -17f - 11f * (1f - free) - 1.5f * br, 4f * (1f - free), -7f)
            .bone(HAND_L, -3f, 0f, 4f).bone(HAND_R, -3f, 0f, -4f)
        val x = if (tizemi) 0.010f else 0.030f; val open = if (tizemi) 10f else 15f
        out.footL(x + 0.022f * free, 0f, 0.004f + 0.050f * free, open + 7f * free, 5f * free)
            .footR(-x - 0.022f * (1f - free), 0f, 0.004f + 0.050f * (1f - free), -open - 7f * (1f - free), 5f * (1f - free))
            .fists(0.30f, 0.33f)
        for (o in intArrayOf(Stance.FOOT_L, Stance.FOOT_R)) out.v[o + 1] = ball * sin(out.v[o + 4] * PI / 180f)
    }

    /** The small things people do while they wait. Every character has its own few. */
    enum class Fidget(val seconds: Float, val eyes: Eyes?, vararg val who: Hero) {
        GLANCE(1.9f, null, Hero.KOVARU, Hero.TIZEMI),
        TILT(2.2f, Eyes.SOFT, Hero.KOVARU, Hero.TIZEMI),
        HAND_ON_HIP(4.6f, null, Hero.KOVARU, Hero.TIZEMI),
        /** Rolls the shoulders and stretches the neck. */
        SHOULDERS(2.4f, Eyes.CLOSED, Hero.KOVARU),
        /** Taps the beat with one foot and nods along. */
        TAP(3.8f, null, Hero.KOVARU),
        /** Looks at the wrist. */
        WRIST(2.8f, Eyes.HALF, Hero.KOVARU),
        /** Rocks from heel to toe with the hands behind the back. */
        ROCK(3.6f, Eyes.HAPPY, Hero.TIZEMI),
        /** Listens to the headphones and sways. */
        LISTEN(3.8f, Eyes.CLOSED, Hero.TIZEMI),
        /** Twists the waist so that skirt and hair swing. */
        SWING(2.8f, null, Hero.TIZEMI)
    }

    /** Adds a fidget at [u] seconds from its start to a standing body; [left] chooses the side. */
    fun fidget(f: Fidget, u: Float, left: Boolean, tizemi: Boolean, ball: Float, out: Stance) {
        val k = ease(u / 0.55f) * ease((f.seconds - u) / 0.6f)
        val m = if (left) 1f else -1f
        when (f) {
            Fidget.GLANCE -> out.add(HEAD, 2f * k, 16f * m * k, -2f * m * k).add(NECK, 0f, 6f * m * k, 0f).add(CHEST, 0f, 5f * m * k, 0f)
            Fidget.TILT -> out.add(HEAD, 1f * k, 6f * m * k, 9f * m * k).add(NECK, 0f, 0f, 3f * m * k).add(SPINE, 0f, 0f, -1.5f * m * k)
            Fidget.HAND_ON_HIP -> out.arm(left, k, 16f, 0f, -2f, -20f, -76f, -60f, 18f, 0f, -28f).add(HEAD, 0f, -6f * m * k, 3f * m * k)
                .add(CHEST, -1f * k, -3f * m * k, 0f).toward(HIPS, 0f, 5f * m, (if (tizemi) 8f else 5f) * m, k).add(SPINE, 0f, 0f, -2f * m * k)
            Fidget.SHOULDERS -> {
                val r = 2f * PI * u / 1.1f
                out.add(SHOULDER_L, 5f * sin(r) * k, 0f, 7f * (0.5f - 0.5f * cos(r)) * k).add(SHOULDER_R, 5f * sin(r) * k, 0f, -7f * (0.5f - 0.5f * cos(r)) * k)
                    .add(NECK, 0f, 0f, 5f * m * k).add(HEAD, 2f * k, 0f, 8f * m * sin(PI * u / f.seconds) * k)
            }
            Fidget.TAP -> {
                val p = pulse(u * 2f)
                val o = if (left) Stance.FOOT_L else Stance.FOOT_R
                out.v[o + 4] = lerp(out.v[o + 4], -13f * (1f - p), k); out.v[o + 1] = lerp(out.v[o + 1], 0.012f * (1f - p), k); out.v[o + 2] += 0.03f * k
                out.add(HEAD, 5f * p * k, 0f, 2f * m * k).add(CHEST, 1.5f * p * k, 0f, 0f)
            }
            Fidget.WRIST -> out.arm(left, k, -24f, 0f, -17f, -58f, -48f, 0f, -4f, 0f, 0f).add(HEAD, 13f * k, 13f * m * k, 0f).add(NECK, 5f * k, 4f * m * k, 0f)
            Fidget.ROCK -> {
                val r = sin(2f * PI * u / 1.2f)
                out.arm(true, k, 34f, 0f, -20f, -12f, -30f, -34f).arm(false, k, 34f, 0f, -20f, -12f, -30f, -34f)
                for (o in intArrayOf(Stance.FOOT_L, Stance.FOOT_R)) {
                    val heel = if (r > 0f) 15f * r else 9f * r
                    out.v[o + 4] = lerp(out.v[o + 4], heel, k); out.v[o + 1] = lerp(out.v[o + 1], if (heel > 0f) ball * sin(heel * PI / 180f) else 0f, k)
                    out.v[o + 2] = lerp(out.v[o + 2], 0f, k)
                }
                out.v[Stance.HIP + 1] += 0.036f * max(0f, r) * k; out.v[Stance.HIP + 2] += 0.022f * r * k
                out.add(HIPS, 1.5f * r * k, 0f, 0f).add(CHEST, -3f * k, 0f, 0f).add(HEAD, -2f * k, 0f, 6f * m * sin(PI * u / 1.2f) * k)
            }
            Fidget.LISTEN -> {
                val r = sin(2f * PI * u / 1.3f)
                out.arm(left, k, -6f, -22f, 62f, -52f, -14f, 70f).add(HEAD, 5f * k, 0f, (7f * m + 4f * r) * k)
                    .add(HIPS, 0f, 0f, 2.5f * r * k).add(SPINE, 0f, 0f, -3f * r * k).add(CHEST, 0f, 4f * r * k, 0f)
                out.v[Stance.HIP] += 0.014f * r * k
            }
            Fidget.SWING -> {
                val r = sin(2f * PI * u / 1.4f)
                out.add(HIPS, 0f, 13f * r * k, 0f).add(CHEST, 0f, 9f * r * k, 0f).add(HEAD, 0f, -14f * r * k, 3f * r * k)
                    .add(UPPER_ARM_L, 9f * r * k, 0f, 9f * k).add(UPPER_ARM_R, -9f * r * k, 0f, -9f * k)
            }
        }
    }

    // ---------------------------------------------------------------- the other poses, kept alive

    /** What moves in a pose that lasts: a waving hand, swinging legs, the breath of a sleeper. */
    fun live(hero: Hero, p: Pose, t: Float, ball: Float, out: Stance) {
        val tizemi = hero == Hero.TIZEMI
        when (p) {
            Pose.WAVE -> {
                val r = if (tizemi) 10.5f else 8.6f; val s = sin(t * r); val much = if (tizemi) 1f else 0.75f
                stand(hero, t, -0.8f, ball, out)
                if (tizemi) out.arm(true, 1f, -14f, 0f, 58f, -10f, 0f, 44f) else out.arm(true, 1f, -26f, 0f, 26f, -22f, 0f, 84f)
                out.add(UPPER_ARM_L, 0f, 0f, 4f * much * s).add(LOWER_ARM_L, 0f, 0f, 20f * much * s).add(HAND_L, 0f, 0f, 15f * much * sin(t * r - 0.7f))
                    .add(SHOULDER_L, 0f, 0f, 6f).add(HEAD, -1f, 3f, (if (tizemi) -7f else -4f) + 1.5f * sin(t * r / 2f)).add(CHEST, -2f, 0f, 1.5f * sin(t * r / 2f))
                out.v[Stance.FIST] = 0.03f
            }
            Pose.SIT -> {
                val s = sin(t * (if (tizemi) 2.6f else 1.7f)); val br = sin(t * 1.7f)
                out.add(SPINE, 0.7f * br, 0f, 0.8f * sin(t * 0.6f)).add(CHEST, -br, 0f, 0f).add(HEAD, 1.5f * sin(t * 0.8f), 7f * sin(t * 0.42f), 1.5f * sin(t * 0.6f))
                out.v[Stance.FOOT_L + 2] += 0.055f * s; out.v[Stance.FOOT_L + 4] -= 9f * s
                out.v[Stance.FOOT_R + 2] -= 0.045f * s; out.v[Stance.FOOT_R + 4] += 8f * s
                out.v[Stance.FOOT_L + 1] += 0.012f; out.v[Stance.FOOT_R + 1] += 0.012f
            }
            Pose.SLEEP -> {
                val br = sin(t * 1.25f)
                out.add(SPINE, 1.4f * br, 0f, 0f).add(CHEST, -2.2f * br, 0f, 0f).add(HEAD, 2.2f * sin(t * 1.25f - 0.6f), 0f, 0.8f * br)
                    .add(SHOULDER_L, 0f, 0f, 1.5f * br).add(SHOULDER_R, 0f, 0f, -1.5f * br)
            }
            Pose.HELD, Pose.FLUNG -> {
                val k = sin(t * 9f) * 12f
                out.add(UPPER_ARM_L, 0f, 0f, k).add(UPPER_ARM_R, 0f, 0f, k).add(LOWER_ARM_L, 0f, 0f, 10f * sin(t * 9f - 0.8f)).add(LOWER_ARM_R, 0f, 0f, 10f * sin(t * 9f - 0.8f))
                out.v[Stance.FOOT_L + 2] += 0.08f * sin(t * 7f); out.v[Stance.FOOT_R + 2] -= 0.08f * sin(t * 7f)
            }
            Pose.HAPPY -> hop(tizemi, (t / HOP).mod(1f), out)
            Pose.POKE -> {
                val s = pulse(t * 2.2f)
                out.v[Stance.FOOT_R + 4] -= 12f * (1f - s); out.add(HEAD, 3f * s, 0f, 0f).add(CHEST, -sin(t * 1.9f), 0f, 0f)
            }
            Pose.BONK -> out.add(LOWER_ARM_R, 0f, 0f, 7f * sin(t * 7f)).add(HEAD, 1.5f * sin(t * 3.5f), 0f, 1.5f * sin(t * 3.5f)).add(CHEST, -sin(t * 1.9f), 0f, 0f)
            else -> Unit
        }
    }

    /** Seconds from one jump for joy to the next. */
    const val HOP = 0.66f

    /** Bends the knees, jumps with the arms up, lands softly. */
    private fun hop(tizemi: Boolean, p: Float, o: Stance) {
        val air = if (p in 0.28f..0.80f) (p - 0.28f) / 0.52f else 0f
        val high = 4f * air * (1f - air)
        val low = when { p < 0.28f -> sin(PI * (p + 0.20f) / 0.48f); p > 0.80f -> sin(PI * (p - 0.80f) / 0.48f); else -> 0f }
        val y = (if (tizemi) 0.17f else 0.14f) * high
        val arms = ease(0.5f + 0.9f * (high - low))
        o.v[Stance.HIP + 1] = y - 0.085f * low
        o.toward(UPPER_ARM_L, 6f, 0f, 20f, 1f - arms).toward(UPPER_ARM_R, 6f, 0f, -20f, 1f - arms)
            .toward(LOWER_ARM_L, -60f, 0f, 20f, 1f - arms).toward(LOWER_ARM_R, -60f, 0f, -20f, 1f - arms)
            .add(HIPS, 7f * low, 0f, 0f).add(CHEST, 5f * low, 0f, 0f).add(HEAD, -4f * low, 0f, 0f)
        o.footL(0.05f, y * 0.95f + 0.07f * high, -0.09f * high, 10f, 26f * high).footR(-0.05f, y * 0.95f + 0.02f * high, -0.02f * high, -12f, 24f * high)
    }

    /** Four bars: side steps, hands in the air, singing along. [b] counts beats. */
    fun dance(hero: Hero, b: Float, small: Boolean, out: Stance) {
        val bar = b.mod(24f)
        when {
            bar < 12f -> step(hero, b, out)
            bar < 18f -> hype(hero, b, out)
            else -> sing(hero, b, out)
        }
        if (!small) return
        // the small body has short legs and a big head: larger steps, and a raised fist goes past the head
        out.v[Stance.HIP] *= 1.7f
        for (o in intArrayOf(Stance.FOOT_L, Stance.FOOT_R)) { out.v[o + 1] *= 2.4f; out.v[o + 4] *= 1.5f }
        out.add(HIPS, 0f, 0f, out.v[HIPS * 3 + 2] * 0.5f).add(SPINE, 0f, 0f, out.v[SPINE * 3 + 2] * 0.5f)
        if (bar < 12f || bar >= 18f) return
        val p = pulse(b); val s = sin(PI * b)
        if (hero == Hero.TIZEMI) {
            out.bone(UPPER_ARM_L, -8f, 0f, 58f + 10f * s).bone(LOWER_ARM_L, -8f, 0f, 36f + 14f * s)
                .bone(UPPER_ARM_R, -8f, 0f, -58f + 10f * s).bone(LOWER_ARM_R, -8f, 0f, -36f + 14f * s)
        } else {
            out.bone(UPPER_ARM_R, -6f, 0f, -66f + 9f * p).bone(LOWER_ARM_R, -12f - 8f * p, 0f, -34f)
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
