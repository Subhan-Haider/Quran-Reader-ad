package tech.subhan.data.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.util.Log
import tech.subhan.data.prayer.AzanSchedulingManager
import tech.subhan.data.service.AzanService

class AzanBroadcastReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "AzanBroadcastReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "onReceive triggered with action: $action")

        // Handle device reboot, time change, timezone change, or permission change
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.LOCKED_BOOT_COMPLETED" ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == "android.intent.action.TIME_SET" ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        ) {
            Log.d(TAG, "System event $action received. Rescheduling Azan alarms.")
            AzanSchedulingManager(context).scheduleNextPrayer()
            return
        }

        // Acquire a temporary wake lock so CPU doesn't sleep before AzanService starts
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "QuranReader:AzanReceiverWakeLock"
        )?.apply {
            setReferenceCounted(false)
            acquire(30 * 1000L) // 30 seconds timeout
        }

        try {
            val azanUrl = intent.getStringExtra(AzanService.EXTRA_AZAN_URL) ?: ""
            val prayerName = intent.getStringExtra(AzanService.EXTRA_PRAYER_NAME) ?: "Prayer"

            val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
            val notificationMode = intent.getStringExtra(AzanService.EXTRA_NOTIFICATION_MODE)
                ?: prefs.getString("notification_mode_$prayerName", "ATHAN")
                ?: "ATHAN"

            Log.d(TAG, "Triggering Azan for $prayerName with mode $notificationMode (url=$azanUrl)")

            AzanService.start(context, azanUrl, prayerName, notificationMode)

            // Immediately schedule the next prayer
            AzanSchedulingManager(context).scheduleNextPrayer()
        } catch (e: Exception) {
            Log.e(TAG, "Error executing Azan broadcast", e)
        } finally {
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error releasing wake lock", e)
            }
        }
    }
}
