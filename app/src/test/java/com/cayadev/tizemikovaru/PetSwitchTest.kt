package com.cayadev.tizemikovaru

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetSwitchTest {

    @Test fun `the characters are on until somebody switches them off`() {
        assertTrue(Prefs.petEnabled(FakePrefs()))
    }

    @Test fun `switching off is on disk at once and survives a restart`() {
        val p = FakePrefs()
        PetSwitch.set(p, false)
        assertFalse(Prefs.petEnabled(p))
        assertFalse(Prefs.petEnabled(p.reopen()))
        PetSwitch.set(p, true)
        assertTrue(Prefs.petEnabled(p.reopen()))
    }

    @Test fun `setting the same value again changes nothing`() {
        val p = FakePrefs()
        assertFalse(PetSwitch.set(p, true))
        assertEquals(0, Prefs.enabledSeq(p))
    }

    @Test fun `a tile tap toggles once and an old tap is ignored`() {
        val p = FakePrefs()
        val tap = PetSwitch.tapId(p)
        assertTrue(PetSwitch.applyTap(p, tap))
        assertFalse(Prefs.petEnabled(p))
        // the system may deliver the same clicked id with a later refresh
        assertFalse(PetSwitch.applyTap(p, tap))
        assertFalse(Prefs.petEnabled(p))
        // also after the user switched it back on somewhere else
        PetSwitch.set(p, true)
        assertFalse(PetSwitch.applyTap(p, tap))
        assertTrue(Prefs.petEnabled(p))
    }

    @Test fun `empty and unknown tile ids do nothing`() {
        val p = FakePrefs()
        assertFalse(PetSwitch.applyTap(p, ""))
        assertFalse(PetSwitch.applyTap(p, "settings"))
        assertTrue(Prefs.petEnabled(p))
    }

    @Test fun `broken stored values fall back to defaults`() {
        val p = FakePrefs()
        p.edit().putString(Prefs.KEY_FOCUS_MINUTES, "7").putString(Prefs.KEY_OPACITY, "x")
            .putString(Prefs.KEY_ANIM_SPEED, "warp").commit()
        assertEquals(25L * 60_000L, Prefs.focusDurationMs(p))
        assertEquals(1f, Prefs.opacityAlpha(p), 0f)
        assertEquals(Prefs.ANIM_SMOOTH, Prefs.animSpeed(p))
    }
}
