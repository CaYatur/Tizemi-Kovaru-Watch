package com.cayadev.tizemikovaru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** From tiny to filling the screen: what the size setting means and that everything still works at the largest one. */
class SizeTest {

    private class Host : PetController.Host {
        override fun requestFrame() {}
        override fun onClockMoved() {}
    }

    private fun watch(duo: Boolean, size: String? = null, percent: Int = 0) = PetController(2f).also {
        it.host = Host()
        it.wallClock = { java.util.Calendar.getInstance().apply { set(2026, 4, 20, 10, 15, 0) } }
        it.setScreenShape(true)
        it.setScreen(480, 480)
        it.speechEnabled = true
        it.setSize(size, percent)
        it.setCharacters(Hero.TIZEMI, duo, Look.STAGE)
    }

    /** A Redmi Note 9 Pro. */
    private fun phone(duo: Boolean, size: String? = null, percent: Int = 0) = PetController(2.75f).also {
        it.host = Host()
        it.wallClock = { java.util.Calendar.getInstance().apply { set(2026, 4, 20, 10, 15, 0) } }
        it.phone = true
        it.setScreenShape(false)
        it.setScreen(1080, 2400); it.setInsets(0, 90, 0, 130)
        it.speechEnabled = true
        it.setSize(size, percent)
        it.setCharacters(Hero.KOVARU, duo, Look.STAGE)
    }

    private val all = listOf(20, 55, 75, 100, 150)

    /** Head, feet and most of the body stay on the screen. */
    private fun assertOnScreen(c: PetController, x: Float, y: Float, what: String) {
        if (c.roundScreen) {
            // the middle line of the figure, from the head to the feet
            for (dy in floatArrayOf(-0.42f, 0f, 0.42f))
                assertTrue("$what at $x,$y size ${c.petSize}", hypot(x - c.cx, y + dy * c.petSize - c.cy) <= c.safeR + 6f)
        } else {
            assertTrue("$what x=$x size ${c.petSize}", x - c.petSize * 0.23f >= -1f && x + c.petSize * 0.23f <= c.screenW + 1f)
            assertTrue("$what y=$y size ${c.petSize}", y - c.petSize * 0.47f >= c.insetTop - 1f && y + c.petSize * 0.47f <= c.screenH - c.insetBottom + 1f)
        }
    }

    // ---------------------------------------------------------------- what a size means

    @Test fun `watches keep their size and phones start bigger`() {
        assertEquals(480 * 0.33f, watch(false).petSize, 0.5f)
        assertEquals(480 * 0.33f, watch(true).petSize, 0.5f)
        assertEquals(1080 * 0.55f, phone(false).petSize, 1f)
        assertEquals(1080 * 0.55f, phone(true).petSize, 1f)
    }

    @Test fun `a size that was chosen before the update stays what it was`() {
        assertEquals(1080 * 0.33f, phone(false, Prefs.SIZE_MEDIUM).petSize, 1f)
        assertEquals(1080 * 0.40f, phone(false, Prefs.SIZE_LARGE).petSize, 1f)
        assertEquals(1080 * 0.50f, phone(false, Prefs.SIZE_GIANT).petSize, 1f)
        assertEquals(480 * 0.50f, watch(false, Prefs.SIZE_GIANT).petSize, 1f)
    }

    @Test fun `the slider wins over the named size and has limits`() {
        assertEquals(1080 * 1.2f, phone(false, Prefs.SIZE_SMALL, 120).petSize, 1f)
        assertEquals(1080 * 1.5f, phone(false, null, 400).petSize, 1f)
        assertEquals("two of them have to fit next to each other", 1080f, phone(true, null, 150).petSize, 1f)
        assertEquals(480 * 0.75f, watch(false, null, 150).petSize, 1f)
        assertEquals(480 * 0.55f, watch(true, null, 150).petSize, 1f)
        assertEquals(1080 * 0.2f, phone(false, null, 3).petSize, 1f)
    }

    @Test fun `every name is bigger than the one before`() {
        for (make in listOf(::watch, ::phone)) {
            val sizes = Prefs.PET_SIZES.map { make(false, it, 0).petSize }
            assertEquals(sizes.sorted().distinct(), sizes)
        }
    }

    @Test fun `on its side the phone shows the whole figure`() {
        val c = phone(false, null, 150)
        c.setScreen(2400, 1080); c.setInsets(90, 60, 130, 0)
        assertTrue(c.petSize <= 1020f)
        repeat(600) { c.update(0.033f); assertOnScreen(c, c.mx, c.my, "${c.state}") }
        c.setScreen(1080, 2400); c.setInsets(0, 90, 0, 130)
        assertEquals("upright again it is as big as before", 1620f, c.petSize, 1f)
        repeat(600) { c.update(0.033f); assertOnScreen(c, c.mx, c.my, "${c.state}") }
    }

    // ---------------------------------------------------------------- life at every size

    @Test fun `ten minutes of walking, throwing and playing at every size`() {
        for (make in listOf(::watch, ::phone)) for (duo in listOf(false, true)) for (percent in all) {
            val c = make(duo, null, percent)
            repeat(6_000) {
                c.update(0.1f)
                if (it % 300 == 0) { c.onPetDragStart(c.mx, c.my); c.onPetDrag(c.cx, 0f, 0.03f); c.onPetRelease(-6000f, 4000f) }
                if (it % 700 == 0) c.throwToy()
                if (it % 1100 == 0) c.triggerSteal()
                if (it % 1300 == 0) c.startConcert()
                if (duo && it % 500 == 0) { c.partner.onDragStart(c.partner.x, c.partner.y); c.partner.onRelease(6000f, -5000f) }
                assertOnScreen(c, c.mx, c.my, "${c.state} $percent%")
                if (duo) assertOnScreen(c, c.partner.x, c.partner.y, "${c.partner.act} $percent%")
            }
        }
    }

    @Test fun `two big ones do not stand inside each other`() {
        for (c in listOf(watch(true, null, 55), phone(true, null, 100), phone(true))) {
            repeat(300) { c.update(0.033f) }
            var close = 0
            repeat(9_000) {
                c.update(0.033f)
                // at the clock, on a chase or in the air they may cross
                val free = c.state in listOf(PetState.IDLE, PetState.WALK, PetState.MEET, PetState.DANCE) &&
                    c.partner.act in listOf(Partner.Act.IDLE, Partner.Act.WALK, Partner.Act.MEET, Partner.Act.SLEEP, Partner.Act.DANCE)
                if (free && abs(c.partner.x - c.mx) < c.petSize * 0.3f && abs(c.partner.y - c.my) < c.petSize * 0.5f) close++
            }
            assertTrue("$close of 9000 frames at ${c.petSize}", close < 1100)
        }
    }

    @Test fun `they still meet at the largest size`() {
        for (c in listOf(watch(true, null, 55), phone(true, null, 100))) {
            var met = 0
            var before = false
            repeat(12_000) {
                c.update(0.033f)
                if (c.partner.together && !before) met++
                before = c.partner.together
            }
            assertTrue("met $met times", met >= 2)
        }
    }

    @Test fun `the toy is caught at the largest size`() {
        for (c in listOf(watch(false, null, 75), watch(true, null, 55), phone(false, null, 150), phone(true, null, 100))) {
            c.throwToy()
            var t = 0f
            while (c.toyActive && t < 60f) { c.update(0.033f); t += 0.033f }
            assertFalse("size ${c.petSize}", c.toyActive)
        }
    }

    // ---------------------------------------------------------------- games

    @Test fun `games make big ones smaller for as long as they last`() {
        for (kind in MiniGame.KINDS) {
            val c = phone(false, null, 150)
            c.playGame(kind)
            assertEquals(kind, 540f, c.petSize, 1f)
            assertEquals("the chosen size does not change", 1620f, c.chosenSize(), 1f)
            repeat(300) { c.update(0.033f) }
            c.stopGame()
            assertEquals(kind, 1620f, c.petSize, 1f)
            assertOnScreen(c, c.mx, c.my, kind)
        }
    }

    @Test fun `the size comes back when a game ends by itself`() {
        val c = watch(false, null, 75)
        c.playGame(MiniGame.RAIN)
        assertEquals(192f, c.petSize, 1f)
        repeat(1_300) { c.update(0.033f) }
        assertEquals(360f, c.petSize, 1f)
        // small ones never change
        val small = watch(false)
        small.playGame(MiniGame.RAIN)
        assertEquals(480 * 0.33f, small.petSize, 0.5f)
    }

    // ---------------------------------------------------------------- touch

    @Test fun `a big one blocks only its own figure`() {
        val c = phone(false, null, 150)
        val b = c.petTouch(FloatArray(4))
        assertTrue(c.petHit(c.mx, c.my))
        assertTrue("wide ${b[2] - b[0]}", b[2] - b[0] < c.petSize * 0.62f)
        assertFalse("next to the figure the screen stays free", c.petHit(c.mx - c.petSize * 0.42f, c.my))
    }

    @Test fun `a small one is still easy to hit`() {
        val c = phone(true, null, 20)
        val b = c.petTouch(FloatArray(4))
        assertTrue((b[2] - b[0]) / 2.75f >= 48f && (b[3] - b[1]) / 2.75f >= 48f)
        val p = c.partnerTouch(FloatArray(4))
        assertTrue((p[2] - p[0]) / 2.75f >= 48f && (p[3] - p[1]) / 2.75f >= 48f)
    }

    @Test fun `the touch area follows the direction it faces`() {
        for (hero in Hero.values()) for (pose in Look.POSES.keys) {
            val b = Look.box(hero, pose)
            assertTrue("$hero $pose", b.l < 0f && b.t < 0f && b.r > 0f && b.b > 0f)
            assertTrue("$hero $pose", b.l >= -0.5f && b.t >= -0.5f && b.r <= 0.5f && b.b <= 0.5f)
            val h = Look.head(hero, pose)
            assertTrue("head of $hero $pose", h.x > b.l && h.x < b.r && h.y > b.t - 0.02f && h.y < 0f)
        }
    }

    @Test fun `only a big one goes behind the clock`() {
        assertFalse(watch(true).clockInFront)
        assertFalse(phone(false, Prefs.SIZE_MEDIUM).clockInFront)
        assertTrue(phone(false).clockInFront)
        assertTrue(watch(false, null, 75).clockInFront)
    }

    @Test fun `the clock leaves the face of a character that fills the screen`() {
        for (c in listOf(watch(false, null, 75), phone(false, null, 150))) {
            // in passing is fine, standing there is not
            var covered = 0; var longest = 0
            repeat(3_000) {
                c.update(0.033f)
                val calm = c.state == PetState.IDLE || c.state == PetState.WALK
                if (it > 60 && calm && abs(c.clockX - c.mx) < c.petSize * 0.3f &&
                    c.clockY > c.my - c.petSize * 0.4f && c.clockY + c.clockH * 0.4f < c.my) longest = maxOf(longest, ++covered)
                else covered = 0
            }
            assertTrue("$longest frames in a row", longest < 75)
        }
        // a small one simply walks around it
        val c = watch(false)
        val y = c.clockY
        c.setSize(null, 30)
        repeat(30) { c.update(0.033f) }
        assertEquals(y, c.clockY, 1f)
    }

    // ---------------------------------------------------------------- drawings

    @Test fun `sharp drawings are loaded only when they are needed`() {
        assertEquals(0, Sprites.largeSide(158f, duo = false, littleMemory = false))
        assertEquals("a watch never needs them", 0, Sprites.largeSide(360f, duo = false, littleMemory = false))
        assertEquals(640, Sprites.largeSide(594f, duo = true, littleMemory = false))
        assertEquals(960, Sprites.largeSide(1080f, duo = true, littleMemory = false))
        assertEquals(1280, Sprites.largeSide(1620f, duo = false, littleMemory = false))
        assertEquals(640, Sprites.largeSide(1620f, duo = false, littleMemory = true))
    }
}
