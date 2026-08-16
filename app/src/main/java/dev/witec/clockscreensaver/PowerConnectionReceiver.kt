package dev.witec.clockscreensaver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * ACTION_POWER_CONNECTED is one of the broadcasts explicitly exempted from
 * the Android 8+ implicit-broadcast restrictions, so a manifest-registered
 * receiver still fires reliably here even with the app in the background —
 * this is what makes the "fallback" screensaver work on phones where the
 * OEM hides the real Daydream/Screen saver setting (Samsung, Xiaomi, etc.).
 */
class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_POWER_CONNECTED) return

        val prefs = Prefs.get(context)
        if (!prefs.autoLaunchOnCharge) return

        val launchIntent = Intent(context, PreviewActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(PreviewActivity.EXTRA_AUTO_LAUNCHED, true)
        }
        context.startActivity(launchIntent)
    }
}
