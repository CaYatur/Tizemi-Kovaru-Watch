package com.cayadev.tizemikovaru

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** What the rest of the app knows about a character in one frame; the 3D body is moved from this alone. */
class Frame3D {
    var pose = Pose.IDLE
    /** Walking, pushing and flying have a direction; otherwise the character faces the viewer. */
    var directional = false
    var right = true
    /** Turned a little to one side while standing: a glance, or the partner. -1..1 */
    var look = 0f
    var dancing = false
    /** Beats since the music started; both characters get the same number, so they move together. */
    var beat = 0f
    var outfit = Look.STAGE
    /** How far the character has walked, in sizes of its drawing; the feet go exactly as far as the body. */
    var walked = 0f
    /** Where the character is on the screen, in sizes of its drawing, y down; coat, skirt and hair trail behind. */
    var x = 0f
    var y = 0f
    /** Walking speed in sizes of the drawing per second. */
    var pace = PACE
    /** Big head and short body like the drawings, or the real proportions of the model. */
    var small = true

    fun set(o: Frame3D) {
        pose = o.pose; directional = o.directional; right = o.right; look = o.look; dancing = o.dancing; beat = o.beat
        walked = o.walked; x = o.x; y = o.y; pace = o.pace; outfit = o.outfit; small = o.small
    }

    companion object { const val PACE = 0.57f }
}

/**
 * Turns the poses of the 2D simulation into one flowing movement: every joint glides to the next stance,
 * the body turns around instead of flipping, hair and skirt follow. No Android classes.
 */
class Actor3D(val hero: Hero, model: Model3D) {
    val rig = Rig(model, hero)
    private val now = Stance().also { it.set(Moves3D.stances.getValue(Pose.IDLE)) }
    private val speed = FloatArray(Stance.SIZE)
    private val goal = Stance()
    private val shown = Stance()
    val bones = FloatArray(model.joints.size * 12)
    private var yaw = 0f
    private var lean = 0f
    private var middle = MIDDLE_SMALL
    private var walkPhase = 0f
    private var walkedBefore = 0f
    private var stride = 0.3f
    /** Rises while a foot moves to another place, so that it steps there instead of sliding. */
    private val lift = FloatArray(2)
    private val bend = FloatArray(2)

    // standing: which leg carries the weight, and the small things in between
    private var weight = 0.8f
    private var weightSpeed = 0f
    private var wantWeight = 0.8f
    private var shiftIn = 4f
    private var fidget: Moves3D.Fidget? = null
    private var fidgetTime = 0f
    private var fidgetLeft = false
    private var lastFidget: Moves3D.Fidget? = null
    private var fidgetIn = 1.6f
    private val own = Moves3D.Fidget.values().filter { hero in it.who }
    private var seed = hero.ordinal * 7919 + 17
    private fun chance(): Float { seed = seed * 1103515245 + 12345; return (seed ushr 16 and 0x7FFF) / 32768f }
    /** Off while filming: a loop must not depend on chance. */
    var fidgets = true
    /** Seconds; idling, waving and struggling swing with it. */
    var time = 0f
    private var blink = 2f
    var blinks = true
    var eyes = Moves3D.Eyes.OPEN; private set
    var mouth = Moves3D.Mouth.SMILE; private set
    /** Clip-space matrix of the camera, column by column. */
    val camera = FloatArray(16)
    /** Eye position in the world. */
    val eye = FloatArray(3)
    /** Turns the finished picture (flying) and leaves [MARGIN] around it. */
    val placing = FloatArray(4)
    /** Top of the head for hats: x and y in sizes of the drawing from its middle, and the tilt in degrees. */
    val head = FloatArray(3)

    fun update(seconds: Float, f: Frame3D) {
        val dt = seconds.coerceIn(0f, 0.1f)
        time += dt
        val walking = f.pose == Pose.WALK1 || f.pose == Pose.WALK2
        val standing = !f.dancing && (f.pose == Pose.IDLE || f.pose == Pose.BLINK)
        val side = if (f.right) 1f else -1f

        // the way since the last picture; a jump to another place is not a way
        var way = f.walked - walkedBefore
        walkedBefore = f.walked
        if (way < 0f || way > 0.5f) way = 0f
        val carrying = !f.dancing && (f.pose == Pose.PUSH || f.pose == Pose.GRAB) && way > 0f
        if (walking && way == 0f) way = f.pace * dt * 0.6f // on the spot
        val turned = max(0.6f, abs(sin(yaw))) // what is seen of a step from this side
        val tall = if (f.small) TALL_SMALL else TALL_REAL
        val wantStride = Moves3D.stride(f.pace * tall / turned) * (if (carrying) CARRY else 1f)
        if (walking || carrying) {
            stride += (wantStride - stride) * (1f - exp(-8f * dt))
            walkPhase = (walkPhase + way * tall / turned / Moves3D.cycle(stride, if (f.small) Rig.legs(hero) else 1f)).mod(1f)
        } else {
            // the next walk starts with the leg that carries no weight
            stride = wantStride; walkPhase = if (weight > 0f) 0.62f else 0.12f
        }

        rest(dt, standing)
        val ball = Moves3D.ball(f.small)
        var rate = 8f
        when {
            f.dancing -> { Moves3D.dance(hero, f.beat, f.small, goal); rate = 26f }
            walking -> { Moves3D.walk(hero, walkPhase, stride, side, ball, goal); rate = 26f }
            standing -> {
                Moves3D.stand(hero, time, weight, ball, goal)
                fidget?.let { Moves3D.fidget(it, fidgetTime, fidgetLeft, hero == Hero.TIZEMI, ball, goal) }
            }
            else -> {
                goal.set(Moves3D.stance(hero, f.pose))
                Moves3D.live(hero, f.pose, time, ball, goal)
                if (carrying) Moves3D.legs(hero, walkPhase, stride, ball, goal)
                rate = when (f.pose) {
                    Pose.WAVE -> 15f
                    Pose.HAPPY, Pose.HELD, Pose.FLUNG, Pose.POKE -> 20f
                    Pose.PUSH, Pose.GRAB -> if (carrying) 22f else 11f
                    Pose.SLEEP, Pose.SIT -> 6.5f
                    else -> 11f
                }
            }
        }
        glide(dt, rate)
        feet(dt, walking || carrying || f.dancing || f.pose == Pose.HAPPY, standing)

        val wantYaw = when {
            f.dancing -> 0.12f * sin(f.beat * PI.toFloat() / 4f)
            walking -> side * WALK_YAW
            f.directional -> side * CARRY_YAW
            f.pose == Pose.SLEEP -> if (hero == Hero.TIZEMI) SLEEP_YAW else 0.5f
            f.pose == Pose.SIT -> 0.38f
            else -> 0.10f + f.look * 0.45f
        }
        yaw = damp(yaw, wantYaw, yawSpeed, 9f, dt); yawSpeed = damped
        val flying = f.pose == Pose.FLUNG
        lean += ((if (flying) side * -0.60f else 0f) - lean) * (1f - exp(-12f * dt))
        val wantMiddle = when (f.pose) { // so that everything stays inside the square of the drawing
            Pose.SLEEP -> if (f.small) 0.61f else 0.52f
            Pose.HELD -> if (f.small) 0.76f else 0.89f
            Pose.FLUNG -> if (f.small) 0.73f else 0.96f
            Pose.SIT -> if (f.small) 0.82f else 0.90f
            else -> if (f.small) MIDDLE_SMALL else MIDDLE_REAL
        }
        middle += (wantMiddle - middle) * (1f - exp(-12f * dt))

        // the standing pose gets its blinks from the simulation
        if (blinks && f.pose != Pose.IDLE) blink -= dt else blink = 1.2f + 0.9f * hero.ordinal
        if (blink < -0.12f) blink = 1.8f + 2.8f * chance()
        eyes = when {
            f.dancing -> if (f.beat.mod(8f) < 2f) Moves3D.Eyes.HAPPY else Moves3D.Eyes.OPEN
            standing && f.pose == Pose.IDLE -> fidget?.takeIf { fidgetTime in 0.35f..it.seconds - 0.45f }?.eyes ?: Moves3D.Eyes.OPEN
            else -> Moves3D.eyes(f.pose)
        }
        if (blink < 0f && (eyes == Moves3D.Eyes.OPEN || eyes == Moves3D.Eyes.SOFT || eyes == Moves3D.Eyes.FOCUS))
            eyes = if (blink < -0.09f || blink > -0.03f) Moves3D.Eyes.HALF else Moves3D.Eyes.CLOSED
        mouth = if (f.dancing) (if (f.beat.mod(4f) < 2f) Moves3D.Mouth.GRIN else Moves3D.Mouth.A) else Moves3D.mouth(f.pose)

        rig.jump = if (f.pose == Pose.HAPPY && !f.dancing) max(0f, min(shown.v[Stance.FOOT_L + 1], shown.v[Stance.FOOT_R + 1])) else 0f
        rig.apply(shown, yaw)
        trail(dt, f, if (walking || carrying) way * side else 0f, tall)
        rig.armFrom = if (f.small) -0.45f else 0.25f
        rig.physics(dt, drift[0], drift[1])
        rig.matrices(f.small, bones)
        look(f)
    }

    private var xBefore = Float.NaN
    private var yBefore = 0f
    /** Metres that the body moved since the last picture, in its own axes. */
    private val drift = FloatArray(2)

    /** [way]: the walk, for when the place on the screen is not known, as in a film. */
    private fun trail(dt: Float, f: Frame3D, way: Float, tall: Float) {
        var x = f.x - xBefore; var y = yBefore - f.y
        xBefore = f.x; yBefore = f.y
        if (x.isNaN() || abs(x) > 0.5f || abs(y) > 0.5f) { x = 0f; y = 0f } // a jump to another place
        if (x == 0f && y == 0f) x = way
        val c = cos(lean); val s = sin(lean) // the picture is turned while flying
        val fast = FAST * dt; val high = HIGH * dt
        drift[0] = ((x * c - y * s) * tall).coerceIn(-fast, fast)
        drift[1] = ((x * s + y * c) * tall).coerceIn(-high, high)
    }

    /** Starts a fidget by hand, for filming. */
    fun show(f: Moves3D.Fidget?, left: Boolean) { fidget = f; fidgetTime = 0f; fidgetLeft = left }

    /** Moves the weight from leg to leg and starts a fidget now and then, never in the same rhythm. */
    private fun rest(dt: Float, standing: Boolean) {
        if (!standing) { fidget = null; fidgetIn = 1.2f + 2f * chance(); return }
        if (!fidgets) { if (fidget != null) fidgetTime += dt } else {
            shiftIn -= dt
            if (shiftIn < 0f) {
                wantWeight = (if (wantWeight > 0f) -1f else 1f) * (0.55f + 0.45f * chance())
                shiftIn = 3.2f + 5.5f * chance()
            }
            val now = fidget
            if (now != null) {
                fidgetTime += dt
                if (fidgetTime >= now.seconds) { fidget = null; lastFidget = now; fidgetIn = 1.8f + 4.5f * chance() }
            } else {
                fidgetIn -= dt
                if (fidgetIn < 0f) {
                    val choice = own.filter { it != lastFidget }
                    fidget = choice[(chance() * choice.size).toInt()]
                    fidgetTime = 0f
                    fidgetLeft = chance() < 0.5f
                    // a hip or a tapping foot needs the weight in the right place
                    if (fidget == Moves3D.Fidget.HAND_ON_HIP) { wantWeight = if (fidgetLeft) 1f else -1f; shiftIn = 6f }
                    if (fidget == Moves3D.Fidget.TAP) { wantWeight = if (fidgetLeft) -0.9f else 0.9f; shiftIn = 5f }
                    if (fidget == Moves3D.Fidget.ROCK || fidget == Moves3D.Fidget.SWING) { wantWeight *= 0.2f; shiftIn = 4f }
                }
            }
        }
        weight = damp(weight, wantWeight, weightSpeed, 3.2f, dt); weightSpeed = damped
    }

    /** Starts slowly, ends softly: a critically damped spring, exact for any length of [dt]. */
    private fun damp(x: Float, to: Float, v: Float, w: Float, dt: Float): Float {
        val e = exp(-w * dt); val d = x - to; val t = (v + w * d) * dt
        damped = (v - w * t) * e
        return to + (d + t) * e
    }
    private var damped = 0f
    private var yawSpeed = 0f

    /** Every joint moves to the goal; what hangs further out follows later than the hips. */
    private fun glide(dt: Float, rate: Float) {
        for (i in 0 until Stance.SIZE) {
            now.v[i] = damp(now.v[i], goal.v[i], speed[i], rate * LAG[i], dt)
            speed[i] = damped
        }
    }

    private fun feet(dt: Float, stepping: Boolean, standing: Boolean) {
        shown.set(now)
        for ((i, o) in intArrayOf(Stance.FOOT_L, Stance.FOOT_R).withIndex()) {
            val v = sqrt(speed[o] * speed[o] + speed[o + 2] * speed[o + 2])
            val want = if (stepping) 0f else min(0.05f, max(0f, v - 0.05f) * 0.16f)
            lift[i] += (want - lift[i]) * (1f - exp(-18f * dt))
            shown.v[o + 1] += lift[i]
        }
        // an arm that comes down bends in front of the body instead of swinging out to the side
        for ((i, arm) in intArrayOf(Stance.LOWER_ARM_L, Stance.LOWER_ARM_R).withIndex()) {
            val want = if (standing) min(46f, max(0f, abs(speed[arm * 3 + 2]) - 30f) * 0.22f) else 0f
            bend[i] += (want - bend[i]) * (1f - exp(-14f * dt))
            shown.v[arm * 3] -= bend[i]
        }
    }

    /** Lets it come to rest in a pose without showing that; the time stands still. */
    fun settle(seconds: Float, f: Frame3D) {
        val t = time
        val before = fidgets
        fidgets = false
        repeat((seconds / 0.033f).toInt()) { update(0.033f, f); time = t }
        fidgets = before
    }

    private fun look(f: Frame3D) {
        val tall = if (f.small) TALL_SMALL else TALL_REAL
        // the same long lens as the drawings: far away and almost without perspective
        val dist = tall / 2f / tan(FOV * PI.toFloat() / 360f)
        eye[0] = 0f; eye[1] = middle + 0.02f * dist; eye[2] = dist
        val l = sqrt(dist * dist + 0.0004f * dist * dist)
        val c = dist / l; val s = 0.02f * dist / l // looks down by a degree
        val f0 = 1f / tan(FOV * PI.toFloat() / 360f)
        val near = dist - 2f; val far = dist + 2f
        val a = (far + near) / (near - far); val b = 2f * far * near / (near - far)
        // view: x' = x, y' = c*(y-ey) - s*(z-ez), z' = s*(y-ey) + c*(z-ez)
        val ty = -c * eye[1] + s * eye[2]; val tz = -s * eye[1] - c * eye[2]
        val m = camera
        m[0] = f0; m[1] = 0f; m[2] = 0f; m[3] = 0f
        m[4] = 0f; m[5] = f0 * c; m[6] = a * s; m[7] = -s
        m[8] = 0f; m[9] = -f0 * s; m[10] = a * c; m[11] = -c
        m[12] = 0f; m[13] = f0 * ty; m[14] = a * tz + b; m[15] = -tz

        val cl = cos(lean) / MARGIN; val sl = sin(lean) / MARGIN // clockwise
        placing[0] = cl; placing[1] = sl; placing[2] = -sl; placing[3] = cl

        rig.headPoint(bones, 0.03f, p); val x0 = project(p, 0); val y0 = project(p, 1)
        rig.headPoint(bones, HAT, p); val x1 = project(p, 0); val y1 = project(p, 1)
        val c1 = cos(lean); val s1 = sin(lean)
        head[0] = x1 * c1 - y1 * s1; head[1] = x1 * s1 + y1 * c1
        head[2] = (atan2(x1 - x0, y0 - y1) + lean) * 180f / PI.toFloat()
    }
    private val p = FloatArray(3)

    /** Position in the drawing, in its sizes from the middle, y down. */
    private fun project(v: FloatArray, axis: Int): Float {
        val m = camera
        val w = m[3] * v[0] + m[7] * v[1] + m[11] * v[2] + m[15]
        return if (axis == 0) (m[0] * v[0] + m[4] * v[1] + m[8] * v[2] + m[12]) / w / 2f
        else -(m[1] * v[0] + m[5] * v[1] + m[9] * v[2] + m[13]) / w / 2f
    }

    companion object {
        private const val FOV = 9f
        /** The picture is this much larger than the square of the drawings, so swinging hair is not cut off. */
        const val MARGIN = 1.18f
        /** Metres shown by the height of the square drawing. Both have the same scale, so Kovaru stays the taller one. */
        private const val TALL_SMALL = 1.78f
        private const val TALL_REAL = 2.02f
        private const val MIDDLE_SMALL = 0.82f
        private const val MIDDLE_REAL = 0.93f
        /** Turned to the side while walking, but still showing the face. */
        private const val WALK_YAW = 1.0f
        private const val CARRY_YAW = 0.80f
        /** Steps are shorter while pushing or carrying. */
        private const val CARRY = 0.7f

        /** Sizes of the drawing that a character gets ahead with one left and one right step. */
        fun way(hero: Hero, small: Boolean, carrying: Boolean, pace: Float = Frame3D.PACE): Float {
            val turned = sin(if (carrying) CARRY_YAW else WALK_YAW); val tall = if (small) TALL_SMALL else TALL_REAL
            val stride = Moves3D.stride(pace * tall / turned) * (if (carrying) CARRY else 1f)
            return Moves3D.cycle(stride, if (small) Rig.legs(hero) else 1f) * turned / tall
        }
        private const val SLEEP_YAW = 0.5f
        /** Metres per second from which on cloth and hair trail no further. */
        private const val FAST = 2.4f
        private const val HIGH = 1.2f
        /** How quickly each joint follows, compared with the whole body. */
        private val LAG = FloatArray(Stance.SIZE) { i ->
            when (i / 3) {
                Stance.SPINE -> 0.95f
                Stance.CHEST, Stance.NECK, Stance.SHOULDER_L, Stance.SHOULDER_R -> 0.90f
                Stance.HEAD, Stance.UPPER_ARM_L, Stance.UPPER_ARM_R -> 0.85f
                Stance.LOWER_ARM_L, Stance.LOWER_ARM_R -> 0.78f
                Stance.HAND_L, Stance.HAND_R -> 0.70f
                else -> 1f
            }
        }
        /** Metres from the head joint to the place where hats sit. */
        private const val HAT = 0.28f
        /** How big a hat is on a head of real proportions, compared with the drawings. */
        const val HAT_REAL = 0.42f
    }
}
