package dev.witec.clockscreensaver

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.view.WindowInsetsCompat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Direct port of pages/index.vue: renders HH : MM SS on one baseline-aligned
 * line, a date line below it, and applies the same circular burn-in drift
 * algorithm as burnoutPreventionSettings + the updateCircularMotion()
 * function in the original.
 */
class ClockScreenView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var forceRealTime: Boolean = false
    private val prefs = Prefs.get(context)
    private val handler = Handler(Looper.getMainLooper())
    private val density = resources.displayMetrics.density

    private val hoursPaint = textPaint()
    private val colonPaint = textPaint()
    private val minutesPaint = textPaint()
    private val secondsPaint = textPaint()
    private val datePaint = textPaint()
    private val batteryPaint = textPaint()
    private val batteryIconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val batteryRect = RectF()
    private val boltPath = Path()

    // Battery state (from the sticky ACTION_BATTERY_CHANGED broadcast)
    private var batteryPct = -1
    private var batteryCharging = false
    private var batteryReceiverRegistered = false
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            updateBattery(intent)
            invalidate()
        }
    }

    private fun updateBattery(intent: Intent?) {
        intent ?: return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level >= 0 && scale > 0) batteryPct = (level * 100f / scale).toInt()
        batteryCharging = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    }

    private fun setBatteryListening(enabled: Boolean) {
        if (enabled && !batteryReceiverRegistered && isAttachedToWindow) {
            updateBattery(context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
            batteryReceiverRegistered = true
        } else if (!enabled && batteryReceiverRegistered) {
            context.unregisterReceiver(batteryReceiver)
            batteryReceiverRegistered = false
        }
    }

    private var hoursStr = "00"
    private var minutesStr = "00"
    private var secondsStr = "00"
    private var amPmStr: String? = null  // "AM"/"PM" in 12-hour mode, null in 24-hour mode
    private val amPmPaint = textPaint()
    private val boundsRect = android.graphics.Rect()
    private var dateStr = ""

    // Burn-in drift state
    private val startTimeMs = System.currentTimeMillis()
    private var driftX = 0f
    private var driftY = 0f

    private val dateFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.ENGLISH)

    private val secondTicker = object : Runnable {
        override fun run() {
            updateTime()
            invalidate()
            handler.postDelayed(this, 1000)
        }
    }

    private val driftTicker = object : Runnable {
        override fun run() {
            updateDrift()
            invalidate()
            handler.postDelayed(this, 10_000)
        }
    }

    private fun textPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.LEFT
    }

    private fun updateTime() {
        val now = Calendar.getInstance()
        if (prefs.dummyData && !forceRealTime) {
            hoursStr = "88"
            amPmStr = if (prefs.timeFormat == "12") "PM" else null
            minutesStr = "88"
            secondsStr = "88"
        } else {
            if (prefs.timeFormat == "12") {
                val h = now.get(Calendar.HOUR).let { if (it == 0) 12 else it }
                hoursStr = h.toString()
                amPmStr = if (now.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
            } else {
                hoursStr = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
                amPmStr = null
            }
            minutesStr = "%02d".format(now.get(Calendar.MINUTE))
            secondsStr = "%02d".format(now.get(Calendar.SECOND))
        }
        dateStr = dateFormat.format(now.time)
    }

    private fun updateDrift() {
        if (!prefs.burnoutEnabled) {
            driftX = 0f
            driftY = 0f
            return
        }
        val radiusPx = prefs.burnoutRadiusUnits * 4f * density
        val cycleSeconds = max(prefs.burnoutCycleMinutes * 60, 1)
        val elapsedSeconds = max((System.currentTimeMillis() - startTimeMs) / 1000.0, 5.0)
        val angle = (elapsedSeconds / cycleSeconds) * (Math.PI * 2)
        driftX = (cos(angle) * radiusPx).toFloat()
        driftY = (sin(angle) * radiusPx).toFloat()
    }

    /** Re-reads all preferences; call after returning from settings. */
    fun refreshSettings() {
        val clockTypeface = ResourcesCompat.getFont(context, Fonts.byName(prefs.clockFontName).resId)
        val dateTypeface = ResourcesCompat.getFont(context, Fonts.byName(prefs.dateFontName).resId)
        listOf(hoursPaint, colonPaint, minutesPaint, secondsPaint).forEach { it.typeface = clockTypeface }
        datePaint.typeface = dateTypeface
        batteryPaint.typeface = dateTypeface

        // Mirrors stores/themeSettings.ts: "dark" = black bg / white text,
        // "light" = white bg / black text, "auto" follows the system setting.
        val isDark = when (prefs.theme) {
            "light" -> false
            "dark" -> true
            else -> {
                val uiMode = resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK
                uiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
            }
        }
        val fg = prefs.textColor ?: if (isDark) Color.WHITE else Color.BLACK
        val bg = if (isDark) Color.BLACK else Color.WHITE
        listOf(hoursPaint, colonPaint, minutesPaint, secondsPaint, datePaint, batteryPaint).forEach { it.color = fg }
        batteryIconPaint.color = fg
        setBackgroundColor(bg)
        setBatteryListening(prefs.batteryMode != "off")

        updateTime()
        updateDrift()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refreshSettings()
        handler.post(secondTicker)
        handler.post(driftTicker)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(secondTicker)
        handler.removeCallbacks(driftTicker)
        setBatteryListening(false)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        fun vw(pct: Float) = pct / 100f * w
        fun vh(pct: Float) = pct / 100f * h

        hoursPaint.textSize = vw(prefs.hoursFontSizeVw)
        minutesPaint.textSize = vw(prefs.minutesFontSizeVw)
        colonPaint.textSize = vw(prefs.minutesDotsFontSizeVw)
        secondsPaint.textSize = vw(prefs.secondsFontSizeVw)
        datePaint.textSize = vw(prefs.dateFontSizeVw)

        val dotsMarginPx = vw(prefs.minutesDotsMarginVw)
        val secondsLeftPaddingPx = vw(prefs.secondsLeftPaddingVw)
        val secondsBoxWidthPx = vw(prefs.secondsWidthVw)
        val dateTopMarginPx = vh(prefs.dateTopMarginVh)
        val dateBottomMarginPx = vh(prefs.dateBottomMarginVh)

        val hoursWidth = hoursPaint.measureText(hoursStr)
        val colonWidth = colonPaint.measureText(":")
        val minutesWidth = minutesPaint.measureText(minutesStr)
        val colonSegmentWidth = dotsMarginPx + colonWidth + dotsMarginPx
        val clockLineWidth = hoursWidth + colonSegmentWidth + minutesWidth + secondsBoxWidthPx

        val hoursFm = hoursPaint.fontMetrics
        val colonFm = colonPaint.fontMetrics
        val minutesFm = minutesPaint.fontMetrics
        val secondsFm = secondsPaint.fontMetrics
        val clockAscent = maxOf(-hoursFm.ascent, -colonFm.ascent, -minutesFm.ascent, -secondsFm.ascent)
        val clockDescent = maxOf(hoursFm.descent, colonFm.descent, minutesFm.descent, secondsFm.descent)
        val clockLineHeight = clockAscent + clockDescent

        val dateWidth = if (dateStr.isNotEmpty()) datePaint.measureText(dateStr) else 0f
        val dateFm = datePaint.fontMetrics
        val dateAscent = -dateFm.ascent
        val dateDescent = dateFm.descent
        val dateLineHeight = if (dateStr.isNotEmpty()) dateAscent + dateDescent else 0f

        val blockHeight = clockLineHeight + dateTopMarginPx + dateLineHeight + dateBottomMarginPx
        // Centre the clock; if the battery indicator is showing and the clock
        // would run into it (e.g. a big clock in landscape), lift the clock.
        val showBattery = batteryPct >= 0 && when (prefs.batteryMode) {
            "on" -> true
            "charging" -> batteryCharging
            else -> false
        }
        var restTop = (h - blockHeight) / 2f
        if (showBattery) {
            val limit = batteryTop(w, h) - 8f * density - radiusLimit() - blockHeight
            restTop = maxOf(minOf(restTop, limit), radiusLimit())
        }
        val blockTop = restTop + driftY
        val centerX = w / 2f + driftX

        // --- Clock line ---
        val clockBaselineY = blockTop + clockAscent
        var x = centerX - clockLineWidth / 2f
        canvas.drawText(hoursStr, x, clockBaselineY, hoursPaint)
        x += hoursWidth + dotsMarginPx
        canvas.drawText(":", x, clockBaselineY, colonPaint)
        x += colonWidth + dotsMarginPx
        canvas.drawText(minutesStr, x, clockBaselineY, minutesPaint)
        x += minutesWidth + secondsLeftPaddingPx
        canvas.drawText(secondsStr, x, clockBaselineY, secondsPaint)

        // AM/PM: small, top-aligned with the hour digits, above the seconds
        amPmStr?.let { amPm ->
            amPmPaint.typeface = secondsPaint.typeface
            amPmPaint.color = secondsPaint.color
            amPmPaint.textSize = secondsPaint.textSize * 0.5f
            hoursPaint.getTextBounds("8", 0, 1, boundsRect)
            val capTop = clockBaselineY + boundsRect.top
            amPmPaint.getTextBounds(amPm, 0, amPm.length, boundsRect)
            canvas.drawText(amPm, x, capTop - boundsRect.top, amPmPaint)
        }

        // --- Date line ---
        if (dateStr.isNotEmpty()) {
            val dateBaselineY = blockTop + clockLineHeight + dateTopMarginPx + dateAscent
            val dateX = centerX - dateWidth / 2f
            canvas.drawText(dateStr, dateX, dateBaselineY, datePaint)
        }

        if (showBattery) drawBattery(canvas, w, h)
    }

    /**
     * Battery icon + percentage, centred at the bottom edge of the screen
     * (above the navigation bar / cutout, whatever the orientation). It
     * follows the burn-in drift like the clock does.
     */
    private fun bottomInsets() = rootWindowInsets?.let {
        WindowInsetsCompat.toWindowInsetsCompat(it, this)
            .getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
    }

    private fun batteryMargin() = 16f * density + radiusLimit()

    /** Top edge of the battery indicator at rest (without drift). */
    private fun batteryTop(w: Float, h: Float): Float {
        batteryPaint.textSize = minOf(w, h) * 0.04f
        val fm = batteryPaint.fontMetrics
        return h - (bottomInsets()?.bottom ?: 0) - batteryMargin() - (fm.descent - fm.ascent)
    }

    private fun drawBattery(canvas: Canvas, w: Float, h: Float) {
        val insets = bottomInsets()
        val insetL = insets?.left?.toFloat() ?: 0f
        val insetR = insets?.right?.toFloat() ?: 0f
        val insetB = insets?.bottom?.toFloat() ?: 0f

        batteryPaint.textSize = minOf(w, h) * 0.04f
        val text = "$batteryPct%"
        val fm = batteryPaint.fontMetrics
        val textH = fm.descent - fm.ascent
        val iconH = textH * 0.55f
        val iconW = iconH * 1.9f
        val nubW = iconH * 0.15f
        val gap = iconH * 0.5f
        val stroke = maxOf(1f, iconH * 0.1f)
        val textW = batteryPaint.measureText(text)
        val totalW = iconW + nubW + gap + textW

        // Leave room for the drift so the indicator never slides off-screen
        val margin = batteryMargin()
        val bottom = h - insetB - margin + driftY
        val baseline = bottom - fm.descent
        val left = insetL + (w - insetL - insetR - totalW) / 2f + driftX
        val iconTop = baseline + (fm.ascent + fm.descent) / 2f - iconH / 2f

        // Outline
        batteryIconPaint.style = Paint.Style.STROKE
        batteryIconPaint.strokeWidth = stroke
        batteryRect.set(left, iconTop, left + iconW, iconTop + iconH)
        canvas.drawRoundRect(batteryRect, stroke * 1.5f, stroke * 1.5f, batteryIconPaint)
        // Nub
        batteryIconPaint.style = Paint.Style.FILL
        batteryRect.set(left + iconW, iconTop + iconH * 0.3f, left + iconW + nubW, iconTop + iconH * 0.7f)
        canvas.drawRect(batteryRect, batteryIconPaint)
        // Level fill
        val pad = stroke * 1.8f
        val fillW = (iconW - pad * 2) * (batteryPct.coerceIn(0, 100) / 100f)
        batteryRect.set(left + pad, iconTop + pad, left + pad + fillW, iconTop + iconH - pad)
        canvas.drawRect(batteryRect, batteryIconPaint)
        // Charging bolt, cut out of the fill in the background color
        if (batteryCharging) {
            val cx = left + iconW / 2f
            val cy = iconTop + iconH / 2f
            val s = iconH * 0.42f
            boltPath.reset()
            boltPath.moveTo(cx + s * 0.25f, cy - s)
            boltPath.lineTo(cx - s * 0.45f, cy + s * 0.12f)
            boltPath.lineTo(cx - s * 0.02f, cy + s * 0.12f)
            boltPath.lineTo(cx - s * 0.25f, cy + s)
            boltPath.lineTo(cx + s * 0.45f, cy - s * 0.12f)
            boltPath.lineTo(cx + s * 0.02f, cy - s * 0.12f)
            boltPath.close()
            val fg = batteryIconPaint.color
            canvas.drawPath(boltPath, batteryIconPaint)
            batteryIconPaint.style = Paint.Style.STROKE
            batteryIconPaint.strokeWidth = stroke * 0.8f
            batteryIconPaint.color = backgroundColorOr(Color.BLACK)
            canvas.drawPath(boltPath, batteryIconPaint)
            batteryIconPaint.color = fg
        }

        canvas.drawText(text, left + iconW + nubW + gap, baseline, batteryPaint)
    }

    private fun radiusLimit() = prefs.burnoutRadiusUnits * 4f * density

    private fun backgroundColorOr(default: Int): Int =
        (background as? android.graphics.drawable.ColorDrawable)?.color ?: default
}
