package com.cayadev.tizemikovaru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** Both characters together: the real simulation, without drawing. */
class DuoTest {

    private class Host : PetController.Host {
        val wins = HashMap<Hero, Int>()
        override fun requestFrame() {}
        override fun onClockMoved() {}
        override fun onRaceWon(winner: Hero): String {
            wins[winner] = (wins[winner] ?: 0) + 1
            return "${wins[Hero.TIZEMI] ?: 0} : ${wins[Hero.KOVARU] ?: 0}"
        }
    }

    private val host = Host()

    private fun controller(round: Boolean, lead: Hero = Hero.TIZEMI, duo: Boolean = true) =
        PetController(if (round) 2f else 2.75f).also {
            it.host = host
            it.wallClock = { java.util.Calendar.getInstance().apply { set(2026, 4, 20, 10, 15, 0) } }
            it.setScreenShape(round)
            if (round) it.setScreen(480, 480) else { it.setScreen(1080, 2400); it.setInsets(0, 90, 0, 130) }
            it.speechEnabled = true
            it.setCharacters(lead, duo, Look.STAGE)
        }

    private fun PetController.run(seconds: Float) {
        var t = 0f
        while (t < seconds) { update(0.033f); t += 0.033f }
    }

    private fun assertPartnerOnScreen(c: PetController) {
        val p = c.partner
        assertTrue("${p.act} at ${p.x},${p.y}",
            if (c.roundScreen) hypot(p.x - c.cx, p.y - c.cy) <= c.safeR
            else p.x in c.insetLeft..(c.screenW - c.insetRight) && p.y in c.insetTop..(c.screenH - c.insetBottom))
    }

    @Test fun `alone there is no partner`() {
        val c = controller(round = true, duo = false)
        c.run(30f)
        assertFalse(c.partner.shown)
        assertFalse(c.partner.hit(c.partner.x, c.partner.y))
    }

    @Test fun `the partner is always the other one`() {
        for (hero in Hero.values()) {
            val c = controller(round = true, lead = hero)
            assertEquals(hero, c.hero)
            assertEquals(hero.other, c.partner.hero)
        }
    }

    @Test fun `both stay on screen for ten minutes of throwing them around`() {
        for (round in listOf(true, false)) {
            val c = controller(round)
            repeat(18_000) {
                c.update(0.033f)
                if (it % 900 == 0) { c.partner.onDragStart(c.partner.x, c.partner.y); c.partner.onRelease(6000f, -5000f) }
                if (it % 1100 == 0) { c.onPetDragStart(c.mx, c.my); c.onPetRelease(-6000f, 4000f) }
                if (it % 1700 == 0) c.throwToy()
                assertPartnerOnScreen(c)
            }
        }
    }

    @Test fun `they walk up to each other, wave and high five`() {
        val c = controller(round = true)
        var met = 0
        var before = false
        repeat(12_000) {
            c.update(0.033f)
            val now = c.partner.together
            if (now && !before) {
                met++
                assertEquals(PetState.MEET, c.state)
                assertTrue(abs(c.partner.x - c.mx) < c.petSize)
                assertTrue("face each other", c.facingRight == c.partner.x > c.mx && c.partner.facingRight != c.facingRight)
            }
            before = now
        }
        assertTrue("met $met times", met >= 2)
    }

    @Test fun `a thrown toy is caught by one of them and both win sometimes`() {
        for (round in listOf(true, false)) {
            host.wins.clear()
            repeat(40) {
                val c = controller(round, lead = if (it % 2 == 0) Hero.TIZEMI else Hero.KOVARU)
                c.run(1f)
                c.throwToy()
                assertTrue(c.toyActive)
                var t = 0f
                while (c.toyActive && t < 40f) { c.update(0.033f); t += 0.033f }
                assertFalse("nobody caught it", c.toyActive)
            }
            val total = host.wins.values.sum()
            assertTrue("$total races counted", total >= 34)
            for (h in Hero.values()) assertTrue("$h won ${host.wins}", (host.wins[h] ?: 0) >= 4)
        }
    }

    @Test fun `both dance and both stop`() {
        val c = controller(round = true)
        c.startConcert()
        c.run(3f)
        assertEquals(Partner.Act.DANCE, c.partner.act)
        assertTrue(abs(c.partner.x - c.mx) > c.petSize * 0.4f)
        c.stopConcert()
        c.run(4f)
        assertFalse(c.partner.act == Partner.Act.DANCE)
    }

    @Test fun `the partner steps aside for games and is not in the way of hide and seek`() {
        val c = controller(round = true)
        c.playGame(MiniGame.RAIN)
        c.run(4f)
        assertEquals(Partner.Act.WATCH, c.partner.act)
        c.quiet()
        c.playGame(MiniGame.HIDE)
        c.run(1f)
        assertFalse(c.partner.shown)
        c.quiet()
        c.run(0.1f)
        assertTrue(c.partner.shown)
    }

    @Test fun `switching to one character sends the other one away`() {
        val c = controller(round = true)
        c.run(5f)
        c.setCharacters(Hero.KOVARU, false, Look.NEON)
        c.run(5f)
        assertEquals(Hero.KOVARU, c.hero)
        assertFalse(c.partner.shown)
        assertEquals(Look.palette(Hero.KOVARU, Look.NEON).accent, c.look.accent)
    }

    @Test fun `quiet lets go of the partner`() {
        val c = controller(round = true)
        c.partner.onDragStart(c.partner.x, c.partner.y)
        assertTrue(c.partner.held)
        assertTrue(c.isUserInteracting())
        c.quiet()
        assertFalse(c.partner.held)
        assertFalse(c.isUserInteracting())
    }

    @Test fun `the partner answers a tap with its own line`() {
        val c = controller(round = true)
        c.turkish = true
        c.partner.onTap()
        assertTrue(c.partnerSpeaks)
        val own = Lines.all(Hero.KOVARU, Say.HELLO, true) + Lines.all(Hero.KOVARU, Say.POKE, true)
        assertTrue(c.speechText in own)
    }
}
