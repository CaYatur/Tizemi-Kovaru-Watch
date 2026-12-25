package com.cayadev.tizemikovaru

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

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
        IDLE(Pose.IDLE, 10, 1.75f, true), BLINK(Pose.BLINK, 3, 1.75f, true), WALK(Pose.WALK1, 12, 0.5f, false),
        WAVE(Pose.WAVE, 6, PI.toFloat() / 11f, true), HELD(Pose.HELD, 6, PI.toFloat() / 9f, true), FLUNG(Pose.FLUNG, 5, PI.toFloat() / 9f, true),
        SIT(Pose.SIT, 6, 1.75f, true), SLEEP(Pose.SLEEP, 6, 1.75f, true),
        GRAB(Pose.GRAB, 8, 0.4f, false), PUSH(Pose.PUSH, 8, 0.4f, false), POKE(Pose.POKE, 1, 1f, true),
        HAPPY(Pose.HAPPY, 9, Moves3D.HOP, false), BONK(Pose.BONK, 1, 1f, true),
        /** Four beats of side steps and two beats of hands in the air. */
        STEP(Pose.DANCE1, 20, 2f, false), HYPE(Pose.DANCE2, 10, 1f, false),
        /** From standing to a hand on the hip, and a look to the side: shown forwards, held, then backwards. */
        HIP(Pose.IDLE, 7, 0.9f, true), GLANCE(Pose.IDLE, 6, 0.75f, true)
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
        val legs = c == Clip.WALK || c == Clip.GRAB || c == Clip.PUSH
        val step = if (c.frames == 1) 0f else c.seconds / (if (c.back) c.frames - 1 else c.frames)
        if (f.dancing) {
            val start = if (c == Clip.STEP) 4f else 12f
            val beats = if (c == Clip.STEP) 4f else 2f
            // some rounds to get into it, then the round that is kept
            if (i == 0) repeat(c.frames * 3) { f.beat = start + beats * (it % c.frames) / c.frames; a.update(step, f) }
            f.beat = start + beats + beats * i / c.frames
            a.update(step, f)
            return
        }
        if (legs || c == Clip.HAPPY) {
            fun one() { if (legs) f.walked = (f.walked + Actor3D.way(hero, small, c != Clip.WALK) / c.frames) % 1000f; a.update(step, f) }
            if (i == 0) { a.time = 0f; a.settle(0.6f, f); repeat(c.frames * 2) { one() } }
            one()
            return
        }
        if (i == 0) {
            a.show(null, true)
            a.time = if (c.back && c.frames > 1) -c.seconds / 2f else 0f
            a.settle(1.6f, f)
            if (c == Clip.HIP) a.show(Moves3D.Fidget.HAND_ON_HIP, true)
            if (c == Clip.GLANCE) a.show(Moves3D.Fidget.GLANCE, false)
        } else a.update(step, f)
    }

    /** The picture for a pose; [time] in seconds, [beat] only while dancing, [walked] as in [Frame3D]. */
    fun shot(pose: Pose, dancing: Boolean, beat: Float, time: Float, walked: Float): Shot3D? {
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
        // the feet follow the way on the screen, not the clock
        if (c == Clip.WALK || c == Clip.PUSH || c == Clip.GRAB) return at(c, (walked / Actor3D.way(hero, small, c != Clip.WALK)).mod(1f))
        if (pose == Pose.IDLE) {
            val t = time.mod(17f)
            once(Clip.HIP, t - 5f, 2.6f)?.let { return it }
            once(Clip.GLANCE, t - 12.5f, 0.8f)?.let { return it }
        }
        return if (c.back) {
            val p = 0.5f - 0.5f * cos(PI.toFloat() * time / c.seconds)
            pictures[c]?.let { it[(p * (it.size - 1) + 0.5f).toInt().coerceIn(0, it.size - 1)] }
        } else at(c, (time / c.seconds).mod(1f))
    }

    /** Forwards, held for some seconds, and back; null before and after. */
    private fun once(c: Clip, t: Float, held: Float): Shot3D? {
        if (t < 0f || t > held + 2f * c.seconds) return null
        return at(c, (min(t, held + 2f * c.seconds - t) / c.seconds).coerceAtMost(0.999f))
    }

    private fun at(c: Clip, part: Float): Shot3D? = pictures[c]?.let { it[(part * it.size).toInt().coerceIn(0, it.size - 1)] }

    // ---------------------------------------------------------------- kept between starts

    /** Writes the film into the cache, so that the next start needs no 3D at all. Slow: call it in the background. */
    fun save(context: Context, side: Int) {
        val file = file(context, hero, outfit, small, side)
        val part = File(file.path + ".part")
        try {
            file.parentFile?.mkdirs()
            DataOutputStream(BufferedOutputStream(DeflaterOutputStream(part.outputStream(), Deflater(Deflater.BEST_SPEED)), 1 shl 16)).use { o ->
                o.writeInt(pictures.values.sumOf { it.size })
                for ((c, list) in pictures) for (p in list) {
                    o.writeInt(c.ordinal); o.writeInt(p.bitmap.width); o.writeInt(p.bitmap.height)
                    for (v in floatArrayOf(p.l, p.t, p.r, p.b, p.headX, p.headY, p.headTilt)) o.writeFloat(v)
                    val px = ByteBuffer.allocate(p.bitmap.width * p.bitmap.height * 4)
                    p.bitmap.copyPixelsToBuffer(px)
                    o.write(px.array())
                }
            }
            if (!part.renameTo(file)) part.delete()
            // films of older versions and rarely used outfits go
            file.parentFile?.listFiles()?.sortedByDescending { it.lastModified() }?.forEachIndexed { i, f ->
                if (i >= MOST_FILES || !f.name.endsWith(stamp(context))) f.delete()
            }
        } catch (e: Exception) {
            Log.w(TAG, "3D film not kept", e)
            part.delete()
        }
    }

    companion object {
        private const val TAG = "TizemiKovaru"
        private const val MOST_FILES = 8

        private fun stamp(context: Context) = "_" + context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime + ".film"
        private fun file(context: Context, hero: Hero, outfit: String, small: Boolean, side: Int) =
            File(File(context.cacheDir, "3d"), "${hero.id}_${outfit}_${if (small) "mini" else "model"}_$side" + stamp(context))

        /** A film from an earlier start, or null. */
        fun load(context: Context, hero: Hero, outfit: String, small: Boolean, side: Int): Film3D? {
            val file = file(context, hero, outfit, small, side)
            if (!file.exists()) return null
            return try {
                val film = Film3D(hero, outfit, small)
                DataInputStream(BufferedInputStream(InflaterInputStream(file.inputStream()), 1 shl 16)).use { i ->
                    repeat(i.readInt()) {
                        val clip = Clip.values()[i.readInt()]
                        val w = i.readInt(); val h = i.readInt()
                        val f = FloatArray(7) { i.readFloat() }
                        val px = ByteArray(w * h * 4)
                        i.readFully(px)
                        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        b.copyPixelsFromBuffer(ByteBuffer.wrap(px))
                        film.add(clip, Shot3D(b, f[0], f[1], f[2], f[3], f[4], f[5], f[6], small, false))
                    }
                }
                file.setLastModified(System.currentTimeMillis())
                film
            } catch (e: Exception) {
                Log.w(TAG, "3D film unreadable", e)
                file.delete()
                null
            }
        }

        private val DIRECTIONAL = setOf(Pose.WALK1, Pose.WALK2, Pose.PUSH, Pose.GRAB, Pose.FLUNG)
        private val BY_POSE = Clip.values().filter { it != Clip.HIP && it != Clip.GLANCE }.associateBy { it.pose }
    }
}
