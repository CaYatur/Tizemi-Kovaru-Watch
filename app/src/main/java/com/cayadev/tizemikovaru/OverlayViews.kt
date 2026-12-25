package com.cayadev.tizemikovaru

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.hypot

/**
 * The overlay window itself moves while being dragged, so view-local coordinates stay almost
 * constant. Feed screen (raw) coordinates to the VelocityTracker so fling speed is correct.
 */
private fun addRawMovement(tracker: VelocityTracker?, event: MotionEvent) {
    if (tracker == null) return
    val copy = MotionEvent.obtain(event)
    copy.setLocation(event.rawX, event.rawY)
    tracker.addMovement(copy)
    copy.recycle()
}

/** Small floating window that draws the draggable digital clock. */
@SuppressLint("ViewConstructor")
class ClockOverlayView(
    context: Context,
    private val controller: PetController
) : View(context) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downRawX = 0f
    private var downRawY = 0f
    private var startClockX = 0f
    private var startClockY = 0f
    private var dragging = false
    private var tracking = false
    private var tracker: VelocityTracker? = null
    val isTouching: Boolean get() = tracking || dragging

    private val renderer = ClockRenderer(context.assets, context.resources.displayMetrics.density)

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null) // needed for setShadowLayer glow
        setBackgroundColor(0)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        reloadAppearance()
    }

    fun cancelTouch() {
        if (!tracking && !dragging) return
        val wasDragging = dragging
        tracking = false
        dragging = false
        tracker?.recycle(); tracker = null
        if (wasDragging) controller.onClockRelease(0f, 0f)
        controller.onClockTapCancelled()
    }

    /** re-reads clock design + font from preferences and redraws immediately. */
    fun reloadAppearance() {
        val p = Prefs.get(context)
        renderer.setAppearance(Prefs.clockDesign(p), Prefs.clockFont(p), Prefs.clockAccent(p), Prefs.lead(p), Prefs.palette(p))
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        renderer.draw(
            canvas, width.toFloat(), height.toFloat(),
            controller.currentTimeText(DateFormat.is24HourFormat(context)),
            controller.clockDragging
        )
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                tracking = true
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { addRawMovement(it, event) }
                downRawX = event.rawX; downRawY = event.rawY
                startClockX = controller.clockX; startClockY = controller.clockY
                dragging = false
                controller.onClockTapDown()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                addRawMovement(tracker, event)
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && hypot(dx, dy) > touchSlop) {
                    dragging = true
                    controller.onClockTapCancelled()
                    controller.onClockDragStart()
                }
                if (dragging) {
                    controller.onClockDragTo(startClockX + dx, startClockY + dy)
                    controller.host?.requestFrame()
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                tracking = false
                if (dragging) {
                    var vx = 0f; var vy = 0f
                    tracker?.let {
                        addRawMovement(it, event)
                        it.computeCurrentVelocity(1000)
                        vx = it.xVelocity; vy = it.yVelocity
                    }
                    if (event.actionMasked == MotionEvent.ACTION_CANCEL) { vx = 0f; vy = 0f }
                    controller.onClockRelease(vx, vy)
                } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                    controller.onClockTapUp() // double-tap throws a toy
                } else {
                    controller.onClockTapCancelled()
                }
                dragging = false
                tracker?.recycle(); tracker = null
                controller.host?.requestFrame()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/**
 * Transparent window over the figure of a character that hands every touch to the view that draws it. The drawing
 * window is a large square and never touchable itself; this one covers just the body, so a big character does
 * not block the rest of the screen.
 */
@SuppressLint("ViewConstructor")
class TouchOverlayView(context: Context, private val target: View) : View(context) {
    init {
        setBackgroundColor(0)
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = target.onTouchEvent(event)
}

/** Floating square window that draws the character and handles tap / double-tap / drag / fling. */
@SuppressLint("ViewConstructor")
class PetOverlayView(
    context: Context,
    private val controller: PetController,
    private val spriteProvider: () -> Sprites?
) : View(context) {

    var windowLeft = 0f
    var windowTop = 0f

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val handler = Handler(Looper.getMainLooper())
    private var downRawX = 0f
    private var downRawY = 0f
    private var dragging = false
    private var tracking = false
    private var draggingClock = false
    private var startClockX = 0f
    private var startClockY = 0f
    private var lastMoveTime = 0L
    private var tracker: VelocityTracker? = null
    private var lastTapTime = 0L
    private var pendingSingleTap: Runnable? = null
    // head pat detection (horizontal rub on the top of the character's head)
    private val density = context.resources.displayMetrics.density
    private var headCandidate = false
    private var patting = false
    private var patTravelX = 0f
    private var patLastX = 0f
    private var patDir = 0
    private var patReversals = 0
    private var patMaxDy = 0f

    // long-press (~450 ms without moving) throws a toy
    private var longPressFired = false
    private val longPressRunnable = Runnable {
        if (tracking && !dragging && !draggingClock) {
            longPressFired = true
            cancelPendingTap()
            controller.onPetLongPress()
            controller.host?.requestFrame()
        }
    }

    val isTouching: Boolean get() = tracking || dragging || patting

    init {
        setBackgroundColor(0)
        // satisfy accessibility / lint; the view is a touch target
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun cancelTouch() {
        handler.removeCallbacks(longPressRunnable)
        cancelPendingTap()
        val wasActive = tracking || dragging || patting || draggingClock
        tracking = false
        longPressFired = false
        if (patting) {
            patting = false
            controller.onPatEnd()
        }
        headCandidate = false
        if (draggingClock) {
            if (dragging) controller.onClockRelease(0f, 0f)
            controller.onClockTapCancelled()
            draggingClock = false
        } else if (dragging) {
            controller.onPetRelease(0f, 0f)
        }
        dragging = false
        tracker?.recycle(); tracker = null
        if (wasActive) controller.host?.requestFrame()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this && visibility != View.VISIBLE && isTouching) {
            cancelTouch()
        }
    }

    override fun onDraw(canvas: Canvas) {
        controller.drawPet(canvas, spriteProvider(), windowLeft, windowTop)
    }

    private fun scheduleSingleTap() {
        cancelPendingTap()
        val r = Runnable {
            pendingSingleTap = null
            controller.onPetTap()
            controller.host?.requestFrame()
        }
        pendingSingleTap = r
        handler.postDelayed(r, 260L)
    }

    private fun cancelPendingTap() {
        pendingSingleTap?.let { handler.removeCallbacks(it) }
        pendingSingleTap = null
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // hide and seek / tap to beat react at once instead of waiting for a tap
                if (controller.petHit(event.rawX, event.rawY) && controller.onGameTouch(event.rawX, event.rawY)) {
                    tracking = false
                    draggingClock = false
                    return true
                }
                val grabClock = controller.prefersClockAt(event.rawX, event.rawY)
                if (!grabClock && !controller.petHit(event.rawX, event.rawY)) {
                    tracking = false
                    draggingClock = false
                    return false
                }
                tracking = true
                draggingClock = grabClock
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { addRawMovement(it, event) }
                downRawX = event.rawX; downRawY = event.rawY
                startClockX = controller.clockX; startClockY = controller.clockY
                dragging = false
                lastMoveTime = SystemClock.uptimeMillis()
                if (draggingClock) controller.onClockTapDown() else controller.onPetDown()
                longPressFired = false
                handler.removeCallbacks(longPressRunnable)
                if (!draggingClock) handler.postDelayed(longPressRunnable, 450L)
                patting = false
                headCandidate = !draggingClock && controller.isHeadArea(event.rawX, event.rawY)
                patTravelX = 0f
                patLastX = event.rawX
                patDir = 0
                patReversals = 0
                patMaxDy = 0f
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!tracking) return false
                addRawMovement(tracker, event)
                if (longPressFired) return true
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (draggingClock) {
                    if (!dragging && hypot(dx, dy) > touchSlop) {
                        dragging = true
                        controller.onClockTapCancelled()
                        controller.onClockDragStart()
                    }
                    if (dragging) {
                        controller.onClockDragTo(startClockX + dx, startClockY + dy)
                        controller.host?.requestFrame()
                    }
                    return true
                }
                // rubbing the head sideways pats the character instead of dragging
                if (patting) {
                    val pdy = event.rawY - downRawY
                    val pdx = event.rawX - downRawX
                    if (kotlin.math.abs(pdy) > 34f * density || hypot(pdx, pdy) > controller.petSize * 0.95f) {
                        // pulled decisively away: turn the pat into a normal grab
                        patting = false
                        headCandidate = false
                        controller.onPatEnd()
                        dragging = true
                        controller.onPetDragStart(event.rawX, event.rawY)
                        controller.onPetDrag(event.rawX, event.rawY, 0.016f)
                    } else {
                        controller.onPatMove()
                    }
                    controller.host?.requestFrame()
                    return true
                }
                if (headCandidate && !dragging) {
                    val step = event.rawX - patLastX
                    patLastX = event.rawX
                    patTravelX += kotlin.math.abs(step)
                    if (kotlin.math.abs(step) > 1.2f * density) {
                        val d = if (step > 0f) 1 else -1
                        if (patDir != 0 && d != patDir) patReversals++
                        patDir = d
                    }
                    patMaxDy = maxOf(patMaxDy, kotlin.math.abs(dy))
                    val pulledAway = dy > 24f * density || kotlin.math.abs(dy) > 26f * density ||
                        hypot(dx, dy) > controller.petSize * 0.75f
                    if (pulledAway) {
                        headCandidate = false
                    } else {
                        val rub = patTravelX > 18f * density && patMaxDy < 26f * density &&
                            (patReversals >= 1 || patTravelX > 30f * density)
                        if (rub) {
                            patting = true
                            cancelPendingTap()
                            handler.removeCallbacks(longPressRunnable)
                            controller.onPatStart()
                            controller.host?.requestFrame()
                        }
                        // horizontal motion on the head: wait, don't grab yet
                        return true
                    }
                }
                if (!dragging && hypot(dx, dy) > touchSlop) {
                    dragging = true
                    cancelPendingTap()
                    handler.removeCallbacks(longPressRunnable)
                    controller.onPetDragStart(event.rawX, event.rawY)
                }
                if (dragging) {
                    val now = SystemClock.uptimeMillis()
                    val dt = (now - lastMoveTime) / 1000f
                    lastMoveTime = now
                    controller.onPetDrag(event.rawX, event.rawY, dt)
                    controller.host?.requestFrame()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!tracking) return false
                tracking = false
                handler.removeCallbacks(longPressRunnable)
                if (patting) {
                    patting = false
                    headCandidate = false
                    controller.onPatEnd()
                    dragging = false
                    tracker?.recycle(); tracker = null
                    controller.host?.requestFrame()
                    performClick()
                    return true
                }
                if (longPressFired) {
                    longPressFired = false
                    draggingClock = false
                    dragging = false
                    tracker?.recycle(); tracker = null
                    controller.host?.requestFrame()
                    return true
                }
                if (draggingClock) {
                    if (dragging) {
                        var vx = 0f; var vy = 0f
                        tracker?.let {
                            addRawMovement(it, event)
                            it.computeCurrentVelocity(1000)
                            vx = it.xVelocity; vy = it.yVelocity
                        }
                        controller.onClockRelease(vx, vy)
                    } else {
                        controller.onClockTapUp() // double-tap on the clock throws a toy
                    }
                    draggingClock = false
                    dragging = false
                    tracker?.recycle(); tracker = null
                    controller.host?.requestFrame()
                    return true
                }
                if (dragging) {
                    var vx = 0f; var vy = 0f
                    tracker?.let {
                        addRawMovement(it, event)
                        it.computeCurrentVelocity(1000)
                        vx = it.xVelocity; vy = it.yVelocity
                    }
                    controller.onPetRelease(vx, vy)
                } else {
                    val now = SystemClock.uptimeMillis()
                    if (now - lastTapTime < 300L) {
                        cancelPendingTap()
                        lastTapTime = 0L
                        controller.onPetDoubleTap()
                    } else {
                        lastTapTime = now
                        scheduleSingleTap()
                    }
                }
                dragging = false
                tracker?.recycle(); tracker = null
                controller.host?.requestFrame()
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (!tracking) return false
                tracking = false
                handler.removeCallbacks(longPressRunnable)
                longPressFired = false
                if (patting) {
                    patting = false
                    controller.onPatEnd()
                }
                headCandidate = false
                if (draggingClock) {
                    if (dragging) controller.onClockRelease(0f, 0f)
                    controller.onClockTapCancelled()
                    draggingClock = false
                } else if (dragging) controller.onPetRelease(0f, 0f)
                dragging = false
                tracker?.recycle(); tracker = null
                controller.host?.requestFrame()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        cancelPendingTap()
        handler.removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }

    @Suppress("unused")
    private val pixelFormat = PixelFormat.TRANSLUCENT
}


/** Duo mode: the second character. Tap, double-tap, hold (throws its toy), drag and fling. */
@SuppressLint("ViewConstructor")
class PartnerOverlayView(
    context: Context,
    private val controller: PetController,
    private val spriteProvider: () -> Sprites?
) : View(context) {

    var windowLeft = 0f
    var windowTop = 0f

    private val partner get() = controller.partner
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var tracking = false
    private var dragging = false
    private var held = false
    private var lastMove = 0L
    private var lastTap = 0L
    private var tracker: VelocityTracker? = null

    private val longPress = Runnable {
        if (tracking && !dragging) { held = true; partner.onLongPress(); controller.host?.requestFrame() }
    }
    private val singleTap = Runnable { partner.onTap(); controller.host?.requestFrame() }

    val isTouching: Boolean get() = tracking || dragging

    init {
        setBackgroundColor(0)
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) = controller.drawPartner(canvas, spriteProvider(), windowLeft, windowTop)

    fun cancelTouch() {
        handler.removeCallbacks(longPress)
        handler.removeCallbacks(singleTap)
        if (dragging) partner.onRelease(0f, 0f)
        end()
    }

    private fun end() {
        tracking = false
        dragging = false
        held = false
        tracker?.recycle(); tracker = null
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!partner.hit(event.rawX, event.rawY)) { tracking = false; return false }
                end()
                tracking = true
                tracker = VelocityTracker.obtain().also { addRawMovement(it, event) }
                downX = event.rawX; downY = event.rawY
                lastMove = SystemClock.uptimeMillis()
                handler.postDelayed(longPress, 450L)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!tracking) return false
                addRawMovement(tracker, event)
                if (held) return true
                if (!dragging && hypot(event.rawX - downX, event.rawY - downY) > touchSlop) {
                    dragging = true
                    handler.removeCallbacks(longPress)
                    handler.removeCallbacks(singleTap)
                    partner.onDragStart(event.rawX, event.rawY)
                }
                if (dragging) {
                    val now = SystemClock.uptimeMillis()
                    partner.onDrag(event.rawX, event.rawY, (now - lastMove) / 1000f)
                    lastMove = now
                    controller.host?.requestFrame()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!tracking) return false
                handler.removeCallbacks(longPress)
                if (dragging) {
                    tracker?.let {
                        addRawMovement(it, event)
                        it.computeCurrentVelocity(1000)
                        partner.onRelease(it.xVelocity, it.yVelocity)
                    }
                } else if (!held) {
                    val now = SystemClock.uptimeMillis()
                    handler.removeCallbacks(singleTap)
                    if (now - lastTap < 300L) { lastTap = 0L; partner.onDoubleTap() }
                    else { lastTap = now; handler.postDelayed(singleTap, 260L) }
                }
                end()
                controller.host?.requestFrame()
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> { if (!tracking) return false; cancelTouch(); return true }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPress)
        handler.removeCallbacks(singleTap)
        super.onDetachedFromWindow()
    }
}

/**
 * Touch window (56dp, larger next to a big character) that draws the favourite toy of whoever threw it (see [ToyArt]).
 * It spins while flying and grows a little (~1.18x) while the finger holds it.
 * While the toy is active the window is touchable: grab, drag, tease the character, fling.
 * The service keeps it GONE and FLAG_NOT_TOUCHABLE while no toy is active.
 */
@SuppressLint("ViewConstructor")
class ToyOverlayView(context: Context, private val controller: PetController) : View(context) {
    var angle = 0f

    private val density = context.resources.displayMetrics.density
    private val art = ToyArt()
    private var tracker: VelocityTracker? = null
    private var touching = false
    private var heldScale = 1f

    val isTouching: Boolean get() = touching

    init {
        setBackgroundColor(0)
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun cancelTouch() {
        if (!touching && !controller.toyHeld) return
        touching = false
        tracker?.recycle(); tracker = null
        if (controller.toyHeld) controller.onToyUp(0f, 0f)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f; val cy = h / 2f
        // smooth held scale (1.0 -> 1.18)
        val target = if (controller.toyHeld) 1.18f else 1f
        heldScale += (target - heldScale) * 0.35f
        if (kotlin.math.abs(target - heldScale) < 0.004f) heldScale = target else postInvalidateOnAnimation()

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angle)
        // the art is about 36 units tall; draw it ~38dp inside the 56dp touch window
        art.draw(canvas, controller.toyHero, controller.lookOf(controller.toyHero), 38f * density * controller.scale / 36f * heldScale)
        canvas.restore()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!controller.toyActive) { touching = false; return false }
                touching = true
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { addRawMovement(it, event) }
                controller.onToyDown(event.rawX, event.rawY)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!touching) return false
                addRawMovement(tracker, event)
                controller.onToyMove(event.rawX, event.rawY)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!touching) return false
                touching = false
                var vx = 0f; var vy = 0f
                tracker?.let {
                    addRawMovement(it, event)
                    it.computeCurrentVelocity(1000)
                    vx = it.xVelocity; vy = it.yVelocity
                }
                if (event.actionMasked == MotionEvent.ACTION_CANCEL) { vx = 0f; vy = 0f }
                tracker?.recycle(); tracker = null
                controller.onToyUp(vx, vy)
                invalidate()
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

/**
 * Compact non-touchable speech bubble window that the service places above the head of the speaker.
 * Dark translucent pill with a thin border in the speaker's colour and bold white 11sp text.
 */
class BubbleOverlayView(context: Context) : View(context) {
    /** Colours of the character that speaks. */
    var look: Palette = Look.palette(Hero.TIZEMI, Look.STAGE)
        set(value) { if (field !== value) { field = value; invalidate() } }
    var text: String = ""
        set(value) { field = value; requestLayout(); invalidate() }
    var bubbleAlpha = 1f
        set(value) { field = value; invalidate() }

    private val density = context.resources.displayMetrics.density
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()
    private val tail = Path()

    private fun dp(v: Float) = v * density

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        setBackgroundColor(0)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        tp.textSize = dp(11f)
    }

    /** 1 = 11sp text; a big character speaks in a bigger bubble. */
    var scale = 1f
        set(value) { if (field != value) { field = value; tp.textSize = dp(11f) * value; requestLayout() } }

    fun padH() = dp(9f) * scale
    fun padV() = dp(4.5f) * scale
    fun tailH() = dp(5f) * scale

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val tw = tp.measureText(text)
        val fm = tp.fontMetrics
        val th = fm.descent - fm.ascent
        setMeasuredDimension(
            (tw + padH() * 2f + dp(2f)).toInt().coerceAtLeast(dp(24f).toInt()),
            (th + padV() * 2f + tailH() + dp(2f)).toInt()
        )
    }

    override fun onDraw(canvas: Canvas) {
        val a = (bubbleAlpha.coerceIn(0f, 1f) * 255f).toInt()
        if (a <= 0 || text.isEmpty()) return
        val w = width.toFloat(); val h = height.toFloat()
        val bodyBottom = h - tailH() - dp(1f)
        rect.set(dp(1f), dp(1f), w - dp(1f), bodyBottom)
        val r = (bodyBottom - dp(1f)) / 2f
        bg.color = look.ink
        bg.alpha = (228 * a / 255f).toInt()
        canvas.drawRoundRect(rect, r, r, bg)
        // tail pointing down to the character
        tail.reset()
        tail.moveTo(w / 2f - dp(4.5f), bodyBottom - dp(0.5f))
        tail.lineTo(w / 2f + dp(4.5f), bodyBottom - dp(0.5f))
        tail.lineTo(w / 2f, h - dp(0.5f))
        tail.close()
        canvas.drawPath(tail, bg)
        border.strokeWidth = dp(1.2f)
        border.color = look.accent
        border.alpha = a
        canvas.drawRoundRect(rect, r, r, border)
        canvas.drawLine(w / 2f - dp(4.5f), bodyBottom, w / 2f, h - dp(0.5f), border)
        canvas.drawLine(w / 2f + dp(4.5f), bodyBottom, w / 2f, h - dp(0.5f), border)
        tp.alpha = a
        val fm = tp.fontMetrics
        val baseline = (dp(1f) + bodyBottom) / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, w / 2f, baseline, tp)
    }
}


/**
 * full-screen, never-touchable layer placed BEHIND the clock, the character and toy windows.
 * Draws concert stage lights and full-screen drifting level-reward particles (confetti, snow, stars)
 * so they cover the whole round watch face instead of being clipped to the character's small window.
 */
@SuppressLint("ViewConstructor")
class EffectsOverlayView(context: Context, private val controller: PetController) : View(context) {
    init {
        setBackgroundColor(0)
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        controller.drawFullScreenEffects(canvas)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = false
}
