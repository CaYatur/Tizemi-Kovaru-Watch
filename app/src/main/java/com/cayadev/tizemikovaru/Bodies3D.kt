package com.cayadev.tizemikovaru

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log

/**
 * The characters as 3D models. On a phone they are drawn anew for every frame; on a watch, where that would eat
 * the battery, every movement is filmed once per outfit and size, kept, and only played afterwards.
 */
class Bodies3D(private val context: Context, private val live: Boolean, private val littleMemory: Boolean,
               private val onPicture: () -> Unit, private val onFail: () -> Unit) {

    private var stage: Stage3D? = null
    private var heroes: List<Hero> = emptyList()
    private var outfit = Look.STAGE
    private var small = true
    private var side = 0
    private val frames = HashMap<Hero, Frame3D>()
    private val films = HashMap<Hero, Film3D>()
    private var filmed = ""
    private var waiting = false
    private val main = Handler(Looper.getMainLooper())

    private fun stage() = stage ?: Stage3D(context, onPicture) { close(); onFail() }.also { stage = it }

    /** [shown]: size of the square drawing on screen in px. */
    fun set(who: List<Hero>, clothes: String, smallBody: Boolean, shown: Float) {
        heroes = who; outfit = clothes; small = smallBody
        val duo = who.size > 1
        side = Stage3D.side(shown, when {
            live -> if (littleMemory) 640 else if (duo) 896 else 1152
            else -> if (duo) 320 else 384
        })
        frames.keys.retainAll(who)
        if (live) { stage?.keep(who); return }
        val key = "$who $clothes $smallBody $side"
        if (key == filmed) return
        filmed = key
        films.clear()
        waiting = false
        stage?.close(); stage = null
        val size = side
        background {
            val kept = who.mapNotNull { Film3D.load(context, it, clothes, smallBody, size) }
            main.post {
                if (filmed != key) return@post
                kept.forEach { films[it.hero] = it }
                if (kept.isNotEmpty()) onPicture()
                waiting = films.size < heroes.size
            }
        }
    }

    /** Films what is missing. Starts only when the characters are on screen, and slowly enough not to disturb. */
    private fun film() {
        waiting = false
        val key = filmed
        val studio = stage()
        val start = SystemClock.uptimeMillis()
        for (h in heroes.filter { it !in films }) studio.film(h, side, outfit, small) { film ->
            if (filmed != key) return@film
            films[h] = film
            Log.i(TAG, "3D film of $h: ${film.bytes / 1024} KB, $side px, after ${SystemClock.uptimeMillis() - start} ms, ${studio.chip}")
            onPicture()
            val size = side
            background { film.save(context, size) }
            if (films.size == heroes.size) { studio.close(); if (stage === studio) stage = null } // gives the models back
        }
    }

    private fun background(work: () -> Unit) = Thread({ work() }, "3d-films").apply { priority = Thread.MIN_PRIORITY + 1 }.start()

    /** Once per frame while the characters are visible. */
    fun tick(controller: PetController) {
        if (waiting) film()
        for (h in heroes) {
            val f = frames.getOrPut(h) { Frame3D() }
            controller.frame3D(h, f)
            f.small = small
            f.outfit = outfit
            if (live) stage().request(h, side) { it.set(f) }
        }
    }

    fun shot(hero: Hero): Shot3D? {
        if (live) return stage?.shot(hero)
        val f = frames[hero] ?: return null
        return films[hero]?.shot(f.pose, f.dancing, f.beat, SystemClock.uptimeMillis() % 3_600_000L / 1000f, f.walked)
    }

    fun close() {
        stage?.close(); stage = null
        films.clear(); filmed = ""; waiting = false
        frames.clear()
    }

    companion object { private const val TAG = "TizemiKovaru" }
}
