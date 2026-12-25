package com.cayadev.tizemikovaru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** The Kotlin skeleton against matrices written by the author's own JavaScript code for the same stances. */
class RigTest {

    private fun model(hero: Hero) = Model3D(ByteBuffer.wrap(File("src/main/assets/3d/${hero.id}.tk3d").readBytes()))
    private val poses = mapOf("y_idle" to Pose.IDLE, "y_walk1" to Pose.WALK1, "y_sit" to Pose.SIT, "y_held" to Pose.HELD, "y_sleep" to Pose.SLEEP)

    /** The sitting pose of the drawings, with which the original was asked; the 3D body sits a little differently. */
    private val sit = Stance().hip(0f, -0.27f, -0.06f).bone(Stance.HIPS, -4f, 2f, 0f).bone(Stance.SPINE, 4f, 0f, 0f).bone(Stance.CHEST, -3f, 0f, 0f).bone(Stance.HEAD, 2f, -8f, -5f)
        .bone(Stance.UPPER_ARM_L, 8f, 0f, -6f).bone(Stance.LOWER_ARM_L, -16f, 0f, -2f).bone(Stance.UPPER_ARM_R, 8f, 0f, 6f).bone(Stance.LOWER_ARM_R, -16f, 0f, 2f)
        .footL(0f, 0.04f, 0.36f, 8f, -4f).footR(0f, 0f, 0.27f, -8f, 6f).fists(0.2f, 0.2f)

    @Test fun `every bone is where the original puts it`() {
        for (hero in Hero.values()) {
            val m = model(hero)
            val b = ByteBuffer.wrap(File("src/test/resources/${hero.id}-kemik.bin").readBytes()).order(ByteOrder.LITTLE_ENDIAN)
            repeat(b.int) {
                val name = String(ByteArray(b.get().toInt()).also { a -> b.get(a) })
                val physics = b.get().toInt() == 1
                val yaw = b.float
                val real = FloatArray(m.joints.size * 16) { b.float }
                val small = FloatArray(m.joints.size * 16) { b.float }
                val rig = Rig(m, hero)
                fun stance(n: String) = if (n == "y_sit") sit else Moves3D.stances.getValue(poses.getValue(n))
                if ('>' in name) { // from one pose to another while turning, in the middle of the swing
                    val (from, to) = name.split('>')
                    rig.apply(stance(from), 0.2f); repeat(20) { rig.physics(1f / 60f) }
                    for (k in 1..14) { rig.apply(stance(to), 0.2f + 0.04f * k); rig.physics(1f / 60f) }
                } else {
                    rig.apply(stance(name), yaw)
                    if (physics) repeat(40) { rig.physics(1f / 60f) }
                }
                val out = FloatArray(m.joints.size * 12)
                for ((want, chibi) in listOf(real to false, small to true)) {
                    rig.matrices(chibi, out)
                    for ((i, j) in m.joints.withIndex()) {
                        val loose = listOf("etek", "kuyruk", "sac", "mont").any { a -> j.name.startsWith(a) }
                        if (loose && !physics) continue
                        // Tizemi's skirt lies on a raised thigh here; in the original the thigh goes through it
                        if (hero == Hero.TIZEMI && j.name.startsWith("etek") && name != "y_idle") continue
                        // the side locks are kept closer to the face here
                        if ('>' in name && (j.name.startsWith("sacYan") || j.name.startsWith("kuyruk"))) continue
                        for (r in 0..2) for (c in 0..3)
                            assertEquals("$hero $name ${j.name} small=$chibi [$r,$c]", want[i * 16 + c * 4 + r], out[i * 12 + r * 4 + c], if (loose) 0.01f else 0.002f)
                    }
                }
            }
        }
    }

    @Test fun `the models are complete and light enough`() {
        for (hero in Hero.values()) {
            val m = model(hero)
            assertTrue(m.indexCount / 3 in 40_000..80_000)
            assertEquals(m.indexCount, m.draws.sumOf { it.count })
            val top = (0 until m.indexCount).maxOf { m.indices.getShort(it * 2).toInt() and 0xFFFF }
            assertEquals(m.vertexCount - 1, top)
            for (d in m.draws) assertTrue(d.material in Model3D.MATERIALS.indices && d.extra in Model3D.EXTRAS.indices)
        }
    }

    @Test fun `hair and skirt come to rest and never blow up`() {
        for (hero in Hero.values()) {
            val m = model(hero)
            val rig = Rig(m, hero)
            val s = Stance()
            val out = FloatArray(m.joints.size * 12)
            repeat(900) {
                s.mix(Moves3D.stances.getValue(Pose.values()[it / 20 % Pose.values().size]), 0.3f)
                rig.apply(s, (it % 60 - 30) / 8f)
                rig.physics(if (it % 50 == 0) 1f else 0.033f)
                rig.matrices(it % 2 == 0, out)
                for (v in out) assertTrue("$hero frame $it: $v", v.isFinite() && abs(v) < 12f)
            }
        }
    }

    @Test fun `what hangs loose trails behind a moving body and stays where it belongs`() {
        for (hero in Hero.values()) {
            val m = model(hero)
            val rig = Rig(m, hero)
            val out = FloatArray(m.joints.size * 12)
            val hem = (1..8).map { m.joint("etek${it}b") }
            /** Where the lower edge is on average, a hand's breadth below the last bones. */
            fun hem(dx: Float, dy: Float): Float {
                repeat(60) { rig.apply(Moves3D.stances.getValue(Pose.IDLE), 0f); rig.physics(1f / 60f, dx / 60f, dy / 60f) }
                rig.matrices(false, out)
                return hem.map { j ->
                    val p = m.joints[j].p
                    out[j * 12] * p[0] + out[j * 12 + 1] * (p[1] - 0.1f) + out[j * 12 + 2] * p[2] + out[j * 12 + 3]
                }.average().toFloat()
            }
            val still = hem(0f, 0f)
            assertTrue("$hero right", hem(1f, 0f) < still - 0.004f)
            assertTrue("$hero left", hem(-1f, 0f) > still + 0.004f)
            assertEquals("$hero at rest again", still, hem(0f, 0f), 0.002f)
            for (v in listOf(2.4f, -2.4f)) assertTrue("$hero far", abs(hem(v, 1.2f) - still) < 0.09f)
        }
    }
}
