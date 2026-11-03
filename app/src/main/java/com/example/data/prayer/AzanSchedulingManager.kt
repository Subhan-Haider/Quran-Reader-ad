package tech.subhan.data.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import tech.subhan.data.receiver.AzanBroadcastReceiver
import tech.subhan.data.service.AzanService
import java.util.*

class AzanSchedulingManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "AzanSchedulingManager"
        private const val PRAYER_ALARM_REQUEST_CODE = 1001
    }

    fun scheduleNextPrayer() {
        val lat = prefs.getFloat("latitude", 21.4225f).toDouble()
        val lng = prefs.getFloat("longitude", 39.8262f).toDouble()
        val methodName = prefs.getString("calculation_method", "MWL") ?: "MWL"
        val juristicName = prefs.getString("asr_juristic", "STANDARD") ?: "STANDARD"
        val azanUrl = prefs.getString("selected_azan_url", "https://www.islamcan.com/audio/adhan/azan1.mp3") ?: ""
        val enabled = prefs.getBoolean("azan_notification_enabled", true)

        val method = try { PrayerTimeCalculator.CalculationMethod.valueOf(methodName) } catch (e: Exception) { PrayerTimeCalculator.CalculationMethod.MWL }
        val asrJuristic = try { PrayerTimeCalculator.AsrJuristic.valueOf(juristicName) } catch (e: Exception) { PrayerTimeCalculator.AsrJuristic.STANDARD }

        scheduleNextPrayer(lat, lng, method, asrJuristic, azanUrl, enabled)
    }

    fun scheduleTestAlarm(delaySeconds: Int, prayerName: String = "Dhuhr", notificationMode: String = "ATHAN") {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val azanUrl = prefs.getString("selected_azan_url", "https://www.islamcan.com/audio/adhan/azan1.mp3") ?: ""

        val triggerTime = System.currentTimeMillis() + (delaySeconds * 1000L)
        val alarmIntent = Intent(context, AzanBroadcastReceiver::class.java).apply {
            putExtra(AzanService.EXTRA_AZAN_URL, azanUrl)
            putExtra(AzanService.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AzanService.EXTRA_NOTIFICATION_MODE, notificationMode)
        }

        val alarmPendingIntent = PendingIntent.getBroadcast(
            context,
            PRAYER_ALARM_REQUEST_CODE,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val showIntent = Intent(context, tech.subhan.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val showPendingIntent = PendingIntent.getActivity(
                context,
                0,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val clockInfo = AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent)
            alarmManager.setAlarmClock(clockInfo, alarmPendingIntent)
            Log.d(TAG, "Test Azan scheduled for $prayerName in $delaySeconds seconds ($notificationMode)")
        } catch (e: Exception) {
            Log.w(TAG, "setAlarmClock failed for test alarm, falling back to exact idle alarm", e)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, alarmPendingIntent)
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, alarmPendingIntent)
                }
            } catch (ex: Exception) {
                Log.e(TAG, "Failed scheduling test alarm", ex)
            }
        }
    }

    private fun scheduleNextPrayer(
        latitude: Double,
        longitude: Double,
        method: PrayerTimeCalculator.CalculationMethod,
        asrJuristic: PrayerTimeCalculator.AsrJuristic,
        azanUrl: String,
        enabled: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        
        val cancelIntent = Intent(context, AzanBroadcastReceiver::class.java)
        val cancelPendingIntent = PendingIntent.getBroadcast(
            context,
            PRAYER_ALARM_REQUEST_CODE,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(cancelPendingIntent)

        if (!enabled) {
            Log.d(TAG, "Azan notifications disabled. Alarm cancelled.")
            return
        }

        val now = Calendar.getInstance()
        val times = PrayerTimeCalculator.calculateTimes(
            latitude, longitude, 
            getOffset(now),
            now, method, asrJuristic
        )

        val nextTime = findNextPrayer(latitude, longitude, method, asrJuristic, times, now)
        if (nextTime != null) {
            val (name, calendar) = nextTime
            val notificationMode = prefs.getString("notification_mode_$name", "ATHAN") ?: "ATHAN"
            
            val alarmIntent = Intent(context, AzanBroadcastReceiver::class.java).apply {
                putExtra(AzanService.EXTRA_AZAN_URL, azanUrl)
                putExtra(AzanService.EXTRA_PRAYER_NAME, name)
                putExtra(AzanService.EXTRA_NOTIFICATION_MODE, notificationMode)
            }
            
            val alarmPendingIntent = PendingIntent.getBroadcast(
                context,
                PRAYER_ALARM_REQUEST_CODE,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val triggerTime = calendar.timeInMillis
            Log.d(TAG, "Scheduling next Azan for $name at ${calendar.time} (timeInMillis=$triggerTime)")

            try {
                val showIntent = Intent(context, tech.subhan.MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showPendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                // Use AlarmClockInfo: Bypasses Android 12+ background start restrictions,
                // ensures 100% exact wake even in Deep Doze mode, and shows clock alarm badge.
                val clockInfo = AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent)
                alarmManager.setAlarmClock(clockInfo, alarmPendingIntent)
                Log.d(TAG, "Successfully scheduled alarm via AlarmManager.setAlarmClock for $name at ${calendar.time}")
            } catch (e: Exception) {
                Log.w(TAG, "setAlarmClock failed, falling back to exact/idle alarm", e)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                triggerTime,
                                alarmPendingIntent
                            )
                        } else {
                            // Fallback to allowWhileIdle if exact alarm permission is missing
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                triggerTime,
                                alarmPendingIntent
                            )
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerTime,
                            alarmPendingIntent
                        )
                    } else {
                        alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            triggerTime,
                            alarmPendingIntent
                        )
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Fallback alarm scheduling also failed", ex)
                    try {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, alarmPendingIntent)
                    } catch (_: Exception) {}
                }
            }
        } else {
            Log.w(TAG, "Could not determine next prayer time to schedule")
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        } else {
            true
        }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    fun requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallbackIntent)
            }
        }
    }

    private fun getOffset(calendar: Calendar): Double {
        val tz = TimeZone.getDefault()
        return tz.getOffset(calendar.timeInMillis).toDouble() / 3600000.0
    }

    private fun findNextPrayer(
        latitude: Double,
        longitude: Double,
        method: PrayerTimeCalculator.CalculationMethod,
        asrJuristic: PrayerTimeCalculator.AsrJuristic,
        times: PrayerTimeCalculator.PrayerTimes, 
        now: Calendar
    ): Pair<String, Calendar>? {
        val isDevCustomEnabled = prefs.getBoolean("dev_custom_times_enabled", false)
        val finalTimes = if (isDevCustomEnabled) {
            val f = prefs.getString("dev_custom_fajr", null) ?: times.fajr
            val d = prefs.getString("dev_custom_dhuhr", null) ?: times.dhuhr
            val a = prefs.getString("dev_custom_asr", null) ?: times.asr
            val m = prefs.getString("dev_custom_maghrib", null) ?: times.maghrib
            val i = prefs.getString("dev_custom_isha", null) ?: times.isha
            times.copy(fajr = f, dhuhr = d, asr = a, maghrib = m, isha = i)
        } else {
            times
        }

        val prayers = listOf(
            "Fajr" to finalTimes.fajr,
            "Dhuhr" to finalTimes.dhuhr,
            "Asr" to finalTimes.asr,
            "Maghrib" to finalTimes.maghrib,
            "Isha" to finalTimes.isha
        )

        for (prayer in prayers) {
            val prayerCal = parseTime(prayer.second, now) ?: continue
            if (prayerCal.after(now)) {
                return prayer.first to prayerCal
            }
        }

        // If all prayers today have passed, schedule Fajr for tomorrow
        val tomorrow = (now.clone() as Calendar).apply { 
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
        }
        val tomorrowTimes = PrayerTimeCalculator.calculateTimes(
            latitude, longitude,
            getOffset(tomorrow),
            tomorrow, method, asrJuristic
        )
        
        val fajrTomorrow = parseTime(tomorrowTimes.fajr, tomorrow)
        return if (fajrTomorrow != null) "Fajr" to fajrTomorrow else null
    }

    private fun parseTime(timeStr: String, baseDate: Calendar): Calendar? {
        if (timeStr == "--:--" || timeStr.isBlank()) return null
        val parts = timeStr.split(":")
        if (parts.size != 2) return null
        
        return (baseDate.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, parts[0].toInt())
            set(Calendar.MINUTE, parts[1].toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
}
