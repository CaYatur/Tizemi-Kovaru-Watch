package com.cayadev.tizemikovaru

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A character model as it is stored in assets/3d: the author's own model with fewer triangles.
 * Everything is in metres; the vertices stay in [data] just as the graphics card wants them.
 */
class Model3D(bytes: ByteBuffer) {
    class Joint(
        val name: String, val parent: Int, val p: FloatArray, val q: FloatArray, val l: FloatArray, val lp: FloatArray,
        /** Thickness and length of this bone in the small-body proportions of the 2D drawings. */
        val sx: Float, val sy: Float, val inverse: FloatArray
    )
    class Draw(val material: Int, val extra: Int, val first: Int, val count: Int)

    val joints: Array<Joint>
    val draws: List<Draw>
    val vertexCount: Int
    val indexCount: Int
    /** Lowest and highest corner of all positions; the stored ones are fractions of this box. */
    val box = FloatArray(6)
    val vertices: ByteBuffer
    val indices: ByteBuffer
    private val byName: Map<String, Int>

    init {
        val b = bytes.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        require(b.int == 0x44334B54 && b.int == 1) { "not a character model" } // "TK3D", version 1
        val nj = b.int
        vertexCount = b.int
        indexCount = b.int
        val nd = b.int
        for (i in 0 until 6) box[i] = b.float
        fun floats(n: Int) = FloatArray(n) { b.float }
        joints = Array(nj) {
            val name = String(ByteArray(b.get().toInt()).also { a -> b.get(a) })
            val parent = (b.get().toInt() and 255).let { p -> if (p == 255) -1 else p }
            Joint(name, parent, floats(3), floats(4), floats(4), floats(3), b.float, b.float, floats(16))
        }
        draws = List(nd) { Draw(b.get().toInt(), b.get().toInt(), b.int, b.int) }
        b.position((b.position() + 3) / 4 * 4)
        vertices = slice(b, vertexCount * STRIDE)
        indices = slice(b, indexCount * 2)
        byName = joints.withIndex().associate { it.value.name to it.index }
    }

    private fun slice(b: ByteBuffer, size: Int): ByteBuffer {
        val s = b.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        s.limit(b.position() + size)
        b.position(b.position() + size)
        return s.slice().order(ByteOrder.LITTLE_ENDIAN)
    }

    fun joint(name: String): Int = byName[name] ?: -1

    companion object {
        const val STRIDE = 32
        val MATERIALS = listOf("agiz", "ten", "siyah", "sort", "kirmizi", "beyaz", "orgu", "metal", "isik", "cam", "goz", "hair")
        /** Parts that belong to one outfit only: cat ears, ribbon, visor. */
        val EXTRAS = listOf("", "kulak", "kurdele", "vizor")
    }
}

/**
 * What a body does: angles in degrees around the model's own axes (x to its left, y up, z to the front),
 * relative to the parent bone, plus where the feet stand. The same notation as in the author's model code,
 * so its movements can be used as they are; any two of these can be blended.
 */
class Stance {
    val v = FloatArray(SIZE)

    fun clear() = v.fill(0f)
    fun set(o: Stance) = System.arraycopy(o.v, 0, v, 0, SIZE)
    fun mix(o: Stance, k: Float) { for (i in 0 until SIZE) v[i] += (o.v[i] - v[i]) * k }

    fun bone(i: Int, x: Float, y: Float, z: Float): Stance { v[i * 3] = x; v[i * 3 + 1] = y; v[i * 3 + 2] = z; return this }
    fun add(i: Int, x: Float, y: Float, z: Float): Stance { v[i * 3] += x; v[i * 3 + 1] += y; v[i * 3 + 2] += z; return this }
    /** Moves a bone part of the way ([k] 0..1) to these angles. */
    fun toward(i: Int, x: Float, y: Float, z: Float, k: Float): Stance {
        v[i * 3] += (x - v[i * 3]) * k; v[i * 3 + 1] += (y - v[i * 3 + 1]) * k; v[i * 3 + 2] += (z - v[i * 3 + 2]) * k; return this
    }
    fun hip(x: Float, y: Float, z: Float): Stance { v[HIP] = x; v[HIP + 1] = y; v[HIP + 2] = z; return this }
    /** Offset of a foot from where it stands at rest, the direction it points to and the raised heel. */
    fun footL(x: Float, y: Float, z: Float, yaw: Float, heel: Float = 0f) = foot(FOOT_L, x, y, z, yaw, heel)
    fun footR(x: Float, y: Float, z: Float, yaw: Float, heel: Float = 0f) = foot(FOOT_R, x, y, z, yaw, heel)
    private fun foot(o: Int, x: Float, y: Float, z: Float, yaw: Float, heel: Float): Stance {
        v[o] = x; v[o + 1] = y; v[o + 2] = z; v[o + 3] = yaw; v[o + 4] = heel; return this
    }
    /** 0 = open hand, 1 = fist. */
    fun fists(l: Float, r: Float): Stance { v[FIST] = l; v[FIST + 1] = r; return this }

    companion object {
        // the bones that the movements use
        const val HIPS = 0; const val SPINE = 1; const val CHEST = 2; const val NECK = 3; const val HEAD = 4
        const val SHOULDER_L = 5; const val UPPER_ARM_L = 6; const val LOWER_ARM_L = 7; const val HAND_L = 8
        const val SHOULDER_R = 9; const val UPPER_ARM_R = 10; const val LOWER_ARM_R = 11; const val HAND_R = 12
        val BONES = arrayOf(
            "hips", "spine", "chest", "neck", "head", "shoulderL", "upperArmL", "lowerArmL", "handL",
            "shoulderR", "upperArmR", "lowerArmR", "handR"
        )
        const val HIP = 39
        const val FOOT_L = 42
        const val FOOT_R = 47
        const val FIST = 52
        const val SIZE = 54
    }
}

/**
 * Turns a [Stance] into the matrices of all bones: legs that keep the feet where they stand, curled fingers,
 * and hair and skirt on springs. A port of the author's model code (kovaru.js / tizemi.js, MIT).
 * No Android classes: checked against the original in the unit tests.
 */
class Rig(val model: Model3D, private val hero: Hero) {
    private val n = model.joints.size
    private val local = Array(n) { model.joints[it].l.copyOf() }
    private val wq = Array(n) { FloatArray(4) }
    private val wp = Array(n) { FloatArray(3) }
    private val rq = floatArrayOf(0f, 0f, 0f, 1f) // the whole body turned around its vertical axis

    private val used = IntArray(13) { model.joint(Stance.BONES[it]) }
    private val toes = intArrayOf(model.joint("toesL"), model.joint("toesR"))
    private val springy = BooleanArray(n) { i -> model.joints[i].name.let { it.startsWith("kuyruk") || it.startsWith("sacYan") || it.startsWith("etek") } }

    /** [curl]: how much of [full] degrees this finger bends at fist 1; the little finger bends most. */
    private class Finger(val joint: Int, val side: Int, val axis: FloatArray, val curl: Float, val full: Float)
    private val fingers = ArrayList<Finger>()

    private class Spring(
        val joint: Int, val rest: FloatArray, val len: Float, val k: Float, val d: Float, val g: Float,
        /** Position in its chain, and for the skirt which chain. */
        val level: Int, val panel: Int, val hair: Boolean
    ) {
        val cur = FloatArray(3); val prev = FloatArray(3); val goal = FloatArray(3)
        var alive = false
    }
    private val springs = ArrayList<Spring>()
    private val skirt = Array(2) { arrayOfNulls<Spring>(8) }
    private val legRadius = if (hero == Hero.KOVARU) 0.100f else 0.084f

    // scratch
    private val a = FloatArray(4); private val b = FloatArray(4); private val c = FloatArray(4); private val d = FloatArray(4)
    private val v0 = FloatArray(3); private val v1 = FloatArray(3); private val v2 = FloatArray(3); private val v3 = FloatArray(3)

    init {
        for ((s, side) in listOf("L", "R").withIndex()) {
            val hand = model.joints[model.joint("hand$side")].p
            val mid = model.joints[model.joint("middle1$side")].p
            val along = floatArrayOf(mid[0] - hand[0], mid[1] - hand[1], mid[2] - hand[2]).also(::norm)
            val across = floatArrayOf(-along[0] * along[2], -along[1] * along[2], 1f - along[2] * along[2]).also(::norm)
            val sign = if (s == 0) -1f else 1f
            for ((f, much) in listOf("index" to 0.70f, "middle" to 0.95f, "ring" to 1.12f, "little" to 1.26f)) for (k in 1..3)
                fingers.add(Finger(model.joint("$f$k$side"), s, FloatArray(3) { across[it] * sign }, much, if (k == 1) 72f else if (k == 2) 92f else 60f))
            val ax = FloatArray(3) { across[it] * 0.55f - along[it] }.also(::norm)
            for (k in 1..3) fingers.add(Finger(model.joint("thumb$k$side"), s, FloatArray(3) { ax[it] * sign }, 1f, if (k == 1) 40f else 38f))
        }
        fun chain(names: List<String>, k: Float, d: Float, g: Float, panel: Int, hair: Boolean) = names.forEachIndexed { i, name ->
            val j = model.joints[model.joint(name)]
            val rest = if (i + 1 < names.size) { val t = model.joints[model.joint(names[i + 1])].p; FloatArray(3) { t[it] - j.p[it] } }
            else { val before = model.joints[model.joint(names[max(i - 1, 0)])].p; FloatArray(3) { (j.p[it] - before[it]) * 0.9f } }
            val len = max(0.02f, length(rest))
            springs.add(Spring(model.joint(name), rest.also(::norm), len, k * (1f - 0.55f * i / names.size), d, g, i, panel, hair)
                .also { if (panel >= 0) skirt[i][panel] = it })
        }
        val tizemi = hero == Hero.TIZEMI
        if (tizemi) {
            // a model without a ponytail has none of these
            chain((1..7).map { "kuyruk$it" }.filter { model.joint(it) >= 0 }, 26f, 13f, 9f, -1, true)
            chain(listOf("sacYan1L", "sacYan2L"), 60f, 16f, 3f, -1, false)
            chain(listOf("sacYan1R", "sacYan2R"), 60f, 16f, 3f, -1, false)
        }
        for (i in 0 until 8) chain(listOf("etek${i + 1}a", "etek${i + 1}b"), if (tizemi) 95f else 62f, if (tizemi) 20f else 15f, if (tizemi) 2.5f else 4f, i, false)
    }

    // ---------------------------------------------------------------- pose

    fun apply(s: Stance, yaw: Float) {
        axisAngle(0f, 1f, 0f, yaw, rq)
        for (i in 0 until n) if (!springy[i]) turn(i, 0f, 0f, 0f)
        for (i in used.indices) turn(used[i], s.v[i * 3], s.v[i * 3 + 1], s.v[i * 3 + 2])
        for (f in fingers) {
            val deg = min(1f, s.v[Stance.FIST + f.side] * f.curl) * f.full
            axisAngle(f.axis[0], f.axis[1], f.axis[2], deg * RAD, a)
            around(f.joint, a)
        }
        forward(s)
        leg(0, s, Stance.FOOT_L)
        leg(1, s, Stance.FOOT_R)
        forward(s)
    }

    /** Turns a bone by angles given in the axes of the whole model. */
    private fun turn(i: Int, x: Float, y: Float, z: Float) {
        eulerYZX(x * RAD, y * RAD, z * RAD, a)
        around(i, a)
    }

    private fun around(i: Int, q: FloatArray) {
        val j = model.joints[i]
        if (j.parent >= 0) {
            val p = model.joints[j.parent].q
            conj(p, b); mul(b, q, c); mul(c, p, d); mul(d, j.l, local[i])
        } else mul(q, j.l, local[i])
    }

    private fun forward(s: Stance) {
        for (i in 0 until n) {
            val j = model.joints[i]
            if (j.parent < 0) {
                mul(rq, local[i], wq[i])
                v0[0] = j.lp[0] + s.v[Stance.HIP]; v0[1] = j.lp[1] + s.v[Stance.HIP + 1]; v0[2] = j.lp[2] + s.v[Stance.HIP + 2]
                rotate(rq, v0, wp[i])
            } else {
                mul(wq[j.parent], local[i], wq[i])
                place(i)
            }
        }
    }

    private fun place(i: Int) {
        val j = model.joints[i]
        rotate(wq[j.parent], j.lp, v0)
        val p = wp[j.parent]
        wp[i][0] = p[0] + v0[0]; wp[i][1] = p[1] + v0[1]; wp[i][2] = p[2] + v0[2]
    }

    /** Sets where a bone points in the world and stores what that means relative to its parent. */
    private fun setWorld(i: Int, q: FloatArray) {
        conj(wq[model.joints[i].parent], b); mul(b, q, local[i])
        System.arraycopy(q, 0, wq[i], 0, 4)
    }

    private val upper = intArrayOf(model.joint("upperLegL"), model.joint("upperLegR"))
    private val lower = intArrayOf(model.joint("lowerLegL"), model.joint("lowerLegR"))
    private val foot = intArrayOf(model.joint("footL"), model.joint("footR"))

    /** Two-bone leg: the foot stays where it stands, the knee points to the front. */
    private fun leg(s: Int, st: Stance, at: Int) {
        val u = model.joints[upper[s]]; val l = model.joints[lower[s]]; val f = model.joints[foot[s]]
        val hip = wp[upper[s]]
        val target = FloatArray(3)
        v0[0] = f.p[0] + st.v[at]; v0[1] = f.p[1] + st.v[at + 1]; v0[2] = f.p[2] + st.v[at + 2]
        rotate(rq, v0, target)
        val l1 = dist(l.p, u.p); val l2 = dist(f.p, l.p)
        val dir = FloatArray(3) { target[it] - hip[it] }
        val far = min(length(dir), (l1 + l2) * 0.9995f)
        norm(dir)
        val yaw = st.v[at + 3] * RAD; val heel = st.v[at + 4]
        v0[0] = sin(yaw * 0.8f) + (if (s == 0) 0.10f else -0.10f); v0[1] = 0f; v0[2] = cos(yaw * 0.8f)
        val pole = FloatArray(3)
        rotate(rq, v0, pole)
        val k = dot(pole, dir)
        for (i in 0..2) pole[i] -= dir[i] * k
        norm(pole)
        val ca = (l1 * l1 + far * far - l2 * l2) / (2f * l1 * far)
        val sa = sqrt(max(0f, 1f - ca * ca))
        val knee = FloatArray(3) { hip[it] + dir[it] * l1 * ca + pole[it] * l1 * sa }
        val ankle = FloatArray(3) { hip[it] + dir[it] * far }
        aim(upper[s], hip, knee, u, l, pole)
        place(lower[s])
        aim(lower[s], knee, ankle, l, f, pole)
        place(foot[s])
        eulerYXZ(heel * RAD, yaw, 0f, a)
        mul(rq, a, c); mul(c, f.q, d)
        setWorld(foot[s], d.copyOf())
        turn(toes[s], -heel * 0.8f, 0f, 0f)
    }

    private fun aim(i: Int, from: FloatArray, to: FloatArray, start: Model3D.Joint, end: Model3D.Joint, pole: FloatArray) {
        val rd = FloatArray(3) { end.p[it] - start.p[it] }.also(::norm)
        val nd = FloatArray(3) { to[it] - from[it] }.also(::norm)
        val nx = FloatArray(3); cross(nd, pole, nx); norm(nx); for (k in 0..2) nx[k] = -nx[k]
        val rx = FloatArray(3); cross(rd, FRONT, rx); norm(rx); for (k in 0..2) rx[k] = -rx[k]
        basis(nd, nx, a); basis(rd, rx, b)
        conj(b, c); mul(a, c, d); mul(d, start.q, a)
        setWorld(i, a.copyOf())
    }

    /** Rotation whose y axis is [y] and whose x axis is as close to [x] as possible. */
    private fun basis(y: FloatArray, x: FloatArray, out: FloatArray) {
        cross(x, y, v1); norm(v1) // z
        cross(y, v1, v2); norm(v2) // x
        fromMatrix(v2[0], y[0], v1[0], v2[1], y[1], v1[1], v2[2], y[2], v1[2], out)
    }

    // ---------------------------------------------------------------- hair and skirt

    /** Forgets how hair and skirt moved, for example after a jump to another place. */
    fun settle() { for (s in springs) s.alive = false }

    fun physics(seconds: Float) {
        val dt = min(seconds, 0.05f)
        if (dt <= 0f) return
        val steps = max(1, ceil(dt / 0.0125f).toInt())
        val h = dt / steps
        val neck = wp[model.joint("neck")]; val spine = wp[used[1]]; val head = wp[used[4]]
        val crown = floatArrayOf(head[0], head[1] + 0.09f, head[2])
        if (hero == Hero.TIZEMI) swing()
        repeat(steps) {
            if (skirt[0][0]!!.alive) for (row in skirt) {
                // neighbouring panels pull each other along
                for (m in 0..7) for (k in 0..2) delta[m * 3 + k] = row[m]!!.cur[k] - row[m]!!.goal[k]
                for (m in 0..7) for (k in 0..2)
                    row[m]!!.cur[k] += -0.3f * delta[m * 3 + k] + 0.15f * delta[(m + 7) % 8 * 3 + k] + 0.15f * delta[(m + 1) % 8 * 3 + k]
            }
            for (s in springs) {
                val j = model.joints[s.joint]
                val p = j.parent
                place(s.joint)
                val o = wp[s.joint]
                conj(model.joints[p].q, b); mul(wq[p], b, a) // how the parent is turned compared with its rest
                rotate(a, s.rest, v1)
                if (s.panel >= 0 && s.level == 0 && hero == Hero.TIZEMI) rotate(swing[s.panel], v1, v3) else System.arraycopy(v1, 0, v3, 0, 3)
                for (k in 0..2) s.goal[k] = o[k] + v3[k] * s.len
                if (!s.alive || dist(s.cur, s.goal) > 0.9f) {
                    System.arraycopy(s.goal, 0, s.cur, 0, 3); System.arraycopy(s.goal, 0, s.prev, 0, 3); s.alive = true
                }
                val keep = exp(-s.d * h); val pull = min(1f, s.k * h * h * 9f)
                for (k in 0..2) {
                    val move = (s.cur[k] - s.prev[k]) * keep
                    s.prev[k] = s.cur[k]
                    s.cur[k] += move
                    s.cur[k] += (s.goal[k] - s.cur[k]) * pull
                }
                s.cur[1] -= s.g * h * h
                hold(s, o)
                if (s.panel >= 0) {
                    val r = if (s.level == 1) legRadius * 1.24f else legRadius
                    push(s, wp[upper[0]], wp[lower[0]], r); push(s, wp[upper[1]], wp[lower[1]], r)
                    hold(s, o)
                } else if (s.hair) {
                    push(s, spine, neck, 0.150f); push(s, wp[used[6]], wp[used[7]], 0.055f); push(s, head, crown, 0.115f)
                    hold(s, o)
                }
                if (s.panel < 0) near(s, o, if (s.hair) 0.15f else 0.93f)
                for (k in 0..2) v2[k] = s.cur[k] - o[k]
                norm(v2)
                fromTo(v1, v2, c)
                mul(c, a, d); mul(d, j.q, a)
                setWorld(s.joint, a)
            }
        }
    }
    private val delta = FloatArray(24)

    private val swing = Array(8) { floatArrayOf(0f, 0f, 0f, 1f) }
    /** How far each thigh is raised, 0 hanging to 1 sitting. The skirt and the stocking follow it. */
    val raise = FloatArray(2)

    /** The skirt lies on a raised thigh instead of hanging through it. */
    private fun swing() {
        conj(model.joints[used[0]].q, b); mul(wq[used[0]], b, d) // how the hips are turned
        val down = FloatArray(3); rotate(d, floatArrayOf(0f, -1f, 0f), down)
        val thigh = Array(2) { s -> FloatArray(3) { wp[lower[s]][it] - wp[upper[s]][it] }.also(::norm) }
        for (i in 0..7) {
            val at = model.joints[skirt[0][i]!!.joint].p; val hip = model.joints[used[0]].p
            val out = floatArrayOf(at[0] - hip[0], 0f, at[2] - hip[2]).also(::norm)
            val side = out[0]
            rotate(d, out, v0)
            val sum = FloatArray(3)
            for (s in 0..1) {
                val t = thigh[s]
                val c0 = dot(t, down).coerceIn(-1f, 1f)
                val forward = FloatArray(3) { t[it] - down[it] * c0 }
                if (length(forward) < 1e-4f) continue
                norm(forward)
                val angle = acos(c0)
                val much = min(0.5f, max(0f, angle - 0.3f)) * smooth(0.35f, 0.8f, angle) * smooth(-0.25f, 0.65f, dot(forward, v0)) * smooth(-0.55f, 0.55f, if (s == 0) side else -side)
                val axis = FloatArray(3); cross(down, t, axis); norm(axis)
                for (k in 0..2) sum[k] += axis[k] * much
            }
            val l = length(sum)
            if (l < 1e-5f) { swing[i][0] = 0f; swing[i][1] = 0f; swing[i][2] = 0f; swing[i][3] = 1f }
            else axisAngle(sum[0] / l, sum[1] / l, sum[2] / l, l, swing[i])
        }
        for (s in 0..1) raise[s] = smooth(0.3f, 1.2f, acos(dot(thigh[s], down).coerceIn(-1f, 1f)))
    }

    private fun hold(s: Spring, o: FloatArray) {
        for (k in 0..2) v3[k] = s.cur[k] - o[k]
        norm(v3)
        for (k in 0..2) s.cur[k] = o[k] + v3[k] * s.len
    }

    /** Keeps a lock within a cone around where it hangs ([least] is the cosine), so that a jump does not throw it into the face. */
    private fun near(s: Spring, o: FloatArray, least: Float) {
        for (k in 0..2) v3[k] = s.cur[k] - o[k]
        norm(v3)
        val c0 = dot(v3, v1)
        if (c0 >= least) return
        for (k in 0..2) v3[k] -= v1[k] * c0
        norm(v3)
        val side = sqrt(1f - least * least)
        for (k in 0..2) { s.cur[k] = o[k] + (v1[k] * least + v3[k] * side) * s.len; s.prev[k] += (s.cur[k] - s.prev[k]) * 0.3f }
    }

    /** Pushes a hair or skirt point out of the capsule between two joints. */
    private fun push(s: Spring, p0: FloatArray, p1: FloatArray, r: Float) {
        val x = p1[0] - p0[0]; val y = p1[1] - p0[1]; val z = p1[2] - p0[2]
        val u = (((s.cur[0] - p0[0]) * x + (s.cur[1] - p0[1]) * y + (s.cur[2] - p0[2]) * z) / (x * x + y * y + z * z + 1e-9f)).coerceIn(0f, 1f)
        val cx = p0[0] + x * u; val cy = p0[1] + y * u; val cz = p0[2] + z * u
        val ex = s.cur[0] - cx; val ey = s.cur[1] - cy; val ez = s.cur[2] - cz
        val l = sqrt(ex * ex + ey * ey + ez * ez)
        if (l >= r) return
        val k = r / (l + 1e-6f)
        s.cur[0] = cx + ex * k; s.cur[1] = cy + ey * k; s.cur[2] = cz + ez * k
    }

    // ---------------------------------------------------------------- result

    private val sp = Array(n) { FloatArray(3) }

    /** Height above the ground while jumping; the small body otherwise always stands on its lower foot. */
    var jump = 0f

    /**
     * Three rows of four numbers per bone. [small]: the proportions of the 2D drawings (big head, short legs)
     * instead of the model's own; bones only get thicker and shorter, nothing is bent.
     */
    fun matrices(small: Boolean, out: FloatArray) {
        var ground = 0f
        if (small) {
            for (i in 0 until n) {
                val j = model.joints[i]
                if (j.parent < 0) { System.arraycopy(wp[i], 0, sp[i], 0, 3); continue }
                val p = model.joints[j.parent]
                v0[0] = j.lp[0] * p.sx; v0[1] = j.lp[1] * p.sy; v0[2] = j.lp[2] * p.sx
                rotate(wq[j.parent], v0, sp[i])
                for (k in 0..2) sp[i][k] += sp[j.parent][k]
            }
            ground = min(sp[foot[0]][1] - model.joints[foot[0]].p[1] * model.joints[foot[0]].sx, sp[foot[1]][1] - model.joints[foot[1]].p[1] * model.joints[foot[1]].sx) - jump
        }
        for (i in 0 until n) {
            val j = model.joints[i]
            val q = wq[i]
            val x = q[0]; val y = q[1]; val z = q[2]; val w = q[3]
            val sx = if (small) j.sx else 1f; val sy = if (small) j.sy else 1f
            val p = if (small) sp[i] else wp[i]
            val m00 = (1 - 2 * (y * y + z * z)) * sx; val m01 = 2 * (x * y - z * w) * sy; val m02 = 2 * (x * z + y * w) * sx
            val m10 = 2 * (x * y + z * w) * sx; val m11 = (1 - 2 * (x * x + z * z)) * sy; val m12 = 2 * (y * z - x * w) * sx
            val m20 = 2 * (x * z - y * w) * sx; val m21 = 2 * (y * z + x * w) * sy; val m22 = (1 - 2 * (x * x + y * y)) * sx
            val v = j.inverse // columns
            for (col in 0..3) {
                val a0 = v[col * 4]; val a1 = v[col * 4 + 1]; val a2 = v[col * 4 + 2]
                val t = if (col == 3) 1f else 0f
                out[i * 12 + col] = m00 * a0 + m01 * a1 + m02 * a2 + p[0] * t
                out[i * 12 + 4 + col] = m10 * a0 + m11 * a1 + m12 * a2 + (p[1] - ground) * t
                out[i * 12 + 8 + col] = m20 * a0 + m21 * a1 + m22 * a2 + p[2] * t
            }
        }
    }

    /** Where a point [up] metres above the head joint is now, from the matrices of [matrices]. */
    fun headPoint(m: FloatArray, up: Float, out: FloatArray) {
        val i = used[4]; val p = model.joints[i].p
        for (r in 0..2) out[r] = m[i * 12 + r * 4] * p[0] + m[i * 12 + r * 4 + 1] * (p[1] + up) + m[i * 12 + r * 4 + 2] * p[2] + m[i * 12 + r * 4 + 3]
    }

    companion object {
        /** How far a foot of the small body gets compared with one of the model's own proportions. */
        fun legs(hero: Hero) = if (hero == Hero.KOVARU) 0.48f else 0.59f
        private const val RAD = (Math.PI / 180).toFloat()
        private val FRONT = floatArrayOf(0f, 0f, 1f)
        fun smooth(a: Float, b: Float, v: Float): Float { val x = ((v - a) / (b - a)).coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
        fun mul(p: FloatArray, q: FloatArray, o: FloatArray) {
            val x = p[3] * q[0] + p[0] * q[3] + p[1] * q[2] - p[2] * q[1]
            val y = p[3] * q[1] + p[1] * q[3] + p[2] * q[0] - p[0] * q[2]
            val z = p[3] * q[2] + p[2] * q[3] + p[0] * q[1] - p[1] * q[0]
            val w = p[3] * q[3] - p[0] * q[0] - p[1] * q[1] - p[2] * q[2]
            o[0] = x; o[1] = y; o[2] = z; o[3] = w
        }
        fun conj(q: FloatArray, o: FloatArray) { o[0] = -q[0]; o[1] = -q[1]; o[2] = -q[2]; o[3] = q[3] }
        fun rotate(q: FloatArray, v: FloatArray, o: FloatArray) {
            val tx = 2 * (q[1] * v[2] - q[2] * v[1]); val ty = 2 * (q[2] * v[0] - q[0] * v[2]); val tz = 2 * (q[0] * v[1] - q[1] * v[0])
            val x = v[0] + q[3] * tx + q[1] * tz - q[2] * ty
            val y = v[1] + q[3] * ty + q[2] * tx - q[0] * tz
            val z = v[2] + q[3] * tz + q[0] * ty - q[1] * tx
            o[0] = x; o[1] = y; o[2] = z
        }
        fun axisAngle(x: Float, y: Float, z: Float, r: Float, o: FloatArray) {
            val s = sin(r / 2); o[0] = x * s; o[1] = y * s; o[2] = z * s; o[3] = cos(r / 2)
        }
        private fun eulerYZX(x: Float, y: Float, z: Float, o: FloatArray) {
            val c1 = cos(x / 2); val c2 = cos(y / 2); val c3 = cos(z / 2); val s1 = sin(x / 2); val s2 = sin(y / 2); val s3 = sin(z / 2)
            o[0] = s1 * c2 * c3 + c1 * s2 * s3; o[1] = c1 * s2 * c3 + s1 * c2 * s3; o[2] = c1 * c2 * s3 - s1 * s2 * c3; o[3] = c1 * c2 * c3 - s1 * s2 * s3
        }
        private fun eulerYXZ(x: Float, y: Float, z: Float, o: FloatArray) {
            val c1 = cos(x / 2); val c2 = cos(y / 2); val c3 = cos(z / 2); val s1 = sin(x / 2); val s2 = sin(y / 2); val s3 = sin(z / 2)
            o[0] = s1 * c2 * c3 + c1 * s2 * s3; o[1] = c1 * s2 * c3 - s1 * c2 * s3; o[2] = c1 * c2 * s3 - s1 * s2 * c3; o[3] = c1 * c2 * c3 + s1 * s2 * s3
        }
        private fun fromTo(u: FloatArray, v: FloatArray, o: FloatArray) {
            var r = dot(u, v) + 1f
            if (r < 1e-6f) {
                r = 0f
                if (abs(u[0]) > abs(u[2])) { o[0] = -u[1]; o[1] = u[0]; o[2] = 0f } else { o[0] = 0f; o[1] = -u[2]; o[2] = u[1] }
            } else {
                o[0] = u[1] * v[2] - u[2] * v[1]; o[1] = u[2] * v[0] - u[0] * v[2]; o[2] = u[0] * v[1] - u[1] * v[0]
            }
            o[3] = r
            val l = 1f / sqrt(o[0] * o[0] + o[1] * o[1] + o[2] * o[2] + r * r)
            for (i in 0..3) o[i] *= l
        }
        private fun fromMatrix(
            m11: Float, m12: Float, m13: Float, m21: Float, m22: Float, m23: Float, m31: Float, m32: Float, m33: Float, o: FloatArray
        ) {
            val t = m11 + m22 + m33
            if (t > 0f) {
                val s = 0.5f / sqrt(t + 1f)
                o[3] = 0.25f / s; o[0] = (m32 - m23) * s; o[1] = (m13 - m31) * s; o[2] = (m21 - m12) * s
            } else if (m11 > m22 && m11 > m33) {
                val s = 2f * sqrt(1f + m11 - m22 - m33)
                o[3] = (m32 - m23) / s; o[0] = 0.25f * s; o[1] = (m12 + m21) / s; o[2] = (m13 + m31) / s
            } else if (m22 > m33) {
                val s = 2f * sqrt(1f + m22 - m11 - m33)
                o[3] = (m13 - m31) / s; o[0] = (m12 + m21) / s; o[1] = 0.25f * s; o[2] = (m23 + m32) / s
            } else {
                val s = 2f * sqrt(1f + m33 - m11 - m22)
                o[3] = (m21 - m12) / s; o[0] = (m13 + m31) / s; o[1] = (m23 + m32) / s; o[2] = 0.25f * s
            }
        }
        private fun dot(u: FloatArray, v: FloatArray) = u[0] * v[0] + u[1] * v[1] + u[2] * v[2]
        private fun cross(u: FloatArray, v: FloatArray, o: FloatArray) {
            val x = u[1] * v[2] - u[2] * v[1]; val y = u[2] * v[0] - u[0] * v[2]; val z = u[0] * v[1] - u[1] * v[0]
            o[0] = x; o[1] = y; o[2] = z
        }
        private fun length(v: FloatArray) = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        private fun norm(v: FloatArray) { val l = length(v); if (l > 1e-12f) for (i in 0..2) v[i] /= l }
        private fun dist(u: FloatArray, v: FloatArray): Float { val x = u[0] - v[0]; val y = u[1] - v[1]; val z = u[2] - v[2]; return sqrt(x * x + y * y + z * z) }
    }
}
