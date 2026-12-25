package com.cayadev.tizemikovaru

import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture

/** Wear OS tile (swipe left from the watch face) with one big button that switches the characters on and off. */
class PetTileService : TileService() {

    private companion object {
        const val IMG_ON = "pet_on"
        const val IMG_OFF = "pet_off"
        const val WHITE = 0xFFF6F1EC.toInt()
        const val DARK = 0xFF16141B.toInt()
        const val GREY = 0xFFA9A3B0.toInt()
    }

    /** Pictures and colours follow the leading character and its outfit; a new name makes the watch load them again. */
    private fun resourcesVersion(): String = Prefs.get(this).let { Prefs.lead(it).id + "-" + Prefs.outfit(it) }

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        // a tap on the button arrives here as the id of the clicked element
        PetSwitch.applyTap(Prefs.get(this), requestParams.currentState.lastClickableId)
        return immediate(
            TileBuilders.Tile.Builder()
                .setResourcesVersion(resourcesVersion())
                .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout()))
                .build()
        )
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> = immediate(
        ResourceBuilders.Resources.Builder()
            .setVersion(resourcesVersion())
            .addIdToImageMapping(IMG_ON, image(drawing(Pose.WAVE, R.drawable.tizemi_sahne_wave)))
            .addIdToImageMapping(IMG_OFF, image(drawing(Pose.SLEEP, R.drawable.tizemi_sahne_sleep)))
            .build()
    )

    private fun drawing(pose: Pose, fallback: Int): Int {
        val p = Prefs.get(this)
        val id = resources.getIdentifier(Look.drawableName(Prefs.lead(p), Prefs.outfit(p), pose), "drawable", packageName)
        return if (id != 0) id else fallback
    }

    private fun layout(): LayoutElementBuilders.LayoutElement {
        val serviceOn = PetSwitch.isServiceEnabled(this)
        val on = serviceOn && PetSwitch.isOn(this)
        val title = getString(
            when {
                !serviceOn -> R.string.tile_service_off
                on -> R.string.toast_pet_on
                else -> R.string.toast_pet_off
            }
        )
        val button = getString(
            when {
                !serviceOn -> R.string.tile_open_settings
                on -> R.string.tile_turn_off
                else -> R.string.tile_turn_on
            }
        )
        val column = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(
                LayoutElementBuilders.Image.Builder()
                    .setResourceId(if (on) IMG_ON else IMG_OFF)
                    .setWidth(dp(64f)).setHeight(dp(64f))
                    .build()
            )
            .addContent(text(title, 15f, if (on) WHITE else GREY))
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(8f)).build())
            .addContent(button(button, highlighted = !on, openSettings = !serviceOn))
            .build()
        return LayoutElementBuilders.Box.Builder()
            .setWidth(expand()).setHeight(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(column)
            .build()
    }

    private fun button(label: String, highlighted: Boolean, openSettings: Boolean): LayoutElementBuilders.LayoutElement {
        val look = Prefs.palette(Prefs.get(this))
        val action: ActionBuilders.Action = if (openSettings) {
            ActionBuilders.LaunchAction.Builder().setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName(MainActivity::class.java.name)
                    .build()
            ).build()
        } else {
            ActionBuilders.LoadAction.Builder().build()
        }
        val clickable = ModifiersBuilders.Clickable.Builder()
            .setId(if (openSettings) "settings" else PetSwitch.tapId(Prefs.get(this)))
            .setOnClick(action)
            .build()
        return LayoutElementBuilders.Box.Builder()
            .setWidth(dp(112f)).setHeight(dp(48f))
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(clickable)
                    .setSemantics(ModifiersBuilders.Semantics.Builder().setContentDescription(label).build())
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(if (highlighted) look.accent else look.ink))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(24f)).build())
                            .build()
                    )
                    .build()
            )
            .addContent(text(label, 16f, if (highlighted) DARK else WHITE))
            .build()
    }

    private fun text(value: String, size: Float, color: Int) = LayoutElementBuilders.Text.Builder()
        .setText(value)
        .setMaxLines(1)
        .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
                .setSize(sp(size))
                .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                .setColor(argb(color))
                .build()
        )
        .build()

    private fun image(resId: Int) = ResourceBuilders.ImageResource.Builder()
        .setAndroidResourceByResId(
            ResourceBuilders.AndroidImageResourceByResId.Builder().setResourceId(resId).build()
        )
        .build()

    private fun <T : Any> immediate(value: T): ListenableFuture<T> =
        CallbackToFutureAdapter.getFuture { it.set(value); "pet tile" }
}
