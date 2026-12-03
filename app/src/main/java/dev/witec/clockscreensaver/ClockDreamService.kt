package dev.witec.clockscreensaver

import android.service.dreams.DreamService
import android.view.View
import android.view.WindowManager

class ClockDreamService : DreamService() {

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        isInteractive = false   // a single tap ends the dream
        isFullscreen = true
        isScreenBright = true   // keep screen at normal brightness; user can dim via system settings

        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyBrightness()

        val clockView = ClockScreenView(this)
        clockView.forceRealTime = true
        clockView.setBackgroundColor(android.graphics.Color.BLACK)
        setContentView(clockView)

        clockView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LOW_PROFILE
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE
            )
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        applyBrightness() // re-apply in case the dream framework reset the window attributes
    }

    /** User-chosen screensaver brightness (Settings > SCREENSAVER BRIGHTNESS). */
    private fun applyBrightness() {
        val w = window ?: return
        w.attributes = w.attributes.apply { screenBrightness = Prefs.get(this@ClockDreamService).screensaverWindowBrightness() }
    }
}
