package tech.subhan.data.prayer

import java.util.Calendar
import kotlin.math.*

object PrayerTimeCalculator {

    enum class CalculationMethod(val fajrAngle: Double, val ishaAngle: Double, val useUmmAlQura: Boolean = false) {
        MWL(18.0, 17.0),               // Muslim World League
        ISNA(15.0, 15.0),              // Islamic Society of North America
        EGYPT(19.5, 17.5),             // Egyptian General Authority of Survey
        UMM_AL_QURA(18.5, 0.0, true),  // Umm Al-Qura University, Makkah
        KARACHI(18.0, 18.0)            // University of Islamic Sciences, Karachi
    }

    enum class AsrJuristic(val shadowFactor: Double) {
        STANDARD(1.0), // Shafii, Maliki, Hanbali
        HANAFI(2.0)    // Hanafi
    }

    data class PrayerTimes(
        val fajr: String,
        val sunrise: String,
        val dhuhr: String,
        val asr: String,
        val maghrib: String,
        val isha: String
    )

    private fun formatTime(hour: Double): String {
        if (hour.isNaN() || hour.isInfinite()) return "--:--"
        
        var h = hour
        while (h < 0) h += 24.0
        while (h >= 24) h -= 24.0
        
        val totalMinutes = (h * 60.0).roundToInt()
        val minutes = totalMinutes % 60
        val hours = (totalMinutes / 60) % 24
        
        return String.format("%02d:%02d", hours, minutes)
    }

    fun calculateTimes(
        latitude: Double,
        longitude: Double,
        timezoneOffset: Double, // in hours
        calendar: Calendar,
        method: CalculationMethod = CalculationMethod.MWL,
        asrJuristic: AsrJuristic = AsrJuristic.STANDARD
    ): PrayerTimes {
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        
        // Solar position approximations
        val d = dayOfYear.toDouble()
        val g = Math.toRadians(357.529 + 0.98560028 * d)
        val q = Math.toRadians(280.459 + 0.98564736 * d)
        val L = q + Math.toRadians(1.915 * sin(g) + 0.020 * sin(2.0 * g))
        
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        
        var RA = atan2(cos(e) * sin(L), cos(L))
        if (RA < 0) RA += 2.0 * Math.PI
        
        val declination = asin(sin(e) * sin(L))
        
        var EqT = (q - RA) / (2.0 * Math.PI) * 24.0
        while (EqT < -12.0) EqT += 24.0
        while (EqT > 12.0) EqT -= 24.0
        
        // Solar Noon (Dhuhr)
        val dhuhrHour = 12.0 + timezoneOffset - (longitude / 15.0) - EqT
        
        fun hourAngle(altitudeDegrees: Double, isMorning: Boolean): Double {
            val altRad = Math.toRadians(altitudeDegrees)
            val latRad = Math.toRadians(latitude)
            
            val cosH = (sin(altRad) - sin(latRad) * sin(declination)) / (cos(latRad) * cos(declination))
            if (cosH < -1.0 || cosH > 1.0) {
                return Double.NaN
            }
            
            val hRad = acos(cosH)
            val hHours = Math.toDegrees(hRad) / 15.0
            return if (isMorning) -hHours else hHours
        }
        
        // Sunrise and Sunset (Maghrib)
        val sunriseOffset = hourAngle(-0.833, true)
        val sunsetOffset = hourAngle(-0.833, false)
        
        val sunriseHour = if (sunriseOffset.isNaN()) Double.NaN else dhuhrHour + sunriseOffset
        val maghribHour = if (sunsetOffset.isNaN()) Double.NaN else dhuhrHour + sunsetOffset
        
        // Fajr
        val fajrOffset = hourAngle(-method.fajrAngle, true)
        val fajrHour = if (fajrOffset.isNaN()) Double.NaN else dhuhrHour + fajrOffset
        
        // Asr
        val latRad = Math.toRadians(latitude)
        val zenithAngle = abs(latRad - declination)
        val asrAltitudeRad = atan(1.0 / (asrJuristic.shadowFactor + tan(zenithAngle)))
        val asrAltitudeDeg = Math.toDegrees(asrAltitudeRad)
        val asrOffset = hourAngle(asrAltitudeDeg, false)
        val asrHour = if (asrOffset.isNaN()) Double.NaN else dhuhrHour + asrOffset
        
        // Isha
        val ishaHour = if (method.useUmmAlQura) {
            if (maghribHour.isNaN()) Double.NaN else maghribHour + 1.5
        } else {
            val ishaOffset = hourAngle(-method.ishaAngle, false)
            if (ishaOffset.isNaN()) Double.NaN else dhuhrHour + ishaOffset
        }
        
        return PrayerTimes(
            fajr = formatTime(fajrHour),
            sunrise = formatTime(sunriseHour),
            dhuhr = formatTime(dhuhrHour),
            asr = formatTime(asrHour),
            maghrib = formatTime(maghribHour),
            isha = formatTime(ishaHour)
        )
    }
}
