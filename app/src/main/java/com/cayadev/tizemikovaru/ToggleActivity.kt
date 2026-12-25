package com.cayadev.tizemikovaru

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/**
 * Invisible one-tap switch. Opened from the watch's app list ("the character On/Off"), a hardware
 * button shortcut, a phone app shortcut or an automation app; toggles the character and closes at once.
 */
class ToggleActivity : Activity() {

    companion object {
        const val ACTION_SHOW = "com.cayadev.tizemikovaru.action.SHOW"
        const val ACTION_HIDE = "com.cayadev.tizemikovaru.action.HIDE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val on = when (intent?.action) {
            ACTION_SHOW -> true
            ACTION_HIDE -> false
            else -> !PetSwitch.isOn(this)
        }
        PetSwitch.set(this, on)
        if (on && !PetSwitch.isServiceEnabled(this)) {
            // nothing can be drawn until the accessibility service is on: take the user there
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            Toast.makeText(this, if (on) R.string.toast_pet_on else R.string.toast_pet_off, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
