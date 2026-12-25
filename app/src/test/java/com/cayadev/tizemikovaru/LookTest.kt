package com.cayadev.tizemikovaru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LookTest {

    private val res = File("src/main/res").let { if (it.isDirectory) it else File("app/src/main/res") }

    @Test fun `every outfit of both characters has all its drawings`() {
        for (hero in Hero.values()) for (outfit in Look.OUTFITS) {
            for (pose in Pose.values()) {
                val name = Look.drawableName(hero, outfit, pose)
                assertTrue(name, File(res, "drawable-nodpi/$name.webp").isFile)
            }
            assertTrue(File(res, "drawable-nodpi/portrait_${hero.id}_$outfit.webp").isFile)
        }
    }

    @Test fun `hats have a place on every drawing`() {
        for (hero in Hero.values()) for (pose in Pose.values()) {
            val head = Look.head(hero, pose)
            assertTrue("$hero $pose", head.x in -0.35f..0.35f && head.y in -0.5f..-0.2f)
        }
    }

    @Test fun `an unknown outfit or character falls back to one that exists`() {
        assertEquals(Look.STAGE, Look.outfitOrDefault("shimeji"))
        assertEquals(Look.STAGE, Look.outfitOrDefault(null))
        assertEquals(Hero.TIZEMI, Hero.of(null))
        assertEquals(Hero.KOVARU, Hero.of("kovaru"))
        assertEquals(Hero.KOVARU, Hero.TIZEMI.other)
    }

    @Test fun `both have something of their own to say in both languages`() {
        for (say in Say.values()) for (turkish in listOf(true, false)) {
            val t = Lines.all(Hero.TIZEMI, say, turkish)
            val k = Lines.all(Hero.KOVARU, say, turkish)
            assertTrue("$say", t.isNotEmpty() && k.isNotEmpty())
            assertNotEquals("$say", t.toList(), k.toList())
            for (line in t + k) assertTrue("too long for a watch: $line", line.length in 1..34)
        }
    }

    /** WCAG contrast of the accent against the cloth it is drawn on. */
    @Test fun `accents are readable on the dark cloth`() {
        fun lum(c: Int): Double {
            fun ch(shift: Int): Double {
                val v = ((c shr shift) and 0xFF) / 255.0
                return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * ch(16) + 0.7152 * ch(8) + 0.0722 * ch(0)
        }
        for (hero in Hero.values()) for (outfit in Look.OUTFITS) {
            val p = Look.palette(hero, outfit)
            val ratio = (lum(p.accent) + 0.05) / (lum(p.ink) + 0.05)
            assertTrue("$hero $outfit $ratio", ratio >= 4.0)
        }
    }
}
