package com.cayadev.tizemikovaru

import kotlin.math.PI
import kotlin.math.cos

/**
 * The movements of one character as short loops of pictures, filmed from the 3D model on the device itself.
 * A watch shows them like drawings, without 3D work while it runs.
 */
class Film3D(val hero: Hero, val outfit: String, val small: Boolean) {

    /**
     * [seconds]: length of the loop, or of one way for those that go [back] and forth. The latter are filmed
     * from one end of a swing to the other and slow down at the ends, so there is no visible seam.
     */
    enum class Clip(val pose: Pose, val frames: Int, val seconds: Float, val back: Boolean) {
        IDLE(Pose.IDLE, 10, 1.75f, true), BLINK(Pose.BLINK, 3, 1.75f, true), WALK(Pose.WALK1, 10, 2f * PI.toFloat() / 14f, false),
        WAVE(Pose.WAVE, 6, PI.toFloat() / 11f, true), HELD(Pose.HELD, 6, PI.toFloat() / 9f, true), FLUNG(Pose.FLUNG, 5, PI.toFloat() / 9f, true),
        SIT(Pose.SIT, 6, 1.75f, true), SLEEP(Pose.SLEEP, 6, 1.75f, true),
        GRAB(Pose.GRAB, 1, 1f, true), PUSH(Pose.PUSH, 1, 1f, true), POKE(Pose.POKE, 1, 1f, true),
        HAPPY(Pose.HAPPY, 1, 1f, true), BONK(Pose.BONK, 1, 1f, true),
        /** Four beats of side steps and two beats of hands in the air. */
        STEP(Pose.DANCE1, 20, 2f, false), HYPE(Pose.DANCE2, 10, 1f, false)
    }

    private val pictures = HashMap<Clip, ArrayList<Shot3D>>()
    val bytes: Long get() = pictures.values.sumOf { l -> l.sumOf { it.bitmap.byteCount.toLong() } }

    fun add(c: Clip, shot: Shot3D) { pictures.getOrPut(c) { ArrayList(c.frames) }.add(shot) }

    /** Brings the body into position for picture [i] of a clip; called in order. */
    fun pose(c: Clip, i: Int, a: Actor3D, f: Frame3D) {
        f.pose = c.pose; f.outfit = outfit; f.small = small
        f.right = true; f.look = 0.45f
        f.directional = c.pose in DIRECTIONAL
        f.dancing = c == Clip.STEP || c == Clip.HYPE
        val step = if (c.frames == 1) 0f else c.seconds / (if (c.back) c.frames - 1 else c.frames)
        if (f.dancing) {
            val start = if (c == Clip.STEP) 4f else 12f
            val beats = if (c == Clip.STEP) 4f else 2f
            // one round to get into it, then the round that is kept
            if (i == 0) repeat(c.frames) { f.beat = start + beats * it / c.frames; a.update(step, f) }
            f.beat = start + beats + beats * i / c.frames
            a.update(step, f)
            return
        }
        if (i == 0) {
            a.time = if (c.back && c.frames > 1) -c.seconds / 2f else 0f
            a.settle(1.1f, f)
        } else a.update(step, f)
    }

    /** The picture for a pose; [time] in seconds, [beat] only while dancing. */
    fun shot(pose: Pose, dancing: Boolean, beat: Float, time: Float): Shot3D? {
        if (dancing) {
            val hype = beat.mod(12f) >= 8f
            return if (hype) at(Clip.HYPE, beat.mod(2f) / 2f) else at(Clip.STEP, beat.mod(4f) / 4f)
        }
        val c = when (pose) {
            Pose.WALK2 -> Clip.WALK
            Pose.DANCE1 -> return at(Clip.STEP, 0f)
            Pose.DANCE2 -> return at(Clip.STEP, 0.5f)
            else -> BY_POSE[pose] ?: Clip.IDLE
        }
        return if (c.back) {
            val p = 0.5f - 0.5f * cos(PI.toFloat() * time / c.seconds)
            pictures[c]?.let { it[(p * (it.size - 1) + 0.5f).toInt().coerceIn(0, it.size - 1)] }
        } else at(c, (time / c.seconds).mod(1f))
    }

    private fun at(c: Clip, part: Float): Shot3D? = pictures[c]?.let { it[(part * it.size).toInt().coerceIn(0, it.size - 1)] }

    companion object {
        private val DIRECTIONAL = setOf(Pose.WALK1, Pose.WALK2, Pose.PUSH, Pose.GRAB, Pose.FLUNG)
        private val BY_POSE = Clip.values().associateBy { it.pose }
    }
}
