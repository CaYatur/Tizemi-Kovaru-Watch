package com.cayadev.tizemikovaru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.abs

/** The moving 3D bodies: they stay in the picture, where the drawings are, and move without jumps. */
class Actor3DTest {

    private fun model(hero: Hero) = Model3D(ByteBuffer.wrap(File("src/main/assets/3d/${hero.id}.tk3d").readBytes()))

    /** Outline of the finished picture in sizes of the drawing: left, top, right, bottom. */
    private fun outline(m: Model3D, a: Actor3D, small: Boolean): FloatArray {
        val o = floatArrayOf(9f, 9f, -9f, -9f)
        val size = FloatArray(3) { m.box[it + 3] - m.box[it] }
        val v = m.vertices; val c = a.camera; val q = a.placing
        val seen = BooleanArray(m.vertexCount)
        for (d in m.draws) if (d.extra == 0) for (i in d.first until d.first + d.count) seen[m.indices.getShort(i * 2).toInt() and 0xFFFF] = true
        for (i in 0 until m.vertexCount step 2) {
            if (!seen[i]) continue
            val at = i * Model3D.STRIDE + if (small) 6 else 0
            val p = FloatArray(3) { m.box[it] + (v.getShort(at + it * 2).toInt() and 0xFFFF) / 65535f * size[it] }
            val w = FloatArray(3)
            for (k in 0..3) {
                val weight = (v.get(i * Model3D.STRIDE + 20 + k).toInt() and 255) / 255f
                val b = (v.get(i * Model3D.STRIDE + 16 + k).toInt() and 255) * 12
                for (r in 0..2) w[r] += weight * (a.bones[b + r * 4] * p[0] + a.bones[b + r * 4 + 1] * p[1] + a.bones[b + r * 4 + 2] * p[2] + a.bones[b + r * 4 + 3])
            }
            fun clip(r: Int) = c[r] * w[0] + c[4 + r] * w[1] + c[8 + r] * w[2] + c[12 + r]
            val cw = clip(3)
            assertTrue("in front of the lens", clip(2) / cw in -1f..1f)
            val x = (q[0] * clip(0) + q[1] * clip(1)) / cw * Actor3D.MARGIN / 2f
            val y = -(q[2] * clip(0) + q[3] * clip(1)) / cw * Actor3D.MARGIN / 2f
            o[0] = minOf(o[0], x); o[1] = minOf(o[1], y); o[2] = maxOf(o[2], x); o[3] = maxOf(o[3], y)
        }
        return o
    }

    @Test fun `every pose fits into the picture and hats sit on the head`() {
        val edge = Actor3D.MARGIN / 2f
        for (hero in Hero.values()) for (small in listOf(true, false)) {
            val m = model(hero)
            assertTrue(m.joints.size <= 255)
            val a = Actor3D(hero, m)
            for (pose in Pose.values()) for (right in listOf(true, false)) {
                val f = Frame3D().also {
                    it.pose = pose; it.small = small; it.right = right; it.look = if (right) 1f else -1f
                    it.directional = pose in listOf(Pose.WALK1, Pose.PUSH, Pose.GRAB, Pose.FLUNG)
                }
                repeat(40) { a.update(0.033f, f) }
                val o = outline(m, a, small)
                val name = "$hero $pose small=$small right=$right"
                if (System.getenv("SHOW") != null) println(name.padEnd(48) + o.joinToString { "%.2f".format(it) } + "  head " + a.head.joinToString { "%.2f".format(it) } + "  2D %.2f %.2f %.0f".format(Look.head(hero, pose).x, Look.head(hero, pose).y, Look.head(hero, pose).tilt))
                assertTrue("$name ${o.toList()}", o[0] > -edge && o[1] > -edge && o[2] < edge && o[3] < edge)
                assertTrue("$name is too small ${o.toList()}", o[3] - o[1] > 0.42f)
                if (pose == Pose.IDLE) assertEquals("$name stands on the line of the drawings", 0.48f, o[3], 0.04f)
                assertTrue("$name head ${a.head.toList()}", a.head[1] < 0.1f && a.head[1] > o[1] - 0.02f && abs(a.head[0]) < 0.45f)
            }
        }
    }

    @Test fun `dancing and turning are smooth and stay in the picture`() {
        for (hero in Hero.values()) {
            val m = model(hero)
            val a = Actor3D(hero, m)
            val f = Frame3D().also { it.dancing = true }
            var last = FloatArray(0)
            repeat(24 * 15) {
                f.beat = it / 15f
                if (it == 200) f.right = !f.right
                a.update(0.033f, f)
                val now = a.head.copyOf()
                if (last.isNotEmpty()) assertTrue("$hero jumps at beat ${f.beat}", abs(now[0] - last[0]) < 0.06f && abs(now[1] - last[1]) < 0.06f)
                last = now
                if (it % 10 == 0) {
                    val o = outline(m, a, true)
                    assertTrue("$hero beat ${f.beat} ${o.toList()}", o.all { v -> abs(v) < Actor3D.MARGIN / 2f })
                }
            }
        }
    }

    @Test fun `the loops of the watch have no seams`() {
        for (hero in Hero.values()) {
            val m = model(hero)
            val a = Actor3D(hero, m).also { it.blinks = false }
            val film = Film3D(hero, Look.STAGE, true)
            val f = Frame3D()
            for (c in Film3D.Clip.values()) {
                val heads = ArrayList<FloatArray>()
                val bones = ArrayList<FloatArray>()
                repeat(c.frames) { film.pose(c, it, a, f); heads += a.head.copyOf(); bones += a.bones.copyOf() }
                if (c.back || c.frames < 3) continue
                // from the last picture back to the first is a step like any other
                fun step(i: Int, k: Int) = bones[i].indices.maxOf { abs(bones[i][it] - bones[k][it]) }
                val biggest = (1 until c.frames).maxOf { step(it, it - 1) }
                assertTrue("$hero $c: ${step(0, c.frames - 1)} against $biggest", step(0, c.frames - 1) < biggest * 1.4f)
            }
        }
    }
}
