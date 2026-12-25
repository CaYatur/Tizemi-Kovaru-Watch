package com.cayadev.tizemikovaru

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import java.io.File

/** Only for looking at the 3D pictures of the emulator. */
class SheetActivity : Activity() {
    private val jobs = ArrayDeque<Triple<Hero, String, Boolean>>()
    private lateinit var stage: Stage3D
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        for (h in Hero.values()) for (small in listOf(true, false)) for (o in Look.OUTFITS) jobs.add(Triple(h, o, small))
        stage = Stage3D(this, {}) { Log.e("SHEET", "failed: $it"); File(filesDir, "sheets.txt").writeText("failed: $it") }
        next()
    }
    private fun next() {
        val (h, o, small) = jobs.removeFirstOrNull() ?: run { File(filesDir, "sheets.txt").writeText("done ${stage.chip}"); stage.close(); finish(); return }
        val t = SystemClock.uptimeMillis()
        stage.film(h, 384, o, small) { film ->
            Log.i("SHEET", "$h $o $small ${film.bytes / 1024} KB ${SystemClock.uptimeMillis() - t} ms")
            val s = 280; val cols = 8
            val out = Bitmap.createBitmap(cols * s, 3 * s, Bitmap.Config.ARGB_8888)
            val c = Canvas(out); c.drawColor(0xFF8A90A0.toInt())
            val p = Paint(Paint.FILTER_BITMAP_FLAG)
            var i = 0
            fun put(pose: Pose, time: Float, dance: Boolean = false, beat: Float = 0f) {
                val shot = film.shot(pose, dance, beat, time) ?: return
                val x = (i % cols + .5f) * s; val y = (i / cols + .5f) * s; i++
                c.drawBitmap(shot.bitmap, null, RectF(x + shot.l * s, y + shot.t * s, x + shot.r * s, y + shot.b * s), p)
                p.color = 0xFFFF0000.toInt(); c.drawCircle(x + shot.headX * s, y + shot.headY * s, 2f, p)
            }
            put(Pose.IDLE, 0f); put(Pose.IDLE, 1.75f); put(Pose.BLINK, 0f)
            for (k in 0..3) put(Pose.WALK1, k * 0.449f / 4)
            put(Pose.WAVE, 0f); put(Pose.WAVE, .285f); put(Pose.HELD, 0f); put(Pose.HELD, .349f); put(Pose.FLUNG, 0f)
            put(Pose.SIT, 0f); put(Pose.SLEEP, 0f); put(Pose.GRAB, 0f); put(Pose.PUSH, 0f); put(Pose.POKE, 0f); put(Pose.HAPPY, 0f); put(Pose.BONK, 0f)
            for (k in 0..2) put(Pose.IDLE, 0f, true, k * 1f + .4f)
            put(Pose.IDLE, 0f, true, 8.2f); put(Pose.IDLE, 0f, true, 9.2f)
            File(filesDir, "sheet_${h.id}_${if (small) "mini" else "model"}_$o.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            next()
        }
    }
}
