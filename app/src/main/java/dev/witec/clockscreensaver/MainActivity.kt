package dev.witec.clockscreensaver

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import dev.witec.clockscreensaver.R

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var clockView: ClockScreenView
    private lateinit var settingsSidebar: View
    private lateinit var topBar: View
    private lateinit var btnBulb: ImageButton
    private lateinit var btnTheme: ImageButton
    private val fontNames = Fonts.all.map { it.displayName }

    private var isImmersive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Draw behind the (transparent, see themes.xml) system bars. Done by hand
        // instead of enableEdgeToEdge(): its pre-Android-11 code paths call the
        // Window.setStatusBarColor/setNavigationBarColor APIs Play flags as deprecated.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs.get(this)

        clockView = findViewById(R.id.clockPreview)
        settingsSidebar = findViewById(R.id.settingsSidebar)
        topBar = findViewById(R.id.topBar)
        btnBulb = findViewById(R.id.btnBulb)
        btnTheme = findViewById(R.id.btnThemeToggle)

        // Handle system bar insets (Edge-to-Edge)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val displayCutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())

            val left = maxOf(bars.left, displayCutout.left)
            val right = maxOf(bars.right, displayCutout.right)
            val top = bars.top
            val bottom = bars.bottom

            topBar.updatePadding(left = left, right = right, top = top)
            settingsSidebar.updatePadding(left = left, top = top, bottom = bottom)
            insets
        }

        updateKeepAwakeUI()
        updateThemeIcon()

        findViewById<ImageButton>(R.id.btnMenu).setOnClickListener {
            settingsSidebar.isVisible = !settingsSidebar.isVisible
        }

        clockView.setOnClickListener {
            if (settingsSidebar.isVisible) {
                settingsSidebar.isVisible = false
            } else {
                topBar.isVisible = !topBar.isVisible
            }
        }

        btnBulb.setOnClickListener {
            prefs.keepAwake = !prefs.keepAwake
            updateKeepAwakeUI()
            val msg = if (prefs.keepAwake) "Keep Awake: ON" else "Keep Awake: OFF"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        btnTheme.setOnClickListener {
            prefs.theme = when (prefs.theme) {
                "dark" -> "light"
                "light" -> "auto"
                else -> "dark"
            }
            updateThemeIcon()
            if (prefs.textColor == null) applyTextColor(null) // keep RGB sliders on the theme default
            clockView.refreshSettings()
            val msg = "Theme: ${prefs.theme.uppercase()}"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        findViewById<ImageButton>(R.id.btnFullscreenToggle).setOnClickListener {
            isImmersive = !isImmersive
            applyImmersiveMode(isImmersive)
            val msg = if (isImmersive) "Fullscreen: ON" else "Fullscreen: OFF"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        findViewById<android.widget.Button>(R.id.btnFullscreenNow).setOnClickListener {
            Toast.makeText(this, "Starting Screensaver...", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, PreviewActivity::class.java))
        }

        findViewById<android.widget.Button>(R.id.btnSystemSettings).setOnClickListener {
            runCatching {
                startActivity(Intent(Settings.ACTION_DREAM_SETTINGS))
            }.onFailure {
                Toast.makeText(
                    this,
                    "This phone doesn't expose the system screensaver setting.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        setupFontSpinner(R.id.spinnerClockFont, prefs.clockFontName) { name ->
            prefs.clockFontName = name
            clockView.refreshSettings()
        }
        setupFontSpinner(R.id.spinnerDateFont, prefs.dateFontName) { name ->
            prefs.dateFontName = name
            clockView.refreshSettings()
        }

        bindSwitch(R.id.switchAutoCharge, prefs.autoLaunchOnCharge) { prefs.autoLaunchOnCharge = it }
        setupBatterySpinner()
        setupChoiceSpinner(R.id.spinnerTimeFormat,
            listOf("24" to "24 HOUR", "12" to "12 HOUR (AM/PM)"), prefs.timeFormat) {
            prefs.timeFormat = it
            clockView.refreshSettings()
        }
        bindSwitch(R.id.switchDummyData, prefs.dummyData) {
            prefs.dummyData = it
            clockView.refreshSettings()
        }
        bindSwitch(R.id.switchBurnout, prefs.burnoutEnabled) {
            prefs.burnoutEnabled = it
            clockView.refreshSettings()
        }

        // Clock settings
        bindSlider(R.id.seekHoursSize, R.id.labelHoursSize, R.id.btnMinusHoursSize, R.id.btnPlusHoursSize, "SIZE",
            (prefs.hoursFontSizeVw * 2).toInt()) {
            prefs.setHoursMinutesSize(it / 2f)
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekDotsMargin, R.id.labelDotsMargin, R.id.btnMinusDotsMargin, R.id.btnPlusDotsMargin, "SPACING",
            (prefs.minutesDotsMarginVw + 50).toInt(), displayOffset = 50) {
            prefs.minutesDotsMarginVw = (it - 50).toFloat()
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekSecondsSize, R.id.labelSecondsSize, R.id.btnMinusSecondsSize, R.id.btnPlusSecondsSize, "SECONDS SIZE",
            (prefs.secondsFontSizeVw * 2).toInt()) {
            prefs.secondsFontSizeVw = it / 2f
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekSecondsPadding, R.id.labelSecondsPadding, R.id.btnMinusSecondsPadding, R.id.btnPlusSecondsPadding, "SECONDS PADDING",
            prefs.secondsLeftPaddingVw.toInt()) {
            prefs.secondsLeftPaddingVw = it.toFloat()
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekSecondsWidth, R.id.labelSecondsWidth, R.id.btnMinusSecondsWidth, R.id.btnPlusSecondsWidth, "SECONDS WIDTH",
            prefs.secondsWidthVw.toInt()) {
            prefs.secondsWidthVw = it.toFloat()
            clockView.refreshSettings()
        }

        // Date settings
        bindSlider(R.id.seekDateSize, R.id.labelDateSize, R.id.btnMinusDateSize, R.id.btnPlusDateSize, "DATE SIZE",
            (prefs.dateFontSizeVw * 2).toInt()) {
            prefs.dateFontSizeVw = it / 2f
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekDateTopMargin, R.id.labelDateTopMargin, R.id.btnMinusDateTopMargin, R.id.btnPlusDateTopMargin, "TOP MARGIN",
            (prefs.dateTopMarginVh + 50).toInt(), displayOffset = 50) {
            prefs.dateTopMarginVh = (it - 50).toFloat()
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekDateBottomMargin, R.id.labelDateBottomMargin, R.id.btnMinusDateBottomMargin, R.id.btnPlusDateBottomMargin, "BOTTOM MARGIN",
            (prefs.dateBottomMarginVh + 50).toInt(), displayOffset = 50) {
            prefs.dateBottomMarginVh = (it - 50).toFloat()
            clockView.refreshSettings()
        }

        // Burnout protection
        bindSlider(R.id.seekBurnoutRadius, R.id.labelBurnoutRadius, R.id.btnMinusBurnoutRadius, R.id.btnPlusBurnoutRadius, "DRIFT RADIUS",
            prefs.burnoutRadiusUnits - 1) {
            prefs.burnoutRadiusUnits = it + 1
            clockView.refreshSettings()
        }
        bindSlider(R.id.seekBurnoutCycle, R.id.labelBurnoutCycle, R.id.btnMinusBurnoutCycle, R.id.btnPlusBurnoutCycle, "CYCLE TIME (MIN)",
            prefs.burnoutCycleMinutes - 1) {
            prefs.burnoutCycleMinutes = it + 1
            clockView.refreshSettings()
        }

        setupColorPicker()
        setupFooter()

        // Screensaver brightness: 0 = AUTO (system), 1-100 %
        bindSlider(R.id.seekScreensaverBrightness, R.id.labelScreensaverBrightness,
            R.id.btnMinusScreensaverBrightness, R.id.btnPlusScreensaverBrightness, "SCREENSAVER BRIGHTNESS",
            prefs.screensaverBrightness, format = { if (it == 0) "AUTO" else "$it%" }) {
            prefs.screensaverBrightness = it
            updateAutoBrightnessBadge()
            previewBrightness()
        }
        findViewById<View>(R.id.btnAutoBrightness).setOnClickListener {
            prefs.screensaverBrightness = 0
            findViewById<SeekBar>(R.id.seekScreensaverBrightness).progress = 0 // label updates to AUTO
            updateAutoBrightnessBadge()
            restoreBrightness.run()
        }
        updateAutoBrightnessBadge()
    }

    // ---- Footer links (bottom of the settings) ----
    private fun setupFooter() {
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""
        findViewById<TextView>(R.id.labelVersion).text = "v$version"
        findViewById<View>(R.id.linkRate).setOnClickListener { openPlayStore() }
        findViewById<View>(R.id.linkGithub).setOnClickListener { openUrl(GITHUB_URL) }
        findViewById<View>(R.id.linkAbout).setOnClickListener {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clock ScreenSaver v$version")
                .setMessage(
                    "A free and open-source clock screensaver.\n\n" +
                        "No ads, no tracking, no accounts: your settings stay on this device.\n\n" +
                        "Made by Mohamed Slimani.\nFeedback and ideas: $CONTACT_EMAIL"
                )
                .setPositiveButton("OK", null)
                .setNeutralButton("Privacy") { _, _ -> openUrl("$GITHUB_URL/blob/main/PRIVACY.md") }
                .setNegativeButton("Contact") { _, _ -> openUrl("mailto:$CONTACT_EMAIL?subject=Clock%20ScreenSaver") }
                .show()
        }
    }

    /** Play Store app if installed, otherwise the web page. */
    private fun openPlayStore() {
        val market = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        runCatching { startActivity(market) }
            .onFailure { openUrl("https://play.google.com/store/apps/details?id=$packageName") }
    }

    private fun openUrl(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
            .onFailure { Toast.makeText(this, url, Toast.LENGTH_LONG).show() }
    }

    companion object {
        private const val GITHUB_URL = "https://github.com/slimani-dev/clock-screensaver-native"
        private const val CONTACT_EMAIL = "contact@witec.dev"
    }

    /** Circled "A": highlighted when the screensaver follows the system brightness. */
    private fun updateAutoBrightnessBadge() {
        val dp = resources.displayMetrics.density
        val auto = prefs.screensaverBrightness == 0
        findViewById<View>(R.id.btnAutoBrightness).background =
            android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(
                    ((if (auto) 3 else 1) * dp).toInt(),
                    if (auto) getColor(R.color.accent) else Color.parseColor("#66FFFFFF")
                )
            }
    }

    private val brightnessHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val restoreBrightness = Runnable { setWindowBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }

    /** Briefly show the chosen screensaver brightness on this screen, then go back to normal. */
    private fun previewBrightness() {
        setWindowBrightness(prefs.screensaverWindowBrightness())
        brightnessHandler.removeCallbacks(restoreBrightness)
        brightnessHandler.postDelayed(restoreBrightness, 2000)
    }

    private fun setWindowBrightness(value: Float) {
        window.attributes = window.attributes.apply { screenBrightness = value }
    }

    override fun onPause() {
        super.onPause()
        brightnessHandler.removeCallbacks(restoreBrightness)
        restoreBrightness.run()
    }

    // ---- Text color: preset swatches + R/G/B sliders ----
    private val colorPresets: List<Int?> = listOf(
        null,                        // follow theme
        Color.WHITE,
        Color.rgb(0xB0, 0xB0, 0xB0), // light grey
        Color.rgb(0x70, 0x70, 0x70), // grey
        Color.rgb(0x40, 0x40, 0x40), // dim grey (night)
        Color.rgb(0xB0, 0x20, 0x20), // dim red (night)
        Color.rgb(0xFF, 0xB0, 0x00), // amber
        Color.rgb(0x40, 0xC0, 0x40), // green
        Color.rgb(0x40, 0xC0, 0xD0), // cyan
    )
    private val swatchViews = mutableListOf<TextView>()
    private lateinit var seekRed: SeekBar
    private lateinit var seekGreen: SeekBar
    private lateinit var seekBlue: SeekBar

    private fun setupColorPicker() {
        val dp = resources.displayMetrics.density
        val container = findViewById<android.widget.LinearLayout>(R.id.colorSwatches)
        colorPresets.forEach { preset ->
            val swatch = TextView(this).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams((26 * dp).toInt(), (26 * dp).toInt())
                    .apply { marginEnd = (4 * dp).toInt() }
                gravity = android.view.Gravity.CENTER
                textSize = 11f
                if (preset == null) {
                    text = "A"
                    setTextColor(Color.WHITE)
                }
                setOnClickListener { applyTextColor(preset) }
            }
            swatchViews += swatch
            container.addView(swatch)
        }

        seekRed = findViewById(R.id.seekColorRed)
        seekGreen = findViewById(R.id.seekColorGreen)
        seekBlue = findViewById(R.id.seekColorBlue)
        val current = currentTextColor()
        val onRgb: (Int) -> Unit = {
            applyTextColor(Color.rgb(seekRed.progress, seekGreen.progress, seekBlue.progress), fromSliders = true)
        }
        bindSlider(R.id.seekColorRed, R.id.labelColorRed, R.id.btnMinusColorRed, R.id.btnPlusColorRed, "RED",
            Color.red(current), onChange = onRgb)
        bindSlider(R.id.seekColorGreen, R.id.labelColorGreen, R.id.btnMinusColorGreen, R.id.btnPlusColorGreen, "GREEN",
            Color.green(current), onChange = onRgb)
        bindSlider(R.id.seekColorBlue, R.id.labelColorBlue, R.id.btnMinusColorBlue, R.id.btnPlusColorBlue, "BLUE",
            Color.blue(current), onChange = onRgb)
        updateSwatches()
    }

    /** The color the clock is drawn in right now (custom, or the theme's default). */
    private fun currentTextColor(): Int =
        prefs.textColor ?: if (isCurrentlyDark()) Color.WHITE else Color.BLACK

    private fun applyTextColor(color: Int?, fromSliders: Boolean = false) {
        prefs.textColor = color
        if (!fromSliders) {
            val c = currentTextColor()
            seekRed.progress = Color.red(c)
            seekGreen.progress = Color.green(c)
            seekBlue.progress = Color.blue(c)
        }
        updateSwatches()
        clockView.refreshSettings()
    }

    private fun updateSwatches() {
        val dp = resources.displayMetrics.density
        val selected = prefs.textColor
        colorPresets.forEachIndexed { i, preset ->
            val isSelected = preset == selected
            swatchViews[i].background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(preset ?: Color.TRANSPARENT)
                setStroke(
                    ((if (isSelected) 3 else 1) * dp).toInt(),
                    if (isSelected) getColor(R.color.accent) else Color.parseColor("#66FFFFFF")
                )
            }
        }
    }

    private fun updateKeepAwakeUI() {
        val isDark = isCurrentlyDark()
        val fgColor = if (isDark) Color.WHITE else Color.BLACK

        if (prefs.keepAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            btnBulb.setImageResource(R.drawable.ic_bulb) // Full/Solid
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            btnBulb.setImageResource(R.drawable.ic_bulb_off) // Outline/Slashed style
        }
        btnBulb.setColorFilter(fgColor)
    }

    private fun isCurrentlyDark(): Boolean {
        return when (prefs.theme) {
            "light" -> false
            "dark" -> true
            else -> {
                val uiMode = resources.configuration.uiMode and
                        android.content.res.Configuration.UI_MODE_NIGHT_MASK
                uiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun updateThemeIcon() {
        val isDark = isCurrentlyDark()
        val fgColor = if (isDark) Color.WHITE else Color.BLACK

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark


        btnTheme.setImageResource(when (prefs.theme) {
            "dark" -> R.drawable.ic_moon // Moon for Dark
            "light" -> R.drawable.ic_theme // Sun for Light
            else -> R.drawable.ic_theme_system // Half-filled circle
        })
        btnTheme.setColorFilter(fgColor)

        // Update all other bar icons to match theme color
        findViewById<ImageButton>(R.id.btnMenu).setColorFilter(fgColor)
        findViewById<ImageButton>(R.id.btnFullscreenToggle).setColorFilter(fgColor)
        updateKeepAwakeUI() // Also refreshes bulb color filter
    }

    private fun applyImmersiveMode(enabled: Boolean) {
        @Suppress("DEPRECATION")
        if (enabled) {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }

    private fun setupFontSpinner(spinnerId: Int, current: String, onPick: (String) -> Unit) {
        val spinner = findViewById<Spinner>(spinnerId)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, fontNames)
        val idx = fontNames.indexOf(current).let { if (it >= 0) it else 0 }
        spinner.setSelection(idx, false)
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                onPick(fontNames[position])
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun setupChoiceSpinner(id: Int, choices: List<Pair<String, String>>, current: String, onPick: (String) -> Unit) {
        val spinner = findViewById<Spinner>(id)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, choices.map { it.second })
        spinner.setSelection(choices.indexOfFirst { it.first == current }.coerceAtLeast(0), false)
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                onPick(choices[position].first)
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun setupBatterySpinner() {
        val modes = listOf("off" to "OFF", "on" to "ON", "charging" to "WHILE CHARGING")
        val spinner = findViewById<Spinner>(R.id.spinnerBattery)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, modes.map { it.second })
        spinner.setSelection(modes.indexOfFirst { it.first == prefs.batteryMode }.coerceAtLeast(0), false)
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.batteryMode = modes[position].first
                clockView.refreshSettings()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun bindSwitch(id: Int, current: Boolean, onChange: (Boolean) -> Unit) {
        findViewById<SwitchCompat>(id).apply {
            isChecked = current
            setOnCheckedChangeListener { _, checked -> onChange(checked) }
        }
    }

    private fun bindSlider(
        seekId: Int,
        labelId: Int,
        minusId: Int,
        plusId: Int,
        labelPrefix: String,
        initial: Int,
        displayOffset: Int = 0,
        format: ((Int) -> String)? = null,
        onChange: (Int) -> Unit
    ) {
        val seek = findViewById<SeekBar>(seekId)
        val label = findViewById<TextView>(labelId)
        seek.progress = initial.coerceIn(0, seek.max)

        fun updateLabel(progress: Int) {
            label.text = "$labelPrefix: ${format?.invoke(progress) ?: (progress - displayOffset)}"
        }

        updateLabel(seek.progress)

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updateLabel(progress)
                if (fromUser) onChange(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        findViewById<View>(minusId).setOnClickListener {
            if (seek.progress > 0) {
                seek.progress -= 1
                onChange(seek.progress)
            }
        }
        findViewById<View>(plusId).setOnClickListener {
            if (seek.progress < seek.max) {
                seek.progress += 1
                onChange(seek.progress)
            }
        }
    }
}
