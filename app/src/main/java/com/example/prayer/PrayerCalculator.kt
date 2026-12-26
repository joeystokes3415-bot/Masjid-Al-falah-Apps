package com.example.prayer

import com.example.data.PrayerTimeItem
import com.example.data.RamadhanCountdown
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object PrayerCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    // Kemenag RI standard angles & ihtiyat safety minutes
    private const val FAJR_ANGLE = 20.0
    private const val ISHA_ANGLE = 18.0
    private const val IHTIYAT_MIN = 2.0

    fun calculateDailySchedule(
        latitude: Double,
        longitude: Double,
        calendar: Calendar = Calendar.getInstance()
    ): List<PrayerTimeItem> {
        val tzOffsetHours = calendar.timeZone.getOffset(calendar.timeInMillis) / 3_600_000.0
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)
        val (declination, eqTime) = sunPosition(jd + 0.5)

        val dhuhrTime = fixHour(12.0 + tzOffsetHours - longitude / 15.0 - eqTime)
        val sunriseTime = dhuhrTime - hourAngle(latitude, declination, 0.833) / 15.0
        val sunsetTime = dhuhrTime + hourAngle(latitude, declination, 0.833) / 15.0
        val fajrTime = dhuhrTime - hourAngle(latitude, declination, FAJR_ANGLE) / 15.0
        val ishaTime = dhuhrTime + hourAngle(latitude, declination, ISHA_ANGLE) / 15.0
        val asrTime = dhuhrTime + asrHourAngle(latitude, declination, shadowFactor = 1.0) / 15.0
        val dhuhaTime = sunriseTime + 28.0 / 60.0

        val subuhRounded = toHourMin(fajrTime + IHTIYAT_MIN / 60.0)
        val imsakRounded = offsetMinutes(subuhRounded.first, subuhRounded.second, -10)
        val syuruqRounded = toHourMin(sunriseTime)
        val dhuhaRounded = toHourMin(dhuhaTime)
        val dzuhurRounded = toHourMin(dhuhrTime + IHTIYAT_MIN / 60.0)
        val asharRounded = toHourMin(asrTime + IHTIYAT_MIN / 60.0)
        val maghribRounded = toHourMin(sunsetTime + IHTIYAT_MIN / 60.0)
        val isyaRounded = toHourMin(ishaTime + IHTIYAT_MIN / 60.0)

        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val rawList = listOf(
            Triple("imsak", "Imsak" to "الإمساك", imsakRounded to true),
            Triple("subuh", "Subuh" to "الفجر", subuhRounded to true),
            Triple("syuruq", "Terbit" to "الشروق", syuruqRounded to false),
            Triple("dhuha", "Dhuha" to "الضحى", dhuhaRounded to false),
            Triple("dzuhur", "Dzuhur" to "الظهر", dzuhurRounded to true),
            Triple("ashar", "Ashar" to "العصر", asharRounded to true),
            Triple("maghrib", "Maghrib" to "المغرب", maghribRounded to true),
            Triple("isya", "Isya" to "العشاء", isyaRounded to true)
        )

        val mainPrayerIds = setOf("subuh", "dzuhur", "ashar", "maghrib", "isya")
        val nextPrayerId = rawList.firstOrNull { (id, _, timePair) ->
            id in mainPrayerIds && (timePair.first.first * 60 + timePair.first.second) > nowMinutes
        }?.first ?: "subuh"

        return rawList.map { (id, names, timePair) ->
            val (hm, reminderCapable) = timePair
            val totalMin = hm.first * 60 + hm.second
            PrayerTimeItem(
                id = id,
                name = names.first,
                arabicName = names.second,
                hour = hm.first,
                minute = hm.second,
                isNext = id == nextPrayerId,
                isPassed = totalMin <= nowMinutes && !(id == "subuh" && nextPrayerId == "subuh" && nowMinutes > 1200),
                reminderCapable = reminderCapable
            )
        }
    }

    fun calculateNextPrayerCountdown(
        schedule: List<PrayerTimeItem>,
        now: Calendar = Calendar.getInstance()
    ): Pair<PrayerTimeItem, String> {
        val next = schedule.firstOrNull { it.isNext } ?: schedule.first { it.id == "subuh" }
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, next.hour)
            set(Calendar.MINUTE, next.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val diffSec = ((target.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(0L)
        val hours = diffSec / 3600L
        val mins = (diffSec % 3600L) / 60L
        val secs = diffSec % 60L
        return next to String.format("%02d:%02d:%02d", hours, mins, secs)
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatIndonesianDate(calendar: Calendar = Calendar.getInstance()): String {
        val days = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
        val months = arrayOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val dayName = days[calendar.get(Calendar.DAY_OF_WEEK) - 1]
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val monthName = months[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR)
        return "$dayName, $day $monthName $year"
    }

    fun calculateHijriDate(calendar: Calendar = Calendar.getInstance()): Triple<Int, Int, Int> {
        val y = calendar.get(Calendar.YEAR)
        val m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)
        val jd = julianDate(y, m, d).toLong()
        val l0 = jd - 1948440L + 10632L
        val n = (l0 - 1L) / 10631L
        val l1 = l0 - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) + (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l2) / 709L).toInt()
        val hDay = (l2 - (709L * hMonth) / 24L).toInt()
        val hYear = (30L * n + j - 30L).toInt()
        return Triple(hDay, hMonth, hYear)
    }

    fun formatHijriDate(calendar: Calendar = Calendar.getInstance()): String {
        val months = arrayOf(
            "Muharram", "Safar", "Rabi'ul Awal", "Rabi'ul Akhir",
            "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
            "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
        )
        val (day, month, year) = calculateHijriDate(calendar)
        val monthName = months.getOrElse(month - 1) { "Ramadhan" }
        return "$day $monthName $year H"
    }

    fun defaultNextRamadhanTargetEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
        val targets = listOf(
            // Approximate 1 Ramadan dates (midnight WIB)
            makeEpoch(2027, Calendar.FEBRUARY, 8),
            makeEpoch(2028, Calendar.JANUARY, 28),
            makeEpoch(2029, Calendar.JANUARY, 16),
            makeEpoch(2030, Calendar.JANUARY, 5)
        )
        return targets.firstOrNull { it > nowMs - 30L * 86_400_000L } ?: (nowMs + 45L * 86_400_000L)
    }

    fun calculateRamadhanCountdown(
        configuredTargetMs: Long?,
        schedule: List<PrayerTimeItem>,
        nowMs: Long = System.currentTimeMillis()
    ): RamadhanCountdown {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val (_, hMonth, hYear) = calculateHijriDate(cal)
        val rawTarget = if (configuredTargetMs != null && configuredTargetMs > nowMs - 30L * 86_400_000L) {
            configuredTargetMs
        } else {
            defaultNextRamadhanTargetEpochMs(nowMs)
        }

        // Check if currently within the 30-day Ramadan window
        val inRamadhanByTarget = nowMs >= rawTarget && nowMs < rawTarget + 30L * 86_400_000L
        val targetCal = Calendar.getInstance().apply { timeInMillis = rawTarget }
        val targetHijriYear = calculateHijriDate(targetCal).third.let {
            if (it < hYear) hYear + 1 else it
        }

        if (inRamadhanByTarget || hMonth == 9) {
            val maghrib = schedule.firstOrNull { it.id == "maghrib" }
            val imsak = schedule.firstOrNull { it.id == "imsak" }
            val isBeforeMaghrib = maghrib != null &&
                (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)) < (maghrib.hour * 60 + maghrib.minute)
            val nextEvent = if (isBeforeMaghrib) maghrib else imsak
            val targetEvent = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, nextEvent?.hour ?: 18)
                set(Calendar.MINUTE, nextEvent?.minute ?: 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMs) add(Calendar.DAY_OF_YEAR, 1)
            }
            val diffSec = ((targetEvent.timeInMillis - nowMs) / 1000L).coerceAtLeast(0L)
            return RamadhanCountdown(
                isRamadhanActive = true,
                targetLabel = if (isBeforeMaghrib) "Menuju Buka Puasa" else "Menuju Waktu Imsak",
                subLabel = "Ramadhan Mubarak $hYear H",
                days = 0L,
                hours = diffSec / 3600L,
                minutes = (diffSec % 3600L) / 60L,
                seconds = diffSec % 60L,
                ramadhanYearHijri = hYear
            )
        }

        val effectiveTarget = if (rawTarget > nowMs) rawTarget else defaultNextRamadhanTargetEpochMs(nowMs)
        val diffSec = ((effectiveTarget - nowMs) / 1000L).coerceAtLeast(0L)
        val days = diffSec / 86_400L
        val hours = (diffSec % 86_400L) / 3600L
        val minutes = (diffSec % 3600L) / 60L
        val seconds = diffSec % 60L

        return RamadhanCountdown(
            isRamadhanActive = false,
            targetLabel = "Menuju Ramadhan $targetHijriYear H",
            subLabel = "Perkiraan 1 Ramadhan · Persiapkan diri & amal",
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            ramadhanYearHijri = targetHijriYear
        )
    }

    private fun makeEpoch(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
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
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        return decl to eqt
    }

    private fun hourAngle(lat: Double, decl: Double, angle: Double): Double {
        val term = (-sinDeg(angle) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(term.coerceIn(-1.0, 1.0))
    }

    private fun asrHourAngle(lat: Double, decl: Double, shadowFactor: Double): Double {
        val angle = -acotDeg(shadowFactor + tanDeg(abs(lat - decl)))
        return hourAngle(lat, decl, angle)
    }

    private fun toHourMin(hoursRaw: Double): Pair<Int, Int> {
        val hFixed = fixHour(hoursRaw + 0.5 / 60.0)
        val h = floor(hFixed).toInt()
        val m = floor((hFixed - h) * 60.0).toInt()
        return h.coerceIn(0, 23) to m.coerceIn(0, 59)
    }

    private fun offsetMinutes(hour: Int, minute: Int, delta: Int): Pair<Int, Int> {
        val total = (hour * 60 + minute + delta + 1440) % 1440
        return (total / 60) to (total % 60)
    }

    private fun fixAngle(a: Double): Double = (a - 360.0 * floor(a / 360.0))
    private fun fixHour(a: Double): Double = (a - 24.0 * floor(a / 24.0))
    private fun sinDeg(d: Double): Double = sin(d * PI / 180.0)
    private fun cosDeg(d: Double): Double = cos(d * PI / 180.0)
    private fun tanDeg(d: Double): Double = tan(d * PI / 180.0)
    private fun asinDeg(x: Double): Double = asin(x) * 180.0 / PI
    private fun acosDeg(x: Double): Double = acos(x) * 180.0 / PI
    private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
    private fun acotDeg(x: Double): Double = atan(1.0 / x) * 180.0 / PI
}
