package com.cayadev.tizemikovaru

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Phone Quick Settings tile that shows and switches the character. */
class PetQuickSettingsTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val serviceOn = PetSwitch.isServiceEnabled(this)
        if (!serviceOn) {
            PetSwitch.set(this, true)
            render()
            openSettings()
            return
        }
        PetSwitch.set(this, !PetSwitch.isOn(this))
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        val serviceOn = PetSwitch.isServiceEnabled(this)
        val on = serviceOn && PetSwitch.isOn(this)
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        tile.subtitle = getString(
            when {
                !serviceOn -> R.string.tile_service_off
                on -> R.string.tile_state_on
                else -> R.string.tile_state_off
            }
        )
        tile.contentDescription = tile.label.toString() + ", " + tile.subtitle
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openSettings() {
        val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(i)
        }
    }
}
