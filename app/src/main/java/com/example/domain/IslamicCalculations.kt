package com.example.domain

import com.example.data.preferences.UserPreferencesState
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerCalcMethod(
    val id: String,
    val displayName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null,
    val note: String
) {
    MWL("MWL", "Muslim World League", 18.0, 17.0, null, "Fajr 18°, Isha 17° — Widely used globally"),
    ISNA("ISNA", "ISNA (North America)", 15.0, 15.0, null, "Fajr 15°, Isha 15° — USA & Canada"),
    EGYPT("EGYPT", "Egyptian General Authority", 19.5, 17.5, null, "Fajr 19.5°, Isha 17.5° — Africa & Middle East"),
    UMM_AL_QURA("UMM_AL_QURA", "Umm al-Qura (Makkah)", 18.5, 0.0, 90, "Fajr 18.5°, Isha 90m after Maghrib"),
    KARACHI("KARACHI", "Univ. of Islamic Sciences, Karachi", 18.0, 18.0, null, "Fajr 18°, Isha 18° — South Asia"),
    TEHRAN("TEHRAN", "Inst. of Geophysics, Tehran", 17.7, 14.0, null, "Fajr 17.7°, Isha 14°"),
    SINGAPORE("SINGAPORE", "MUIS / JAKIM (SE Asia)", 20.0, 18.0, null, "Fajr 20°, Isha 18° — Malaysia & Singapore")
}

enum class HighLatRule(val id: String, val label: String) {
    ANGLE_BASED("ANGLE_BASED", "Angle-Based (Recommended)"),
    ONE_SEVENTH("ONE_SEVENTH", "1/7th of Night"),
    MIDNIGHT("MIDNIGHT", "Middle of the Night"),
    NONE("NONE", "None (Standard)")
}

data class DailyPrayerSchedule(
    val date: LocalDate,
    val imsak: LocalTime?,
    val fajr: LocalTime?,
    val sunrise: LocalTime?,
    val dhuhr: LocalTime,
    val asr: LocalTime?,
    val maghrib: LocalTime?,
    val isha: LocalTime?,
    val solarNoon: LocalTime,
    val dayLengthMinutes: Int?,
    internal val prayerMinutes: Map<String, Long>
)

data class PrayerOccurrence(val name: String, val time: ZonedDateTime, val scheduleDate: LocalDate)

data class HijriDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..30
) {
    val monthName: String get() = HIJRI_MONTHS.getOrElse(month - 1) { "" }
    val formatted: String get() = "$day $monthName $year AH"

    companion object {
        val HIJRI_MONTHS = listOf(
            "Muharram",
            "Safar",
            "Rabi' al-Awwal",
            "Rabi' al-Thani",
            "Jumada al-Ula",
            "Jumada al-Thani",
            "Rajab",
            "Sha'ban",
            "Ramadan",
            "Shawwal",
            "Dhu al-Qi'dah",
            "Dhu al-Hijjah"
        )
    }
}

object IslamicCalculations {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return r * c
    }

    fun calculatePrayerTimes(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        method: PrayerCalcMethod = PrayerCalcMethod.MWL,
        asrHanafi: Boolean = false,
        highLatRule: HighLatRule = HighLatRule.ANGLE_BASED,
        offsets: IntArray = intArrayOf(0, 0, 0, 0, 0)
    ): DailyPrayerSchedule {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val instant = date.atTime(12, 0).atZone(tz.toZoneId()).toInstant()
        val tzHours = tz.getOffset(instant.toEpochMilli()) / 3_600_000.0

        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        var fajr = computeSunAngleTime(jd, latitude, method.fajrAngle, isMorning = true, defaultHours = 5.0)
        val sunrise = computeSunAngleTime(jd, latitude, 0.833, isMorning = true, defaultHours = 6.0)
        val dhuhr = computeMidDay(jd)
        val asrFactor = if (asrHanafi) 2.0 else 1.0
        val asr = computeAsrTime(jd, latitude, asrFactor)
        val sunset = computeSunAngleTime(jd, latitude, 0.833, isMorning = false, defaultHours = 18.0)
        val maghrib = sunset
        var isha = if (method.ishaMinutesAfterMaghrib != null) {
            maghrib + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            computeSunAngleTime(jd, latitude, method.ishaAngle, isMorning = false, defaultHours = 19.5)
        }

        // Apply High-Latitude adjustment if Fajr or Isha is NaN or extreme
        if (highLatRule != HighLatRule.NONE && sunrise.isFinite() && sunset.isFinite()) {
            val nightDuration = timeDiffHours(sunset, sunrise)
            if (fajr.isNaN() || timeDiffHours(fajr, sunrise) > nightPortion(highLatRule, method.fajrAngle) * nightDuration) {
                fajr = sunrise - nightPortion(highLatRule, method.fajrAngle) * nightDuration
            }
            if (method.ishaMinutesAfterMaghrib == null) {
                if (isha.isNaN() || timeDiffHours(sunset, isha) > nightPortion(highLatRule, method.ishaAngle) * nightDuration) {
                    isha = sunset + nightPortion(highLatRule, method.ishaAngle) * nightDuration
                }
            }
        }

        val rawZoneShift = tzHours - longitude / 15.0
        val localZoneShift = rawZoneShift - 24.0 * kotlin.math.round(rawZoneShift / 24.0)
        fun localMinutes(hours: Double, offset: Int = 0): Long? = if (hours.isFinite()) {
            ((hours + localZoneShift) * 60).roundToInt().toLong() + offset
        } else null
        fun clockTime(minutes: Long?): LocalTime? = minutes?.let { LocalTime.MIDNIGHT.plusMinutes(it) }
        val prayers = listOfNotNull(
            localMinutes(fajr, offsets.getOrElse(0) { 0 })?.let { "Fajr" to it },
            localMinutes(dhuhr, offsets.getOrElse(1) { 0 })?.let { "Dhuhr" to it },
            localMinutes(asr, offsets.getOrElse(2) { 0 })?.let { "Asr" to it },
            localMinutes(maghrib, offsets.getOrElse(3) { 0 })?.let { "Maghrib" to it },
            localMinutes(isha, offsets.getOrElse(4) { 0 })?.let { "Isha" to it }
        ).toMap()
        val dayLength = if (sunrise.isFinite() && sunset.isFinite()) {
            (timeDiffHours(sunrise, sunset) * 60).roundToInt()
        } else null

        return DailyPrayerSchedule(
            date = date,
            imsak = clockTime(prayers["Fajr"]?.minus(10)),
            fajr = clockTime(prayers["Fajr"]),
            sunrise = clockTime(localMinutes(sunrise)),
            dhuhr = checkNotNull(clockTime(prayers["Dhuhr"])),
            asr = clockTime(prayers["Asr"]),
            maghrib = clockTime(prayers["Maghrib"]),
            isha = clockTime(prayers["Isha"]),
            solarNoon = checkNotNull(clockTime(localMinutes(dhuhr))),
            dayLengthMinutes = dayLength,
            prayerMinutes = prayers
        )
    }

    fun nextPrayerOccurrences(
        prefs: UserPreferencesState,
        now: java.time.Instant = java.time.Instant.now()
    ): List<PrayerOccurrence> {
        val zone = runCatching { ZoneId.of(prefs.prayerTimeZoneId) }.getOrElse { ZoneId.systemDefault() }
        val today = now.atZone(zone).toLocalDate()
        val method = PrayerCalcMethod.entries.firstOrNull { it.id == prefs.prayerMethodId } ?: PrayerCalcMethod.MWL
        val highLat = HighLatRule.entries.firstOrNull { it.id == prefs.prayerHighLatRule } ?: HighLatRule.ANGLE_BASED
        val offsets = intArrayOf(prefs.prayerFajrOffset, prefs.prayerDhuhrOffset, prefs.prayerAsrOffset,
            prefs.prayerMaghribOffset, prefs.prayerIshaOffset)
        return (-1L..2L).flatMap { day ->
            val date = today.plusDays(day)
            val schedule = calculatePrayerTimes(date, prefs.prayerLatitude, prefs.prayerLongitude,
                zone.id, method, prefs.prayerAsrHanafi, highLat, offsets)
            schedule.prayerMinutes.map { (name, minutes) ->
                PrayerOccurrence(name, date.atStartOfDay().plusMinutes(minutes).atZone(zone), date)
            }
        }.filter { it.time.toInstant().isAfter(now) }.sortedBy { it.time.toInstant() }.distinctBy { it.name }
    }

    private fun nightPortion(rule: HighLatRule, angle: Double): Double = when (rule) {
        HighLatRule.MIDNIGHT -> 0.5
        HighLatRule.ONE_SEVENTH -> 1.0 / 7.0
        HighLatRule.ANGLE_BASED -> angle / 60.0
        HighLatRule.NONE -> 0.5
    }

    private fun timeDiffHours(t1: Double, t2: Double): Double = fixHour(t2 - t1)

    private fun fixHour(a: Double): Double {
        var v = a - 24.0 * floor(a / 24.0)
        if (v < 0) v += 24.0
        return v
    }

    private fun hoursToLocalTime(hours: Double, offsetMinutes: Int): LocalTime {
        if (hours.isNaN()) return LocalTime.MIDNIGHT
        val totalMinutes = ((hours * 60.0).roundToInt() + offsetMinutes).let {
            ((it % 1440) + 1440) % 1440
        }
        return LocalTime.of(totalMinutes / 60, totalMinutes % 60)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun computeMidDay(jd: Double): Double {
        val (_, eqt) = sunPosition(jd + 0.5)
        return fixHour(12.0 - eqt)
    }

    private fun computeSunAngleTime(
        jd: Double,
        lat: Double,
        angle: Double,
        isMorning: Boolean,
        defaultHours: Double
    ): Double {
        val tGuess = defaultHours / 24.0
        val (decl, _) = sunPosition(jd + tGuess)
        val noon = computeMidDay(jd + tGuess)
        val num = -dsin(angle) - dsin(decl) * dsin(lat)
        val den = dcos(decl) * dcos(lat)
        if (abs(den) < 1e-10) return Double.NaN
        val cosVal = num / den
        if (cosVal < -1.0 || cosVal > 1.0) return Double.NaN
        val t = darccos(cosVal) / 15.0
        return noon + if (isMorning) -t else t
    }

    private fun computeAsrTime(jd: Double, lat: Double, shadowFactor: Double): Double {
        val tGuess = 15.0 / 24.0
        val (decl, _) = sunPosition(jd + tGuess)
        val noon = computeMidDay(jd + tGuess)
        val angle = -darccot(shadowFactor + dtan(abs(lat - decl)))
        val num = -dsin(angle) - dsin(decl) * dsin(lat)
        val den = dcos(decl) * dcos(lat)
        if (abs(den) < 1e-10) return Double.NaN
        val cosVal = num / den
        if (cosVal !in -1.0..1.0) return Double.NaN
        val t = darccos(cosVal) / 15.0
        return noon + t
    }

    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun darccos(x: Double) = Math.toDegrees(acos(x.coerceIn(-1.0, 1.0)))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    // ---------- HIJRI CALENDAR CONVERTER (Tabular / Kuwaiti Algorithm) ----------
    fun gregorianToHijri(date: LocalDate): HijriDate {
        val jd = gregorianToJulianDay(date.year, date.monthValue, date.dayOfMonth)
        val l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toInt()
        val l2 = l - 10631 * n + 354
        val j = (floor((10985 - l2) / 5316.0).toInt()) * (floor((50 * l2) / 17719.0).toInt()) +
            (floor(l2 / 5670.0).toInt()) * (floor((43 * l2) / 15238.0).toInt())
        val l3 = l2 - (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) + 29
        val month = floor((24 * l3) / 709.0).toInt()
        val day = l3 - floor((709 * month) / 24.0).toInt()
        val year = 30 * n + j - 30
        return HijriDate(year, month, day)
    }

    fun hijriToGregorian(hijriYear: Int, hijriMonth: Int, hijriDay: Int): LocalDate {
        val jd = floor((11 * hijriYear + 3) / 30.0).toInt() +
            354 * hijriYear + 30 * hijriMonth -
            floor((hijriMonth - 1) / 2.0).toInt() + hijriDay + 1948440 - 385
        return julianDayToGregorian(jd)
    }

    fun hijriMonthLength(hijriYear: Int, hijriMonth: Int): Int {
        val start = hijriToGregorian(hijriYear, hijriMonth, 1)
        val nextMonthStart = if (hijriMonth == 12) {
            hijriToGregorian(hijriYear + 1, 1, 1)
        } else {
            hijriToGregorian(hijriYear, hijriMonth + 1, 1)
        }
        return java.time.temporal.ChronoUnit.DAYS.between(start, nextMonthStart).toInt().coerceIn(29, 30)
    }

    private fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
        return ((1461 * (year + 4800 + (month - 14) / 12)) / 4 +
            (367 * (month - 2 - 12 * ((month - 14) / 12))) / 12 -
            (3 * ((year + 4900 + (month - 14) / 12) / 100)) / 4 +
            day - 32075)
    }

    private fun julianDayToGregorian(jd: Int): LocalDate {
        var l = jd + 68569
        val n = (4 * l) / 146097
        l -= (146097 * n + 3) / 4
        val i = (4000 * (l + 1)) / 1461001
        l -= (1461 * i) / 4 - 31
        val j = (80 * l) / 2447
        val day = l - (2447 * j) / 80
        l = j / 11
        val month = j + 2 - 12 * l
        val year = 100 * (n - 49) + i + l
        return LocalDate.of(year, month, day)
    }

    // ---------- ZAKAT ----------
    data class ZakatResult(
        val totalAssets: Double,
        val netZakatableWealth: Double,
        val nisabThreshold: Double,
        val isEligible: Boolean,
        val zakatDue: Double
    )

    fun calculateZakat(
        cashAndBank: Double,
        goldValue: Double,
        silverValue: Double,
        investmentsAndShares: Double,
        businessInventory: Double,
        shortTermLiabilities: Double,
        nisabThreshold: Double
    ): ZakatResult {
        val gross = (cashAndBank + goldValue + silverValue + investmentsAndShares + businessInventory)
            .coerceAtLeast(0.0)
        val net = (gross - shortTermLiabilities.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val eligible = nisabThreshold.isFinite() && nisabThreshold > 0 && net.isFinite() && net >= nisabThreshold
        val due = if (eligible) net * 0.025 else 0.0
        return ZakatResult(gross, net, nisabThreshold, eligible, due)
    }
}
