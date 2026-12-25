package com.cayadev.tizemikovaru

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

/**
 * Round-watch friendly settings screen (English + Turkish). Selector rows open a picker list.
 * The whole screen wears the colours of the leading character (Theme.Tizemi / Theme.Kovaru).
 */
class MainActivity : Activity() {

    companion object {
        /** True while this screen is showing, so the overlay does not mistake it for the watch face. */
        @Volatile var inForeground = false
            private set
        private const val SIZE_STEP = 5
    }

    private lateinit var prefs: SharedPreferences
    private var shownLead = Hero.TIZEMI
    private lateinit var switchPet: Switch
    private lateinit var statusPill: View
    private lateinit var statusDot: View
    private lateinit var statusValue: TextView
    private lateinit var btnAccessibility: Button
    private lateinit var enableHint: TextView
    private lateinit var lastForeground: TextView
    private lateinit var friendshipBadge: TextView

    // universal APK - phone layout only when this is NOT a watch and the screen is not round
    private var phoneLayout = false
    private val isPhoneDevice: Boolean
        get() = !Prefs.isWatchDevice(this)

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == Prefs.KEY_LAST_FOREGROUND) runOnUiThread { refreshLastForeground() }
        if (key == Prefs.KEY_FRIENDSHIP_XP) runOnUiThread { refreshFriendship() }
        if (key == Prefs.KEY_FOCUS_END_MS || key == Prefs.KEY_FOCUS_MINUTES) runOnUiThread { refreshFocusButton() }
        if (key == Prefs.KEY_ENABLED) runOnUiThread { refreshPetSwitch(); refreshStatus() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = Prefs.get(this)
        shownLead = Prefs.lead(prefs)
        setTheme(if (shownLead == Hero.KOVARU) R.style.Theme_Kovaru else R.style.Theme_Tizemi)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        phoneLayout = isPhoneDevice && !resources.configuration.isScreenRound
        if (phoneLayout) applyPhoneLayout()

        // Wear OS rotary bezel / crown scrolling
        findViewById<ScrollView>(R.id.settingsScroll).requestFocus()

        statusPill = findViewById(R.id.statusPill)
        statusDot = findViewById(R.id.statusDot)
        statusValue = findViewById(R.id.statusValue)
        btnAccessibility = findViewById(R.id.btnAccessibility)
        enableHint = findViewById(R.id.enableHint)
        lastForeground = findViewById(R.id.lastForeground)
        friendshipBadge = findViewById(R.id.friendshipBadge)

        try {
            val vn = packageManager.getPackageInfo(packageName, 0).versionName
            if (!vn.isNullOrEmpty()) findViewById<TextView>(R.id.versionTag).text = "v$vn"
        } catch (_: Exception) {
        }

        btnAccessibility.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: ActivityNotFoundException) {
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (e2: Exception) {
                    Toast.makeText(this, R.string.toast_settings_unavailable, Toast.LENGTH_SHORT).show()
                }
            }
        }

        // ---- master switch
        PetSwitch.showWatchLauncherEntry(this)
        switchPet = findViewById(R.id.switchPet)
        switchPet.isChecked = Prefs.petEnabled(prefs)
        switchPet.setOnCheckedChangeListener { _, on -> PetSwitch.set(this, on) }
        findViewById<TextView>(R.id.hintQuickToggle).setText(
            if (isPhoneDevice) R.string.hint_quick_toggle_phone else R.string.hint_quick_toggle_watch
        )

        // ---- Quick actions
        findViewById<TextView>(R.id.txtToy).setText(if (shownLead == Hero.KOVARU) R.string.qa_toy_record else R.string.qa_toy_microphone)
        findViewById<View>(R.id.btnToy).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_TOY) }
        findViewById<View>(R.id.btnDance).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_DANCE) }
        findViewById<View>(R.id.btnSteal).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_STEAL) }
        findViewById<View>(R.id.btnReset).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_RESET) }
        findViewById<View>(R.id.btnConcert).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_CONCERT) }
        findViewById<View>(R.id.btnFocus).setOnClickListener { toggleFocus(it) }
        findViewById<View>(R.id.btnGames).setOnClickListener { chooseGame(it) }
        findViewById<View>(R.id.btnFortune).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_FORTUNE) }
        findViewById<View>(R.id.btnTrick).setOnClickListener { sendCommand(it, Prefs.KEY_CMD_TRICK) }

        // ---- Section 1: the characters
        bindCharacterCards()
        bindPicker(
            R.id.rowStyle, R.id.valueStyle,
            R.string.label_outfit,
            Look.OUTFITS,
            { Prefs.outfit(prefs) },
            {
                prefs.edit().putString(Prefs.KEY_OUTFIT, it).apply()
                refreshPortraits()
                refreshSize()
                refreshAccentRow?.invoke()
            },
            dotColor = { v -> Look.palette(Prefs.lead(prefs), v).accent }
        ) { v ->
            getString(
                when (v) {
                    Look.MIDNIGHT -> R.string.outfit_midnight
                    Look.DAYLIGHT -> R.string.outfit_daylight
                    Look.NEON -> R.string.outfit_neon
                    Look.GOLD -> R.string.outfit_gold
                    else -> R.string.outfit_stage
                }
            )
        }

        bindPicker(
            R.id.rowBody, R.id.valueBody,
            R.string.label_body,
            Prefs.BODIES,
            { Prefs.body(prefs) },
            { prefs.edit().putString(Prefs.KEY_BODY, it).apply() }
        ) { v ->
            getString(
                when (v) {
                    Prefs.BODY_3D_SMALL -> R.string.body_3d_mini
                    Prefs.BODY_3D_REAL -> R.string.body_3d_model
                    else -> R.string.body_2d
                }
            )
        }

        bindSize()

        bindPicker(
            R.id.rowVisibility, R.id.valueVisibility,
            R.string.label_visibility,
            listOf(Prefs.VIS_STRICT_WATCHFACE, Prefs.VIS_WATCHFACE_MENUS, Prefs.VIS_EVERYWHERE),
            { Prefs.visibilityMode(prefs, isPhoneDevice) },
            { mode ->
                prefs.edit()
                    .putString(Prefs.KEY_VISIBILITY_MODE, mode)
                    .putBoolean(Prefs.KEY_SHOW_EVERYWHERE, mode == Prefs.VIS_EVERYWHERE)
                    .apply()
            }
        ) { v ->
            getString(
                when (v) {
                    Prefs.VIS_EVERYWHERE -> R.string.visibility_everywhere_short
                    Prefs.VIS_WATCHFACE_MENUS -> if (isPhoneDevice) R.string.visibility_menus_short_phone else R.string.visibility_menus_short
                    else -> if (isPhoneDevice) R.string.visibility_strict_short_phone else R.string.visibility_strict_short
                }
            )
        }

        bindPicker(
            R.id.rowEffects, R.id.valueEffects,
            R.string.label_effects,
            Prefs.EFFECT_MODES,
            { Prefs.effectMode(prefs) },
            { prefs.edit().putString(Prefs.KEY_EFFECT_MODE, it).apply() }
        ) { v ->
            getString(
                when (v) {
                    Prefs.EFFECT_OFF -> R.string.effect_off
                    Prefs.EFFECT_CONFETTI -> R.string.effect_confetti
                    Prefs.EFFECT_STARS -> R.string.effect_stars
                    Prefs.EFFECT_SNOW -> R.string.effect_snow
                    Prefs.EFFECT_CROWN -> R.string.effect_crown
                    Prefs.EFFECT_ACCESSORY -> when {
                        Prefs.duo(prefs) -> R.string.effect_accessory_duo
                        Prefs.lead(prefs) == Hero.KOVARU -> R.string.effect_headphones
                        else -> R.string.effect_cat_ears
                    }
                    else -> R.string.effect_auto
                }
            )
        }

        bindPicker(
            R.id.rowOpacity, R.id.valueOpacity,
            R.string.label_opacity,
            Prefs.OPACITIES,
            { Prefs.opacity(prefs) },
            { prefs.edit().putString(Prefs.KEY_OPACITY, it).apply() }
        ) { v -> getString(R.string.value_percent, v.toInt()) }

        bindPicker(
            R.id.rowAnimSpeed, R.id.valueAnimSpeed,
            R.string.label_anim_speed,
            Prefs.ANIM_SPEEDS,
            { Prefs.animSpeed(prefs) },
            { prefs.edit().putString(Prefs.KEY_ANIM_SPEED, it).apply() }
        ) { v ->
            getString(
                when (v) {
                    Prefs.ANIM_BALANCED -> R.string.anim_balanced
                    Prefs.ANIM_SAVER -> R.string.anim_saver
                    else -> R.string.anim_smooth
                }
            )
        }

        // ---- Section 2: Floating clock
        bindSwitch(R.id.switchClock, Prefs.showClock(prefs), Prefs.KEY_SHOW_CLOCK)

        bindPicker(
            R.id.rowDesign, R.id.valueDesign,
            R.string.label_design_short,
            Prefs.CLOCK_DESIGNS,
            { Prefs.clockDesign(prefs) },
            { prefs.edit().putString(Prefs.KEY_CLOCK_DESIGN, it).apply() }
        ) { v ->
            getString(
                when (v) {
                    Prefs.DESIGN_NEON_GLOW -> R.string.design_neon_glow
                    Prefs.DESIGN_STAGE_PASS -> R.string.design_stage_pass
                    Prefs.DESIGN_RETRO_LCD -> R.string.design_retro_lcd
                    Prefs.DESIGN_MINIMAL -> R.string.design_minimal
                    Prefs.DESIGN_STICKER -> R.string.design_sticker
                    else -> R.string.design_capsule
                }
            )
        }

        val fontValue = findViewById<TextView>(R.id.valueFont)
        bindPicker(
            R.id.rowFont, R.id.valueFont,
            R.string.label_font_short,
            Prefs.CLOCK_FONTS,
            { Prefs.clockFont(prefs) },
            { prefs.edit().putString(Prefs.KEY_CLOCK_FONT, it).apply() },
            decorate = { v, _ -> fontValue.typeface = clockFontTypeface(v) },
            typeface = { v -> clockFontTypeface(v) }
        ) { v ->
            getString(
                when (v) {
                    Prefs.FONT_SANS_BOLD -> R.string.font_sans_bold
                    Prefs.FONT_MONO -> R.string.font_mono
                    Prefs.FONT_SERIF -> R.string.font_serif
                    Prefs.FONT_PIXEL -> R.string.font_pixel
                    else -> R.string.font_caya
                }
            )
        }

        bindPicker(
            R.id.rowClockSize, R.id.valueClockSize,
            R.string.label_clock_size_short,
            Prefs.CLOCK_SIZES,
            { Prefs.clockSize(prefs) },
            { prefs.edit().putString(Prefs.KEY_CLOCK_SIZE, it).apply() }
        ) { v ->
            getString(
                when (v) {
                    Prefs.CLOCK_SIZE_SMALL -> R.string.size_small
                    Prefs.CLOCK_SIZE_LARGE -> R.string.size_large
                    else -> R.string.size_medium
                }
            )
        }

        val accentDot = findViewById<View>(R.id.accentDot)
        val accentValue = findViewById<TextView>(R.id.valueAccent)
        bindPicker(
            R.id.rowAccent, R.id.valueAccent,
            R.string.label_accent_short,
            Prefs.CLOCK_ACCENTS,
            { Prefs.clockAccent(prefs) },
            { prefs.edit().putString(Prefs.KEY_CLOCK_ACCENT, it).apply() },
            dotColor = { v -> accentColor(v) }
        ) { v ->
            val color = accentColor(v)
            refreshAccentRow = { // an outfit change moves the "auto" colour
                val now = accentColor(Prefs.clockAccent(prefs))
                accentValue.setTextColor(now)
                accentDot.backgroundTintList = ColorStateList.valueOf(now)
            }
            accentValue.setTextColor(color)
            accentDot.backgroundTintList = ColorStateList.valueOf(color)
            getString(
                when (v) {
                    Prefs.ACCENT_PINK -> R.string.accent_pink_short
                    Prefs.ACCENT_GOLD -> R.string.accent_gold_short
                    Prefs.ACCENT_VIOLET -> R.string.accent_violet_short
                    Prefs.ACCENT_ICE -> R.string.accent_ice_short
                    Prefs.ACCENT_RED -> R.string.accent_red_short
                    else -> R.string.accent_auto_short
                }
            )
        }

        // ---- Section 3: Fun & reactions (speech bubbles first)
        bindSwitch(R.id.switchSpeech, Prefs.speechBubbles(prefs), Prefs.KEY_SPEECH_BUBBLES)
        bindSwitch(R.id.switchMusic, Prefs.musicReaction(prefs), Prefs.KEY_MUSIC_REACTION)
        bindSwitch(R.id.switchAccel, Prefs.accelEnabled(prefs), Prefs.KEY_ACCEL)
        bindSwitch(R.id.switchNotif, Prefs.notificationReaction(prefs), Prefs.KEY_NOTIF_REACTION)
        bindSwitch(R.id.switchHaptics, Prefs.haptics(prefs), Prefs.KEY_HAPTICS)
        bindSwitch(R.id.switchHourlyShow, Prefs.hourlyShow(prefs), Prefs.KEY_HOURLY_SHOW)
        bindSwitch(R.id.switchTricks, Prefs.tricks(prefs), Prefs.KEY_TRICKS)
        bindSwitch(R.id.switchSpecialDays, Prefs.specialDays(prefs), Prefs.KEY_SPECIAL_DAYS)
        bindPicker(
            R.id.rowFocusLength, R.id.valueFocusLength,
            R.string.label_focus_length,
            Prefs.FOCUS_MINUTES,
            { Prefs.focusMinutes(prefs) },
            { prefs.edit().putString(Prefs.KEY_FOCUS_MINUTES, it).apply() }
        ) { v -> getString(R.string.value_minutes, v.toInt()) }
        val stepSwitch = findViewById<Switch>(R.id.switchStepBuddy)
        stepSwitch.isChecked = Prefs.stepBuddy(prefs)
        stepSwitch.setOnCheckedChangeListener { _, c ->
            prefs.edit().putBoolean(Prefs.KEY_STEP_BUDDY, c).apply()
            if (c) maybeRequestActivityPermission()
        }
    }

    // ---------------------------------------------------------------- step counter permission and focus button

    private val activityPermissionRequest = 5050
    private var askedActivityPermission = false

    private fun hasActivityPermission(): Boolean = try {
        checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) { false }

    /** Asks for ACTIVITY_RECOGNITION once per settings visit when Step Buddy is on and it is missing. */
    private fun maybeRequestActivityPermission() {
        if (hasActivityPermission() || askedActivityPermission) return
        askedActivityPermission = true
        try {
            requestPermissions(arrayOf(android.Manifest.permission.ACTIVITY_RECOGNITION), activityPermissionRequest)
        } catch (_: Exception) {}
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != activityPermissionRequest) return
        val granted = grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            try {
                Toast.makeText(this, R.string.toast_steps_permission_denied, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {}
        }
        // nudge the service to re-check the permission
        try {
            prefs.edit().putBoolean(Prefs.KEY_STEP_BUDDY, Prefs.stepBuddy(prefs)).apply()
        } catch (_: Exception) {}
    }

    private val focusTicker = object : Runnable {
        override fun run() {
            refreshFocusButton()
            if (Prefs.focusActive(prefs)) focusHandler.postDelayed(this, 1000L)
        }
    }
    private val focusHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private fun refreshFocusButton() {
        val b = findViewById<TextView>(R.id.txtFocus) ?: return
        if (Prefs.focusActive(prefs)) {
            val rem = ((Prefs.focusEndMs(prefs) - System.currentTimeMillis() + 999L) / 1000L).coerceAtLeast(0L)
            b.text = getString(R.string.qa_focus_stop) + "\n" + String.format(java.util.Locale.US, "%02d:%02d", rem / 60L, rem % 60L)
        } else {
            b.text = getString(R.string.qa_focus, Prefs.focusMinutes(prefs).toInt())
        }
    }

    /** Focus quick action: starts a 25 minute session, or stops the running one. Stays in settings. */
    private fun toggleFocus(button: View) {
        if (!readyForAction()) return
        button.animate().cancel()
        button.scaleX = 0.92f
        button.scaleY = 0.92f
        button.animate().scaleX(1f).scaleY(1f).setDuration(160L).start()
        val now = System.currentTimeMillis()
        val end = if (Prefs.focusActive(prefs, now)) 0L else now + Prefs.focusDurationMs(prefs)
        prefs.edit()
            .putLong(Prefs.KEY_FOCUS_END_MS, end)
            .putLong(Prefs.KEY_CMD_FOCUS, now)
            .apply()
        refreshFocusButton()
        refreshMediaAccessPill()
        focusHandler.removeCallbacks(focusTicker)
        if (end != 0L) focusHandler.postDelayed(focusTicker, 1000L)
    }


    private class PickOption(
        val value: String,
        val label: String,
        val typeface: Typeface? = null,
        val dotColor: Int? = null
    )

    private var pickerDialog: Dialog? = null

    /**
     * A selector row that opens a picker list with all options instead of cycling on tap.
     * The preference keys and the live row rendering are unchanged.
     */
    private fun bindPicker(
        rowId: Int,
        valueId: Int,
        titleRes: Int,
        options: List<String>,
        current: () -> String,
        save: (String) -> Unit,
        decorate: ((String, TextView) -> Unit)? = null,
        dotColor: ((String) -> Int)? = null,
        typeface: ((String) -> Typeface)? = null,
        label: (String) -> String
    ) {
        val row = findViewById<View>(rowId)
        val value = findViewById<TextView>(valueId)
        fun render() {
            val cur = current()
            value.text = label(cur)
            decorate?.invoke(cur, value)
            row.contentDescription = getString(titleRes) + ": " + label(cur)
        }
        render()
        row.setOnClickListener {
            val items = options.map { v ->
                PickOption(v, label(v), typeface?.invoke(v), dotColor?.invoke(v))
            }
            showPicker(getString(titleRes), items, current()) { chosen ->
                save(chosen)
                render()
                pulse(value)
            }
        }
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).roundToInt()

    /**
     * Android phone settings layout. Keeps the black background but uses comfortable side
     * padding, a centered content column (max ~460dp) and system bar insets instead of the large
     * round-bezel padding. Watches never call this.
     */
    private fun applyPhoneLayout() {
        try {
            val scroll = findViewById<ScrollView>(R.id.settingsScroll)
            val content = scroll.getChildAt(0) as? LinearLayout ?: return
            val basePad = dp(20f)
            scroll.clipToPadding = false
            scroll.setPadding(basePad, dp(16f), basePad, dp(28f))
            fun relayout() {
                val avail = scroll.width - scroll.paddingLeft - scroll.paddingRight
                val maxW = dp(460f)
                val lp = content.layoutParams as FrameLayout.LayoutParams
                val want = if (avail > maxW) maxW else FrameLayout.LayoutParams.MATCH_PARENT
                if (lp.width != want || lp.gravity != Gravity.CENTER_HORIZONTAL) {
                    lp.width = want
                    lp.gravity = Gravity.CENTER_HORIZONTAL
                    content.layoutParams = lp
                }
            }
            scroll.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> relayout() }
            scroll.post { relayout() }

            // keep content clear of the status bar, navigation bar / gesture pill and display cutout
            window.decorView.setOnApplyWindowInsetsListener { _, insets ->
                var l = 0; var t = 0; var r = 0; var b = 0
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    val sys = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout()
                    )
                    l = sys.left; t = sys.top; r = sys.right; b = sys.bottom
                } else {
                    @Suppress("DEPRECATION")
                    run {
                        l = insets.systemWindowInsetLeft; t = insets.systemWindowInsetTop
                        r = insets.systemWindowInsetRight; b = insets.systemWindowInsetBottom
                    }
                }
                scroll.setPadding(basePad + l, dp(16f) + t, basePad + r, dp(28f) + b)
                insets
            }
            window.decorView.requestApplyInsets()
            if (isPhoneDevice) {
                enableHint.text = getString(R.string.hint_enable_service_phone)
            }
        } catch (_: Throwable) {
        }
    }

    /** Full-screen pure-black, round-watch friendly picker. Back / swipe right cancels. */
    private fun showPicker(title: String, options: List<PickOption>, selected: String, onPick: (String) -> Unit) {
        pickerDialog?.let { try { it.dismiss() } catch (_: Exception) {} }
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        // swipe right anywhere (even over the option list) cancels the picker
        val slop = android.view.ViewConfiguration.get(this).scaledTouchSlop * 3
        var downX = 0f
        var downY = 0f
        val root = object : FrameLayout(this) {
            override fun onInterceptTouchEvent(e: android.view.MotionEvent): Boolean {
                when (e.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y }
                    android.view.MotionEvent.ACTION_MOVE -> {
                        val dx = e.x - downX
                        val dy = e.y - downY
                        if (dx > slop && dx > kotlin.math.abs(dy) * 1.5f) return true
                    }
                }
                return super.onInterceptTouchEvent(e)
            }

            override fun onTouchEvent(e: android.view.MotionEvent): Boolean {
                if (e.actionMasked == android.view.MotionEvent.ACTION_UP) dialog.cancel()
                return true
            }
        }.apply { setBackgroundColor(Color.BLACK) }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFocusable = true
            isFocusableInTouchMode = true
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            // generous padding so nothing is clipped by the round bezel
            if (phoneLayout) setPadding(dp(20f), dp(20f), dp(20f), dp(28f))
            else setPadding(dp(34f), dp(40f), dp(34f), dp(64f))
        }

        column.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(12f))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        var selectedView: View? = null
        for (opt in options) {
            val isSel = opt.value == selected
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(if (isSel) R.drawable.bg_picker_option_selected else R.drawable.bg_picker_option)
                setPadding(dp(14f), dp(9f), dp(12f), dp(9f))
                minimumHeight = dp(44f)
                isClickable = true
                isFocusable = true
            }
            if (opt.dotColor != null) {
                item.addView(View(this).apply {
                    setBackgroundResource(R.drawable.bg_color_dot)
                    backgroundTintList = ColorStateList.valueOf(opt.dotColor)
                }, LinearLayout.LayoutParams(dp(14f), dp(14f)).apply { marginEnd = dp(10f) })
            }
            item.addView(TextView(this).apply {
                text = opt.label
                textSize = 14f
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(themeColor(if (isSel) R.attr.heroText else R.attr.heroPlainText))
                typeface = opt.typeface ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            item.addView(ImageView(this).apply {
                setImageResource(R.drawable.ic_check)
                visibility = if (isSel) View.VISIBLE else View.INVISIBLE
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(18f), dp(18f)).apply { marginStart = dp(6f) })

            item.contentDescription = opt.label
            item.setOnClickListener {
                onPick(opt.value)
                dialog.dismiss()
            }
            if (isSel) selectedView = item
            column.addView(item, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4f)
                bottomMargin = dp(4f)
            })
        }

        scroll.addView(column, FrameLayout.LayoutParams(
            if (phoneLayout) minOf(dp(460f), resources.displayMetrics.widthPixels - dp(0f)) else FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL
        ))
        root.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        if (phoneLayout) {
            root.setOnApplyWindowInsetsListener { _, insets ->
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    val sys = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout()
                    )
                    column.setPadding(dp(20f) + sys.left, dp(20f) + sys.top, dp(20f) + sys.right, dp(28f) + sys.bottom)
                }
                insets
            }
        }

        dialog.setContentView(root)
        dialog.window?.let { w ->
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            w.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        }
        dialog.setCancelable(true)
        dialog.setOnDismissListener { if (pickerDialog === dialog) pickerDialog = null }
        pickerDialog = dialog
        dialog.show()
        scroll.requestFocus() // Wear OS rotary bezel / crown scrolling
        selectedView?.let { sv -> scroll.post { scroll.smoothScrollTo(0, (sv.top - dp(80f)).coerceAtLeast(0)) } }
    }

    private var refreshAccentRow: (() -> Unit)? = null

    private fun accentColor(v: String): Int = ClockRenderer.accentColor(v, Prefs.palette(prefs))

    /** A colour of the current character theme. */
    private fun themeColor(attr: Int): Int {
        val v = android.util.TypedValue()
        return if (theme.resolveAttribute(attr, v, true)) v.data else Color.WHITE
    }

    // ---------------------------------------------------------------- character cards

    private val cards get() = listOf(
        Hero.TIZEMI.id to R.id.cardTizemi, Hero.KOVARU.id to R.id.cardKovaru, Prefs.CHARACTER_DUO to R.id.cardDuo
    )

    private fun bindCharacterCards() {
        for ((id, view) in cards) findViewById<View>(view).setOnClickListener {
            if (Prefs.character(prefs) == id) return@setOnClickListener
            Prefs.chooseCharacter(prefs, id)
            // the other character brings other colours: rebuild the screen (the scroll position is kept)
            if (Prefs.lead(prefs) != shownLead) recreate() else { refreshCards(); refreshSize() }
        }
        refreshCards()
        refreshPortraits()
    }

    private fun refreshCards() {
        val chosen = Prefs.character(prefs)
        for ((id, view) in cards) findViewById<View>(view).isSelected = id == chosen
        findViewById<View>(R.id.raceScore).visibility = if (chosen == Prefs.CHARACTER_DUO) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.raceScore).text =
            getString(R.string.race_score, Prefs.races(prefs, Hero.TIZEMI), Prefs.races(prefs, Hero.KOVARU))
    }

    private fun refreshPortraits() {
        val outfit = Prefs.outfit(prefs)
        fun show(view: Int, hero: Hero) {
            val id = resources.getIdentifier("portrait_${hero.id}_$outfit", "drawable", packageName)
            if (id != 0) findViewById<ImageView>(view).setImageResource(id)
        }
        show(R.id.imgTizemi, Hero.TIZEMI)
        show(R.id.imgKovaru, Hero.KOVARU)
        show(R.id.imgDuoTizemi, Hero.TIZEMI)
        show(R.id.imgDuoKovaru, Hero.KOVARU)
    }

    // ---------------------------------------------------------------- size

    /** The current size as a percentage of the short side of the screen. */
    private fun sizePercent(): Int {
        val m = resources.displayMetrics
        val w = m.widthPixels.toFloat(); val h = m.heightPixels.toFloat()
        val short = minOf(w, h); val long = maxOf(w, h)
        val px = PetSize.px(
            Prefs.petSize(prefs), Prefs.petPercent(prefs), isPhoneDevice, resources.configuration.isScreenRound,
            Prefs.duo(prefs), false, short, long, m.density
        )
        return PetSize.percent(px, short, long)
    }

    /** The named sizes are in a list; the slider and its buttons set anything in between and beyond. */
    private fun bindSize() {
        val row = findViewById<View>(R.id.rowSize)
        val slider = findViewById<SeekBar>(R.id.sizeSlider)
        val names = mapOf(
            Prefs.SIZE_SMALL to R.string.size_small, Prefs.SIZE_MEDIUM to R.string.size_medium,
            Prefs.SIZE_LARGE to R.string.size_large, Prefs.SIZE_GIANT to R.string.size_giant,
            Prefs.SIZE_HUGE to R.string.size_huge
        )
        row.setOnClickListener {
            val chosen = if (Prefs.petPercent(prefs) > 0) "" else Prefs.petSize(prefs) ?: if (isPhoneDevice) "" else Prefs.SIZE_MEDIUM
            showPicker(getString(R.string.label_size_short), names.map { PickOption(it.key, getString(it.value)) }, chosen) { v ->
                prefs.edit().putString(Prefs.KEY_PET_SIZE, v).putInt(Prefs.KEY_PET_PERCENT, 0).apply()
                refreshSize()
                pulse(findViewById(R.id.valueSize))
            }
        }
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) setSizePercent(progress + PetSize.minPercent())
            }
            override fun onStartTrackingTouch(bar: SeekBar) {}
            override fun onStopTrackingTouch(bar: SeekBar) {}
        })
        // a finger on the knob drags it; anywhere else the list may scroll and a watch may swipe back
        slider.setOnTouchListener { v, e ->
            if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                val knob = slider.thumb.bounds.exactCenterX() + slider.paddingLeft - slider.thumbOffset
                if (kotlin.math.abs(e.x - knob) < dp(26f)) v.parent.requestDisallowInterceptTouchEvent(true)
            }
            false
        }
        findViewById<View>(R.id.sizeMinus).setOnClickListener { stepSize(-SIZE_STEP) }
        findViewById<View>(R.id.sizePlus).setOnClickListener { stepSize(SIZE_STEP) }
        findViewById<SizePreviewView>(R.id.sizePreview).setLineColor(themeColor(R.attr.heroLine))
        refreshSize()
    }

    /** To the next multiple of [by], so the buttons land on round numbers. */
    private fun stepSize(by: Int) {
        val now = sizePercent()
        val step = kotlin.math.abs(by)
        setSizePercent(if (by > 0) Math.floorDiv(now, step) * step + step else -Math.floorDiv(-now, step) * step - step)
    }

    private fun setSizePercent(value: Int) {
        val v = value.coerceIn(PetSize.minPercent(), PetSize.maxPercent(isPhoneDevice, Prefs.duo(prefs)))
        prefs.edit().putInt(Prefs.KEY_PET_PERCENT, v).apply()
        refreshSize()
    }

    private fun refreshSize() {
        val percent = sizePercent()
        val name = when (if (Prefs.petPercent(prefs) > 0) null else Prefs.petSize(prefs) ?: if (isPhoneDevice) null else Prefs.SIZE_MEDIUM) {
            Prefs.SIZE_SMALL -> R.string.size_small
            Prefs.SIZE_MEDIUM -> R.string.size_medium
            Prefs.SIZE_LARGE -> R.string.size_large
            Prefs.SIZE_GIANT -> R.string.size_giant
            Prefs.SIZE_HUGE -> R.string.size_huge
            else -> 0
        }
        val shown = getString(R.string.value_percent, percent)
        val text = if (name == 0) shown else getString(name) + " · " + shown
        findViewById<TextView>(R.id.valueSize).text = text
        findViewById<View>(R.id.rowSize).contentDescription = getString(R.string.label_size_short) + ": " + text
        findViewById<SeekBar>(R.id.sizeSlider).apply {
            max = PetSize.maxPercent(isPhoneDevice, Prefs.duo(prefs)) - PetSize.minPercent()
            progress = percent - PetSize.minPercent()
        }
        val lead = Prefs.lead(prefs)
        findViewById<SizePreviewView>(R.id.sizePreview)
            .show(if (Prefs.duo(prefs)) listOf(lead.other, lead) else listOf(lead), Prefs.outfit(prefs), percent / 100f)
    }

    private fun bindSwitch(id: Int, checked: Boolean, key: String) {
        val sw = findViewById<Switch>(id)
        sw.isChecked = checked
        sw.setOnCheckedChangeListener { _, c ->
            prefs.edit().putBoolean(key, c).apply()
            if (key == Prefs.KEY_MUSIC_REACTION) refreshMediaAccessPill()
        }
    }

    private fun pulse(v: View) {
        v.animate().cancel()
        v.alpha = 0.35f
        v.animate().alpha(1f).setDuration(220L).start()
    }

    /** Quick actions need the accessibility service and the character itself to be on. */
    private fun readyForAction(): Boolean {
        val problem = when {
            !PetSwitch.isServiceEnabled(this) -> R.string.toast_service_off
            !Prefs.petEnabled(prefs) -> R.string.toast_switch_on_first
            else -> return true
        }
        Toast.makeText(this, problem, Toast.LENGTH_SHORT).show()
        return false
    }

    /** List of mini games with the best score of each. */
    private fun chooseGame(button: View) {
        if (!readyForAction()) return
        val names = mapOf(
            MiniGame.RAIN to R.string.game_rain, MiniGame.HIDE to R.string.game_hide,
            MiniGame.HOOP to R.string.game_hoop, MiniGame.BEAT to R.string.game_beat
        )
        val items = MiniGame.KINDS.map { k ->
            val best = Prefs.gameBest(prefs, k)
            val name = getString(names.getValue(k))
            PickOption(k, if (best > 0) name + "\n" + getString(R.string.game_best, best) else name)
        } + PickOption("stop", getString(R.string.game_stop))
        showPicker(getString(R.string.qa_games), items, "") { kind ->
            sendCommand(button, Prefs.KEY_CMD_GAME, kind)
        }
    }

    private fun sendCommand(button: View, key: String, argument: String? = null) {
        if (!readyForAction()) return
        button.animate().cancel()
        button.scaleX = 0.92f
        button.scaleY = 0.92f
        button.animate().scaleX(1f).scaleY(1f).setDuration(160L).start()
        val now = System.currentTimeMillis()
        prefs.edit().apply { if (argument != null) putString(key, "$argument:$now") else putLong(key, now) }.apply()
        button.postDelayed({ if (!isFinishing) finish() }, 140L) // back to the watch face so the action is visible
    }

    /** Offer one-tap Notification access so phone music playback can be detected. */
    private fun refreshMediaAccessPill() {
        val pill = findViewById<TextView>(R.id.btnMediaAccess) ?: return
        val need = Prefs.musicReaction(prefs) && !MediaPlaybackMonitor.isListenerEnabled(this)
        pill.visibility = if (need) View.VISIBLE else View.GONE
        if (need && !pill.hasOnClickListeners()) {
            pill.setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: ActivityNotFoundException) {
                    try {
                        startActivity(Intent(Settings.ACTION_SETTINGS))
                    } catch (e2: Exception) {
                        Toast.makeText(this, R.string.toast_media_access_unavailable, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun refreshFriendship() {
        val xp = Prefs.friendshipXp(prefs)
        friendshipBadge.text = getString(R.string.friendship_badge, Prefs.friendshipLevel(xp), xp)
    }

    override fun onResume() {
        super.onResume()
        inForeground = true
        refreshPetSwitch()
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        refreshStatus()
        refreshLastForeground()
        refreshFriendship()
        refreshCards()
        refreshFocusButton()
        focusHandler.removeCallbacks(focusTicker)
        if (Prefs.focusActive(prefs)) focusHandler.postDelayed(focusTicker, 1000L)
        if (Prefs.stepBuddy(prefs)) maybeRequestActivityPermission()
    }

    override fun onPause() {
        inForeground = false
        focusHandler.removeCallbacks(focusTicker)
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onPause()
    }

    private fun clockFontTypeface(font: String): Typeface = try {
        when (font) {
            Prefs.FONT_CAYA -> Typeface.createFromAsset(assets, "fonts/caya_font.otf")
            Prefs.FONT_PIXEL -> Typeface.createFromAsset(assets, "fonts/pixelify_sans.ttf")
            Prefs.FONT_MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            Prefs.FONT_SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    } catch (e: Exception) {
        Typeface.DEFAULT
    }

    private fun refreshPetSwitch() {
        val on = Prefs.petEnabled(prefs)
        if (switchPet.isChecked != on) switchPet.isChecked = on
        findViewById<View>(R.id.quickActionsGrid).alpha = if (on) 1f else 0.4f
    }

    private fun refreshStatus() {
        val service = PetSwitch.isServiceEnabled(this)
        val on = service && Prefs.petEnabled(prefs)
        val color = Color.parseColor(if (on) "#FF3FB950" else if (service) "#FFFFC857" else "#FFFF6B6B")
        statusValue.text = getString(
            if (on) R.string.status_active else if (service) R.string.status_pet_off else R.string.status_off
        )
        statusValue.setTextColor(color)
        statusPill.setBackgroundResource(
            if (on) R.drawable.bg_pill_status_on else if (service) R.drawable.bg_pill_status_paused else R.drawable.bg_pill_status_off
        )
        statusDot.backgroundTintList = ColorStateList.valueOf(color)
        btnAccessibility.visibility = if (service) View.GONE else View.VISIBLE
        enableHint.visibility = if (service) View.GONE else View.VISIBLE
    }

    private fun refreshLastForeground() {
        val pkg = prefs.getString(Prefs.KEY_LAST_FOREGROUND, null)
        if (pkg.isNullOrEmpty()) {
            lastForeground.visibility = View.GONE
        } else {
            lastForeground.visibility = View.VISIBLE
            lastForeground.text = getString(R.string.label_last_foreground, pkg)
        }
    }
}
