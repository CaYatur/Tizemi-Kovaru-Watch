package com.cayadev.tizemikovaru

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Duo mode: the second character. A small life of its own (walks, sits on the clock, naps, can be tapped,
 * carried and thrown) plus everything the two do together: greeting, dancing, concerts and the race for
 * the toy. The first character, the clock, the games and all effects stay in [PetController].
 */
class Partner(private val c: PetController, private val rnd: Random) {

    enum class Act { IDLE, WALK, MEET, REACT, HAPPY, SULK, HELD, FLUNG, BONK, SLEEP, SIT, DANCE, CHASE, WATCH }

    var enabled = false; private set
    val hero: Hero get() = c.hero.other
    var act = Act.IDLE; private set
    var x = 0f; private set
    var y = 0f; private set
    var pose = Pose.IDLE; private set
    var facingRight = false; private set
    var rotation = 0f; private set
    var scaleX = 1f; private set
    var scaleY = 1f; private set
    var bob = 0f; private set

    private var t = 0f              // time in the current act
    private var clock = rnd.nextFloat() * 10f
    private var decideAt = 2f
    private var blinkAt = 3f
    private var targetX = 0f
    private var targetY = 0f
    private var vx = 0f
    private var vy = 0f
    private var grabDX = 0f
    private var swing = 0f
    private var swingVel = 0f
    private var dragSpeed = 0f
    private var lastDragX = 0f
    private var raceSpeed = 2.4f
    private var meetIn = 6f
    private var squash = 0f
    private var seated = false

    /** Hidden while the first one plays hide and seek, so nobody taps the wrong character. */
    val shown: Boolean get() = enabled && !c.isHidingInGame()
    val held: Boolean get() = enabled && act == Act.HELD
    val airborne: Boolean get() = act == Act.HELD || act == Act.FLUNG
    val meeting: Boolean get() = enabled && act == Act.MEET
    /** The two stand face to face: both wave, then a high five. */
    var together = false; private set
    var togetherFor = 0f; private set
    val calm: Boolean get() = !enabled || act == Act.IDLE || act == Act.SLEEP || act == Act.WATCH

    fun enable(on: Boolean) {
        if (enabled == on) return
        enabled = on
        reset()
    }

    fun reset() {
        val p = c.place(c.cx + (if (c.mx > c.cx + 1f) -1f else 1f) * c.petSize * 0.95f, c.my)
        x = p[0]; y = p[1]
        vx = 0f; vy = 0f; swing = 0f; squash = 0f
        meetIn = 5f + rnd.nextFloat() * 5f
        go(Act.IDLE)
    }

    fun keepInside() { val p = c.place(x, y); x = p[0]; y = p[1] }

    private fun go(a: Act) {
        act = a
        t = 0f
        together = false
        togetherFor = 0f
        seated = false
        decideAt = 1.6f + rnd.nextFloat() * 2.6f
        rotation = 0f
    }

    // ---------------------------------------------------------------- touches

    fun hit(px: Float, py: Float) = c.partnerHit(px, py)

    fun onTap() {
        if (airborne) return
        c.addFriendship(1)
        if (c.concertActive) { c.stopConcert(); return }
        go(Act.REACT)
        c.sayAs(this, if (rnd.nextBoolean()) Say.HELLO else Say.POKE, true)
    }

    fun onDoubleTap() {
        if (airborne) return
        go(Act.HAPPY)
        repeat(7) { c.heartFor(this, true) }
        c.sayAs(this, Say.LOVE, true)
        c.host?.onHaptic(PetController.HAPTIC_HAPPY)
        c.addFriendship(2)
    }

    fun onLongPress() = c.throwToy(this)

    fun onDragStart(px: Float, py: Float) {
        c.host?.onHaptic(PetController.HAPTIC_GRAB)
        grabDX = (x - px).coerceIn(-c.petSize * 0.6f, c.petSize * 0.6f)
        lastDragX = px
        dragSpeed = 0f; swing = 0f; swingVel = 0f; vx = 0f; vy = 0f
        go(Act.HELD)
    }

    fun onDrag(px: Float, py: Float, dt: Float) {
        if (act != Act.HELD || !px.isFinite() || !py.isFinite()) return
        dragSpeed = dragSpeed * 0.6f + ((px - lastDragX) / dt.coerceAtLeast(0.008f)).coerceIn(-c.px(4000f), c.px(4000f)) * 0.4f
        lastDragX = px
        x = px + grabDX; y = py + c.petSize * 0.25f
        keepInside()
    }

    fun onRelease(rvx: Float, rvy: Float) {
        if (act != Act.HELD) return
        val speed = hypot(rvx, rvy)
        if (speed.isFinite() && speed > c.px(450f)) fling(rvx, rvy) else go(Act.IDLE)
    }

    fun fling(fvx: Float, fvy: Float) {
        vx = fvx.coerceIn(-c.px(3500f), c.px(3500f))
        vy = fvy.coerceIn(-c.px(3500f), c.px(3500f))
        facingRight = vx > 0f
        go(Act.FLUNG)
        c.sayAs(this, Say.FLUNG)
    }

    fun letGo() { if (act == Act.HELD) go(Act.IDLE) }

    // ---------------------------------------------------------------- things the first one tells

    fun onToyThrown() { raceSpeed = 2.15f + rnd.nextFloat() * 0.55f }

    fun onLostRace() { if (enabled && !airborne) { go(Act.SULK); c.sayAs(this, Say.LOSE) } }

    fun cheer() { if (enabled && !airborne && act != Act.MEET) go(Act.HAPPY) }

    // ---------------------------------------------------------------- simulation

    private fun speed() = c.px(55f) * c.scale * hero.pace * (if (c.isTired) 0.7f else 1f)

    private fun moveTo(tx: Float, ty: Float, dt: Float, speed: Float): Boolean {
        val p = c.place(tx, ty)
        val dx = p[0] - x; val dy = p[1] - y
        val d = hypot(dx, dy)
        if (d < c.px(3f)) return true
        val step = min(d, speed * dt)
        x += dx / d * step; y += dy / d * step
        if (abs(dx) > c.px(2f)) facingRight = dx > 0f
        return d - step < c.px(3f)
    }

    private fun walkPose() { pose = if ((clock / 0.18f).toInt() % 2 == 0) Pose.WALK1 else Pose.WALK2 }

    private fun stride(amount: Float = 0.045f) {
        walkPose()
        bob = -abs(sin(clock * 16f)) * c.petSize * amount
        rotation = sin(clock * 16f) * 5f
    }

    fun update(dt: Float) {
        if (!enabled) return
        t += dt
        clock += dt
        bob = 0f; scaleX = 1f; scaleY = 1f; rotation = 0f

        if (!airborne && act != Act.BONK) follow()

        when (act) {
            Act.IDLE -> idle(dt)
            Act.WALK -> {
                stride()
                if (moveTo(targetX, targetY, dt, speed()) || t > 5f) go(Act.IDLE)
            }
            Act.MEET -> meet(dt)
            Act.REACT -> {
                pose = Pose.WAVE
                rotation = sin(t * 9f) * 3.5f
                if (t > 1.5f) go(Act.IDLE)
            }
            Act.HAPPY -> {
                pose = Pose.HAPPY
                bob = -abs(sin(t / 1.6f * PI * 3f)) * c.petSize * 0.13f * (1f - t / 1.6f).coerceAtLeast(0f)
                if (t > 1.6f) go(Act.IDLE)
            }
            Act.SULK -> {
                pose = Pose.POKE
                rotation = sin(t * 26f) * 3f * (1f - t / 1.3f).coerceAtLeast(0f)
                if (t > 1.3f) go(Act.IDLE)
            }
            Act.HELD -> {
                pose = Pose.HELD
                val aim = (-dragSpeed / c.px(900f) * 28f).coerceIn(-38f, 38f)
                swingVel += ((aim - swing) * 60f - swingVel * 7f) * dt
                swing += swingVel * dt
                dragSpeed *= Math.pow(0.05, dt.toDouble()).toFloat()
                rotation = swing
            }
            Act.FLUNG -> fly(dt)
            Act.BONK -> {
                pose = Pose.BONK
                rotation = sin(t * 22f) * 9f * (1f - t / 1.4f).coerceAtLeast(0f)
                if (t > 1.4f) go(Act.IDLE)
            }
            Act.SLEEP -> {
                pose = Pose.SLEEP
                scaleY = 1f + sin(clock * 1.4f) * 0.02f
                if (t > 22f && !c.focusActive) go(Act.IDLE)
            }
            Act.SIT -> sit(dt)
            Act.DANCE -> dance(dt)
            Act.CHASE -> chase(dt)
            Act.WATCH -> watch(dt)
        }
        if (squash > 0f) {
            squash = (squash - dt * 4f).coerceAtLeast(0f)
            val s = sin(squash * PI) * 0.22f * squash
            scaleX *= 1f + s; scaleY *= 1f - s
        }
        if (!x.isFinite() || !y.isFinite()) { x = c.cx; y = c.cy; go(Act.IDLE) }
        keepApart(dt)
        keepInside()
    }

    /** What the first character is doing decides most of it. */
    private fun follow() {
        val want = when {
            c.extras.game != null -> Act.WATCH
            c.concertActive || c.state == PetState.DANCE -> Act.DANCE
            c.toyActive -> Act.CHASE
            c.focusActive -> Act.SLEEP
            else -> null
        }
        if (want != null) { if (act != want && !(act == Act.HAPPY && want != Act.CHASE)) go(want) }
        else if (act == Act.WATCH || act == Act.DANCE || act == Act.CHASE) go(Act.IDLE)
    }

    private fun idle(dt: Float) {
        val breath = sin(clock * 1.9f + 1f)
        blinkAt -= dt
        if (blinkAt < -0.13f) blinkAt = 2.2f + rnd.nextFloat() * 3f
        pose = if (blinkAt < 0f) Pose.BLINK else Pose.IDLE
        bob = breath * c.px(1.5f)
        scaleY = 1f + breath * 0.014f
        rotation = sin(clock * 0.8f) * 1.6f
        facingRight = c.mx > x
        meetIn -= dt
        if (meetIn <= 0f && c.readyToMeet()) { go(Act.MEET); return }
        if (t < decideAt) return
        val roll = rnd.nextFloat()
        val sleepy = c.isTired || c.isNight
        when {
            sleepy && roll < 0.65f -> { go(Act.SLEEP); c.sayAs(this, Say.SLEEP) }
            roll < 0.55f -> {
                val p = c.somewhere(x, y)
                targetX = p[0]; targetY = p[1]
                go(Act.WALK)
            }
            roll < 0.72f && c.clockFree() -> go(Act.SIT)
            roll < 0.80f -> go(Act.SLEEP)
            else -> decideAt = t + 1.5f + rnd.nextFloat() * 2f
        }
    }

    private fun meet(dt: Float) {
        if (!together) {
            if (!c.readyToMeet() || t > 7f) { meetIn = 9f; go(Act.IDLE); return }
            stride()
            val side = if (x < c.mx) -1f else 1f
            val near = moveTo(c.mx + side * c.petSize * 0.68f, c.my, dt, speed() * 1.5f)
            if (near || abs(x - c.mx) < c.petSize * 0.74f && abs(y - c.my) < c.petSize * 0.2f) {
                together = true
                togetherFor = 0f
                facingRight = c.mx > x
                c.onPartnerArrived()
                c.sayAs(this, Say.MEET, true)
            }
            return
        }
        togetherFor += dt
        facingRight = c.mx > x
        if (togetherFor < WAVE_S) {
            pose = Pose.WAVE
            rotation = sin(togetherFor * 9f) * 3.5f
        } else {
            // high five
            pose = Pose.HAPPY
            bob = -abs(sin((togetherFor - WAVE_S) / FIVE_S * PI * 2f)) * c.petSize * 0.12f
        }
        if (togetherFor > WAVE_S + FIVE_S) { meetIn = 25f + rnd.nextFloat() * 35f; go(Act.IDLE) }
    }

    private fun fly(dt: Float) {
        pose = Pose.FLUNG
        vy += c.px(260f) * dt
        x += vx * dt; y += vy * dt
        val b = c.bounce(x, y, vx, vy)
        x = b[0]; y = b[1]; vx = b[2]; vy = b[3]
        val drag = Math.pow(0.55, dt.toDouble()).toFloat()
        vx *= drag; vy *= drag
        if (b[4] > 0f) { squash = 1f; if (abs(vx) > c.px(5f)) facingRight = vx > 0f }
        rotation = (vx / c.px(60f)).coerceIn(-35f, 35f)
        if (b[4] > c.px(750f)) {
            go(Act.BONK)
            c.host?.onHaptic(PetController.HAPTIC_BONK)
            c.sayAs(this, Say.BONK)
        } else if (hypot(vx, vy) < c.px(40f) && t > 0.4f || t > 6f) go(Act.IDLE)
    }

    private fun sit(dt: Float) {
        if (!c.clockFree() || t > 9f) { y += c.petSize * 0.5f; go(Act.IDLE); return }
        val seatY = c.clockY - c.clockH * 0.40f - c.petSize * 0.20f
        if (!seated) {
            stride()
            if (moveTo(c.clockX, c.clockY + c.clockH * 0.4f + c.petSize * 0.47f, dt, speed() * 1.2f) || t > 6f) { seated = true; t = 0f }
            return
        }
        pose = Pose.SIT
        x += (c.clockX - x) * min(1f, dt * 12f)
        y += (seatY - y) * min(1f, dt * 12f)
        rotation = sin(clock * 2.5f) * 3f
    }

    private fun dance(dt: Float) {
        val spot = c.danceSpot()
        moveTo(spot[0], spot[1], dt, speed() * 2.4f)
        // mirror image of the first dancer
        pose = when (c.pose) { Pose.DANCE1 -> Pose.DANCE2; Pose.DANCE2 -> Pose.DANCE1; else -> c.pose }
        facingRight = !c.facingRight
        bob = c.bob
        rotation = -c.rotation
        scaleY = c.scaleY
    }

    private fun chase(dt: Float) {
        val d = hypot(c.toyX - x, c.toyY - y)
        if (c.toyHeld && d < c.petSize * 0.62f) {
            val hop = abs(sin(clock * 13f))
            pose = if ((clock * 2.6f).toInt() % 2 == 0) Pose.HAPPY else Pose.GRAB
            facingRight = c.toyX > x
            bob = -hop * c.petSize * 0.13f
            return
        }
        stride(0.06f)
        moveTo(c.toyX, c.toyY + c.petSize * 0.08f, dt, speed() * raceSpeed)
        if (d < c.petSize * 0.42f + c.toyRadius && c.tryCatch(this)) {
            go(Act.HAPPY)
            repeat(6) { c.heartFor(this, true) }
        }
    }

    /** Cheers from the side while a game is running. */
    private fun watch(dt: Float) {
        val spot = c.watchSpot()
        if (!moveTo(spot[0], spot[1], dt, speed() * 1.8f)) { stride(); return }
        facingRight = c.mx > x
        val glad = c.cheering
        pose = if (glad) Pose.HAPPY else Pose.IDLE
        bob = -abs(sin(clock * (if (glad) 14f else 3f))) * c.petSize * (if (glad) 0.09f else 0.02f)
    }

    /** Two characters never stand inside each other for long. */
    private fun keepApart(dt: Float) {
        if (airborne || act == Act.SIT || act == Act.WATCH || c.isBusyWithUser()) return
        val dx = x - c.mx; val dy = y - c.my
        val close = act == Act.MEET || act == Act.DANCE
        val want = min(c.petSize * (if (close) 0.52f else 0.62f), c.sideRoom() * 0.92f)
        if (abs(dx) >= want || abs(dy) >= c.petSize * 0.7f) return
        val dir = if (dx >= 0f) 1f else -1f
        val step = min(want - abs(dx), c.px(70f) * c.scale * dt)
        val before = x
        if (!close || together) { x += dir * step; keepInside() }
        // at the edge of the screen the other one makes room
        val rest = step - abs(x - before)
        if (rest > 0.01f) c.makeRoom(-dir * rest)
    }

    companion object {
        const val WAVE_S = 1.5f
        const val FIVE_S = 1.1f
        private const val PI = Math.PI.toFloat()
    }
}
