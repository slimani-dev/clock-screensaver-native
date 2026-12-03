package dev.witec.clockscreensaver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity

class PreviewActivity : AppCompatActivity() {

    private lateinit var clockView: ClockScreenView
    private var powerDisconnectReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        clockView = ClockScreenView(this)
        clockView.forceRealTime = true
        clockView.setBackgroundColor(android.graphics.Color.BLACK)
        clockView.setOnClickListener { finish() }
        setContentView(clockView)

        applyImmersive()

        // If we were launched because the charger was plugged in, exit as
        // soon as it's unplugged again — same as pulling your phone off a
        // nightstand dock.
        val autoLaunched = intent?.getBooleanExtra(EXTRA_AUTO_LAUNCHED, false) == true
        if (autoLaunched) {
            powerDisconnectReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    finish()
                }
            }
            registerReceiver(powerDisconnectReceiver, IntentFilter(Intent.ACTION_POWER_DISCONNECTED))
        }
    }

    override fun onResume() {
        super.onResume()
        clockView.refreshSettings()
        applyImmersive()
        window.attributes = window.attributes.apply {
            screenBrightness = Prefs.get(this@PreviewActivity).screensaverWindowBrightness()
        }
    }

    private fun applyImmersive() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
    }

    override fun onDestroy() {
        super.onDestroy()
        powerDisconnectReceiver?.let { runCatching { unregisterReceiver(it) } }
    }

    companion object {
        const val EXTRA_AUTO_LAUNCHED = "auto_launched"
    }
}
