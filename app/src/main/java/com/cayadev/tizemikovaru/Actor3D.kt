package com.cayadev.tizemikovaru

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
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
    /** Big head and short body like the drawings, or the real proportions of the model. */
    var small = true

    fun set(o: Frame3D) {
        pose = o.pose; directional = o.directional; right = o.right; look = o.look; dancing = o.dancing; beat = o.beat
        outfit = o.outfit; small = o.small
    }
}

/**
 * Turns the poses of the 2D simulation into one flowing movement: every joint glides to the next stance,
 * the body turns around instead of flipping, hair and skirt follow. No Android classes.
 */
class Actor3D(val hero: Hero, model: Model3D) {
    private val rig = Rig(model, hero)
    private val now = Stance().also { it.set(Moves3D.stances.getValue(Pose.IDLE)) }
    private val goal = Stance()
    val bones = FloatArray(model.joints.size * 12)
    private var yaw = 0f
    private var lean = 0f
    private var middle = MIDDLE_SMALL
    private var walkPhase = 0f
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
        var rate = 13f
        when {
            f.dancing -> { Moves3D.dance(hero, f.beat, goal); rate = 16f }
            walking -> {
                walkPhase = (walkPhase + dt * WALK_RATE) % (2f * PI.toFloat())
                Moves3D.walk(walkPhase, goal); rate = 24f
            }
            else -> {
                goal.set(Moves3D.stances.getValue(f.pose))
                if (f.pose == Pose.IDLE || f.pose == Pose.BLINK || f.pose == Pose.SIT || f.pose == Pose.SLEEP) Moves3D.idle(hero, time, goal)
                if (f.pose == Pose.WAVE) goal.add(Stance.LOWER_ARM_L, 0f, 0f, 22f * sin(time * 11f)).add(Stance.HAND_L, 0f, 0f, 14f * sin(time * 11f - 0.6f))
                if (f.pose == Pose.HELD || f.pose == Pose.FLUNG) {
                    val k = sin(time * 9f) * 12f
                    goal.add(Stance.UPPER_ARM_L, 0f, 0f, k).add(Stance.UPPER_ARM_R, 0f, 0f, k)
                    goal.v[Stance.FOOT_L + 2] += 0.08f * sin(time * 7f); goal.v[Stance.FOOT_R + 2] -= 0.08f * sin(time * 7f)
                }
            }
        }
        now.mix(goal, 1f - exp(-rate * dt))

        val side = if (f.right) 1f else -1f
        val wantYaw = when {
            f.dancing -> 0.12f * sin(f.beat * PI.toFloat() / 4f)
            walking -> side * 0.95f
            f.directional -> side * 0.80f
            f.pose == Pose.SLEEP -> 0.5f
            else -> 0.10f + f.look * 0.55f
        }
        yaw += (wantYaw - yaw) * (1f - exp(-9f * dt))
        val flying = f.pose == Pose.FLUNG
        lean += ((if (flying) side * -0.60f else 0f) - lean) * (1f - exp(-12f * dt))
        val wantMiddle = when (f.pose) { // so that everything stays inside the square of the drawing
            Pose.SLEEP -> if (f.small) 0.61f else 0.52f
            Pose.HELD -> if (f.small) 0.76f else 0.89f
            Pose.FLUNG -> if (f.small) 0.73f else 0.96f
            Pose.SIT -> if (f.small) 0.78f else 0.86f
            else -> if (f.small) MIDDLE_SMALL else MIDDLE_REAL
        }
        middle += (wantMiddle - middle) * (1f - exp(-12f * dt))

        // the standing pose gets its blinks from the simulation
        if (blinks && f.pose != Pose.IDLE) blink -= dt else blink = 2f
        if (blink < -0.12f) blink = 1.8f + (time * 7.3f) % 2.6f
        eyes = when {
            f.dancing -> if (f.beat.mod(8f) < 2f) Moves3D.Eyes.HAPPY else Moves3D.Eyes.OPEN
            else -> Moves3D.eyes(f.pose)
        }
        if (blink < 0f && (eyes == Moves3D.Eyes.OPEN || eyes == Moves3D.Eyes.SOFT || eyes == Moves3D.Eyes.FOCUS))
            eyes = if (blink < -0.09f || blink > -0.03f) Moves3D.Eyes.HALF else Moves3D.Eyes.CLOSED
        mouth = if (f.dancing) (if (f.beat.mod(4f) < 2f) Moves3D.Mouth.GRIN else Moves3D.Mouth.A) else Moves3D.mouth(f.pose)

        rig.apply(now, yaw)
        rig.physics(dt)
        rig.matrices(f.small, bones)
        look(f)
    }

    /** Lets it come to rest in a pose without showing that; the time stands still. */
    fun settle(seconds: Float, f: Frame3D) {
        val t = time
        repeat((seconds / 0.033f).toInt()) { update(0.033f, f); time = t }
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
        private const val WALK_RATE = 14f
        /** Metres from the head joint to the place where hats sit. */
        private const val HAT = 0.28f
        /** How big a hat is on a head of real proportions, compared with the drawings. */
        const val HAT_REAL = 0.42f
    }
}
