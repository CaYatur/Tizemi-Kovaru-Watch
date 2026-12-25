package com.cayadev.tizemikovaru

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.PixelFormat
import android.hardware.HardwareBuffer
import android.media.Image
import android.media.ImageReader
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30.*
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import java.nio.ByteBuffer
import java.util.ArrayDeque
import java.util.EnumMap

/**
 * A finished 3D picture. It replaces the drawing of the character; everything else is drawn as usual.
 * [l] to [b]: where it goes, in sizes of the square drawing from its middle. A [live] one already looks the
 * right way, the others are mirrored like the drawings.
 */
class Shot3D(
    val bitmap: Bitmap, val l: Float, val t: Float, val r: Float, val b: Float,
    val headX: Float, val headY: Float, val headTilt: Float, val small: Boolean, val live: Boolean
)

/**
 * Turns the 3D models into pictures. One thread owns OpenGL; the pictures stay in graphics memory and are drawn
 * by the normal views, so size, touch, particles and hats work the same as with the drawings.
 * Nothing runs unless a picture is asked for. If anything goes wrong, [onFail] is called once and 2D goes on.
 */
class Stage3D(private val context: Context, private val onPicture: () -> Unit, private val onFail: (String) -> Unit) {

    private val main = Handler(Looper.getMainLooper())
    private val thread = HandlerThread("3d", Process.THREAD_PRIORITY_DISPLAY).also { it.start() }
    private val gl = Handler(thread.looper)
    @Volatile var failed = false; private set
    @Volatile private var closed = false

    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null
    private var nothing: EGLSurface = EGL14.EGL_NO_SURFACE
    private var paint: Paint3D? = null
    private var maxSamples = 0

    /** Measured on this device: time to move and draw one picture, smoothed, in ms. */
    @Volatile var drawMs = 0f; private set
    @Volatile var pictures = 0; private set
    /** The graphics chip's own name for itself. */
    @Volatile var chip = ""; private set

    /** Everything that belongs to one character. */
    private inner class Slot(val hero: Hero) {
        val wanted = Frame3D()
        var wantedSide = 0
        var queued = false
        @Volatile var shot: Shot3D? = null

        // only on the drawing thread
        val now = Frame3D()
        var body: Paint3D.Body? = null
        var actor: Actor3D? = null
        var canvas: Canvas3D? = null
        var last = 0L
    }
    private val filming = HashSet<Canvas3D>()
    private val slots = EnumMap<Hero, Slot>(Hero::class.java)

    /** A surface whose pictures can be drawn by a view, with a smooth-edged buffer in front of it. */
    private inner class Canvas3D(val side: Int, private val ready: (Bitmap) -> Unit) {
        private val held = ArrayDeque<Pair<Image, Bitmap>>()
        private val reader = ImageReader.newInstance(side, side, PixelFormat.RGBA_8888, 6,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT)
        val surface: EGLSurface = EGL14.eglCreateWindowSurface(display, config, reader.surface, intArrayOf(EGL14.EGL_NONE), 0)
        private val frame = IntArray(1)
        private val buffers = IntArray(2)

        init {
            if (surface == EGL14.EGL_NO_SURFACE) throw IllegalStateException("no surface: ${EGL14.eglGetError()}")
            current(surface)
            glGenFramebuffers(1, frame, 0)
            glGenRenderbuffers(2, buffers, 0)
            glBindFramebuffer(GL_FRAMEBUFFER, frame[0])
            var samples = minOf(4, maxSamples)
            while (true) {
                glBindRenderbuffer(GL_RENDERBUFFER, buffers[0])
                glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_RGBA8, side, side)
                glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, buffers[0])
                glBindRenderbuffer(GL_RENDERBUFFER, buffers[1])
                glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH24_STENCIL8, side, side)
                glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, buffers[1])
                if (glGetError() == GL_NO_ERROR && glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) break
                if (samples == 0) throw IllegalStateException("no framebuffer")
                samples = 0
            }
            reader.setOnImageAvailableListener({ take() }, gl)
        }

        fun draw(body: Paint3D.Body, actor: Actor3D, f: Frame3D) {
            current(surface)
            glBindFramebuffer(GL_FRAMEBUFFER, frame[0])
            glViewport(0, 0, side, side)
            body.draw(actor, f)
            glInvalidateFramebuffer(GL_FRAMEBUFFER, 1, intArrayOf(GL_DEPTH_STENCIL_ATTACHMENT), 0)
            glBindFramebuffer(GL_READ_FRAMEBUFFER, frame[0])
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0)
            glDisable(GL_SCISSOR_TEST)
            glBlitFramebuffer(0, 0, side, side, 0, 0, side, side, GL_COLOR_BUFFER_BIT, GL_NEAREST)
            glFinish() // the view may use the picture at once
            val e = glGetError()
            if (e != GL_NO_ERROR) throw IllegalStateException("OpenGL error $e while drawing")
            if (!EGL14.eglSwapBuffers(display, surface)) throw IllegalStateException("swap: ${EGL14.eglGetError()}")
        }

        private fun take() {
            if (closed) return
            try {
                val image = reader.acquireLatestImage() ?: return
                val buffer = image.hardwareBuffer
                val bmp = buffer?.let { Bitmap.wrapHardwareBuffer(it, ColorSpace.get(ColorSpace.Named.SRGB)) }
                buffer?.close()
                if (bmp == null) { image.close(); fail("no picture"); return }
                held.addLast(image to bmp)
                ready(bmp)
                // the last ones may still be on their way to the screen
                while (held.size > 3) held.removeFirst().first.close()
            } catch (e: Exception) {
                fail("picture: $e")
            }
        }

        fun free() {
            reader.setOnImageAvailableListener(null, null)
            current(surface)
            glDeleteFramebuffers(1, frame, 0); glDeleteRenderbuffers(2, buffers, 0)
            current(nothing)
            EGL14.eglDestroySurface(display, surface)
            held.forEach { it.first.close() }; held.clear()
            reader.close()
        }
    }

    // ---------------------------------------------------------------- called by the service, main thread

    /** Asks for the next picture of a character at [side] px. Requests that come too fast are merged. */
    fun request(hero: Hero, side: Int, fill: (Frame3D) -> Unit) {
        if (failed || closed) return
        val s = slots.getOrPut(hero) { Slot(hero) }
        synchronized(s) {
            fill(s.wanted)
            s.wantedSide = side
            if (s.queued) return
            s.queued = true
        }
        gl.post { guarded("draw") { render(s) } }
    }

    fun shot(hero: Hero): Shot3D? = if (failed) null else slots[hero]?.shot

    /** Characters that are no longer shown give their memory back. */
    fun keep(heroes: Collection<Hero>) {
        for (h in slots.keys.filter { it !in heroes }) {
            val s = slots.remove(h) ?: continue
            s.shot = null
            gl.post { guarded("free") { s.canvas?.free(); s.canvas = null; s.body?.free(); s.body = null } }
        }
    }

    /** Films every movement once and hands over the pictures; for watches, which then only have to show them. */
    fun film(hero: Hero, side: Int, outfit: String, small: Boolean, done: (Film3D) -> Unit) {
        if (failed || closed) return
        gl.post { guarded("film") { Camera(hero, side, outfit, small, done).start() } }
    }

    private inner class Camera(hero: Hero, private val side: Int, private val outfit: String, private val small: Boolean, private val done: (Film3D) -> Unit) {
        private val s = Slot(hero)
        private val film = Film3D(hero, outfit, small)
        private val clips = Film3D.Clip.values()
        private var clip = 0
        private var index = 0
        private val pixels = IntArray(side * side)

        fun start() {
            prepareBody(s)
            s.actor!!.blinks = false
            s.canvas = Canvas3D(side) { developed(it) }.also { filming.add(it) }
            shoot()
        }

        private fun shoot() {
            val a = s.actor!!
            film.pose(clips[clip], index, a, s.now)
            s.canvas!!.draw(s.body!!, a, s.now)
            pictures++
        }

        private fun developed(hardware: Bitmap) {
            val h = s.actor!!.head
            film.add(clips[clip], cut(hardware.copy(Bitmap.Config.ARGB_8888, false), h))
            if (++index == clips[clip].frames) { index = 0; clip++ }
            // a short pause leaves the graphics chip to the rest of the watch
            if (clip < clips.size) gl.postDelayed({ guarded("film") { shoot() } }, 12L)
            else {
                s.canvas?.let { filming.remove(it); it.free() }; s.body?.free()
                main.post { if (!closed) done(film) }
            }
        }

        /** Without the empty border it takes less than half of the memory. */
        private fun cut(full: Bitmap, h: FloatArray): Shot3D {
            full.getPixels(pixels, 0, side, 0, 0, side, side)
            var l = side; var t = side; var r = -1; var b = -1
            for (y in 0 until side) for (x in 0 until side) if (pixels[y * side + x] ushr 24 > 3) {
                if (x < l) l = x
                if (x > r) r = x
                if (y < t) t = y
                b = y
            }
            if (r < 0) throw IllegalStateException("the picture is empty")
            val part = Bitmap.createBitmap(full, l, t, r - l + 1, b - t + 1)
            if (part !== full) full.recycle()
            fun at(v: Int) = (v.toFloat() / side - 0.5f) * Actor3D.MARGIN
            return Shot3D(part, at(l), at(t), at(r + 1), at(b + 1), h[0], h[1], h[2], small, false)
        }
    }

    fun close() {
        if (closed) return
        closed = true
        slots.values.forEach { it.shot = null }
        val all = slots.values.toList()
        gl.removeCallbacksAndMessages(null)
        gl.post {
            try { all.forEach { it.canvas?.free() }; filming.forEach { it.free() }; filming.clear() } catch (e: Exception) { Log.w(TAG, "3D end", e) }
            end()
            thread.quit()
        }
    }

    // ---------------------------------------------------------------- drawing thread

    private fun guarded(what: String, block: () -> Unit) {
        if (closed || failed) return
        try { block() } catch (e: Throwable) { fail("$what: $e") }
    }

    private fun fail(why: String) {
        if (failed || closed) return
        failed = true
        Log.w(TAG, "3D is off: $why")
        main.post { if (!closed) onFail(why) }
    }

    private fun current(s: EGLSurface) {
        if (!EGL14.eglMakeCurrent(display, s, s, eglContext)) throw IllegalStateException("make current: ${EGL14.eglGetError()}")
    }

    private fun begin(): Paint3D {
        paint?.let { return it }
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val v = IntArray(2)
        if (!EGL14.eglInitialize(display, v, 0, v, 1)) throw IllegalStateException("no EGL")
        val configs = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        val want = intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, 0x40 /* ES 3 */, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE)
        if (!EGL14.eglChooseConfig(display, want, 0, configs, 0, 1, n, 0) || n[0] < 1) throw IllegalStateException("no OpenGL ES 3")
        config = configs[0]
        eglContext = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        if (eglContext == EGL14.EGL_NO_CONTEXT) throw IllegalStateException("no OpenGL ES 3 context")
        nothing = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        current(nothing)
        glGetIntegerv(GL_MAX_SAMPLES, v, 0); maxSamples = v[0]
        chip = glGetString(GL_RENDERER) ?: ""
        return Paint3D(context.assets).also { paint = it }
    }

    private fun prepareBody(s: Slot) {
        val p = begin()
        if (s.body == null) {
            current(nothing)
            val bytes = context.assets.open("3d/${s.hero.id}.tk3d").use { it.readBytes() }
            val model = Model3D(ByteBuffer.wrap(bytes))
            s.body = p.Body(context.assets, s.hero, model)
            s.actor = Actor3D(s.hero, model)
            s.last = 0L
        }
    }

    private fun prepare(s: Slot, side: Int) {
        prepareBody(s)
        if (s.canvas?.side != side) {
            s.canvas?.free(); s.canvas = null
            s.canvas = Canvas3D(side) { bmp ->
                val h = s.actor!!.head
                val m = Actor3D.MARGIN / 2f
                s.shot = Shot3D(bmp, -m, -m, m, m, h[0], h[1], h[2], s.now.small, true)
                main.post { if (!closed) onPicture() }
            }
        }
    }

    private fun render(s: Slot) {
        val side: Int
        synchronized(s) { s.now.set(s.wanted); side = s.wantedSide; s.queued = false }
        if (side < 16) return
        prepare(s, side)
        val t = SystemClock.uptimeMillis()
        val start = System.nanoTime()
        val a = s.actor!!
        if (s.last == 0L) a.settle(0.7f, s.now) // appears already standing
        else a.update((t - s.last) / 1000f, s.now)
        s.last = t
        s.canvas!!.draw(s.body!!, a, s.now)
        val ms = (System.nanoTime() - start) / 1e6f
        drawMs = if (pictures == 0) ms else drawMs + (ms - drawMs) * 0.1f
        pictures++
        if (pictures == 30 || pictures % 3000 == 0) Log.i(TAG, "3D: $pictures pictures, %.1f ms each, $side px, $chip".format(drawMs))
    }

    private fun end() {
        try {
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (nothing != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, nothing)
                if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, eglContext) // takes all buffers with it
                EGL14.eglReleaseThread()
            }
        } catch (e: Exception) {
            Log.w(TAG, "3D end", e)
        }
        paint = null
    }

    companion object {
        private const val TAG = "TizemiKovaru"

        /** Side of the picture for a character shown at [shown] px. In steps, so the slider does not rebuild it all the time. */
        fun side(shown: Float, limit: Int): Int =
            ((shown * Actor3D.MARGIN / 64f).toInt() + 1).times(64).coerceIn(128, limit)
    }
}
