package com.example

import com.example.data.backup.BackupManager
import com.example.data.local.ImportantDateEntity
import com.example.data.preferences.UserPreferencesState
import com.example.domain.DateCalculatorEngine
import com.example.domain.FinanceCalculatorEngine
import com.example.domain.IslamicCalculations
import com.example.domain.PrayerCalcMethod
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import com.example.domain.HouseholdCalculatorEngine
import com.example.domain.importantOccurrenceInYear
import com.example.domain.nextImportantOccurrence
import com.example.domain.randomIntegers
import com.example.ui.utilities.buildWifiPayload
import java.security.SecureRandom
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EverydayAuditTest {

    @Test
    fun `boundary dates do not crash leap-day birthdays or disappear in short months`() {
        val age = requireNotNull(DateCalculatorEngine.calculateAge(
            LocalDate.of(2000, 2, 29), LocalDate.of(2025, 3, 1)
        ))
        assertEquals(25, age.years)
        assertTrue(age.daysUntilNextBirthday > 0)

        val birthday = ImportantDateEntity(title = "Leap birthday", month = 2, dayOfMonth = 29)
        assertEquals(LocalDate.of(2025, 2, 28), importantOccurrenceInYear(birthday, 2025))
        assertEquals(LocalDate.of(2024, 2, 29), importantOccurrenceInYear(birthday, 2024))
        assertNull(importantOccurrenceInYear(birthday.copy(month = 4, dayOfMonth = 31), 2025))
        assertEquals(LocalDate.of(2025, 2, 28),
            nextImportantOccurrence(birthday, LocalDate.of(2025, 2, 28)))
        assertEquals(LocalDate.of(2026, 2, 28),
            nextImportantOccurrence(birthday, LocalDate.of(2025, 3, 1)))
    }

    @Test
    fun `working-day calculation handles long ranges and weekend overrides`() {
        assertEquals(0L, DateCalculatorEngine.workingDaysBetween(
            LocalDate.of(2025, 1, 4), LocalDate.of(2025, 1, 5)
        ))
        assertEquals(1L, DateCalculatorEngine.workingDaysBetween(
            LocalDate.of(2025, 1, 3), LocalDate.of(2025, 1, 3)
        ))
        // Includes both endpoints and excludes Fri/Sat.
        assertEquals(3L, DateCalculatorEngine.workingDaysBetween(
            LocalDate.of(2025, 1, 2), LocalDate.of(2025, 1, 6),
            weekendDays = setOf(java.time.DayOfWeek.FRIDAY, java.time.DayOfWeek.SATURDAY)
        ))
        assertEquals(0L, DateCalculatorEngine.workingDaysBetween(
            LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31),
            weekendDays = java.time.DayOfWeek.entries.toSet()
        ))
    }

    @Test
    fun `random number generation covers the full signed integer range`() {
        val rng = SecureRandom()
        val min = randomIntegers(Int.MIN_VALUE, Int.MAX_VALUE, 50, unique = true, random = rng)
        assertEquals(50, min.size)
        assertEquals(50, min.toSet().size)

        val fixed = randomIntegers(7, 7, 1, unique = true, random = rng)
        assertEquals(listOf(7), fixed)
        assertTrue(runCatching { randomIntegers(1, 2, 3, unique = true, random = rng) }.isFailure)
    }

    @Test
    fun `loan and tank calculations reject pathological inputs`() {
        val zeroRate = FinanceCalculatorEngine.calculateLoanEmi(1200.0, 0.0, 12)
        assertEquals(100.0, zeroRate.monthlyEmi, 1e-9)
        val tinyRate = FinanceCalculatorEngine.calculateLoanEmi(10000.0, 0.0001, 1)
        assertTrue(tinyRate.monthlyEmi.isFinite())
        assertEquals(0.0, HouseholdCalculatorEngine.rectangularTankLiters(-2.0, 1.0, 1.5), 0.0)
        assertEquals(0.0, HouseholdCalculatorEngine.cylindricalTankLiters(-2.0, 1.5), 0.0)
    }

    @Test
    fun `wifi qr payload escapes reserved characters and open networks`() {
        assertEquals("WIFI:T:WPA;S:Cafe\\;Guest;P:p\\:a\\\\ss;H:true;;",
            buildWifiPayload("Cafe;Guest", "p:a\\ss", "WPA", hidden = true))
        assertEquals("WIFI:T:nopass;S:Library;;",
            buildWifiPayload("Library", "", "nopass", hidden = false))
        assertEquals("", buildWifiPayload("", "secret", "WPA", hidden = false))
        assertEquals("", buildWifiPayload("Guest", "", "WPA", hidden = false))
    }

    @Test
    fun `next prayer occurrences remain sorted across midnight`() {
        val prefs = UserPreferencesState(prayerMethodId = PrayerCalcMethod.MWL.id)
        val now = java.time.Instant.now()
        val list = IslamicCalculations.nextPrayerOccurrences(prefs, now)
        assertEquals(5, list.size)
        assertEquals(list.size, list.map { it.name }.toSet().size)
        assertTrue(list.all { it.time.toInstant().isAfter(now) })
        assertEquals(list.sortedBy { it.time.toInstant() }, list)
        assertNotNull(IslamicCalculations.calculatePrayerTimes(
            LocalDate.now(), prefs.prayerLatitude, prefs.prayerLongitude,
            prefs.prayerTimeZoneId, PrayerCalcMethod.MWL
        ).dhuhr)
    }

    @Test
    fun `backup validation rejects incomplete files before destructive restore`() {
        val result = runCatching { BackupManager.readSections("""{"schemaVersion":1}""") }
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        val unsupported = runCatching { BackupManager.readSections("""{"schemaVersion":2}""") }
        assertTrue(unsupported.isFailure)
    }

    @Test
    fun `unit conversion returns finite values for ordinary temperatures`() {
        assertEquals(32.0, UnitConverterEngine.convert(UnitCategory.TEMPERATURE, 0.0, "c", "f"), 1e-9)
        assertEquals(273.15, UnitConverterEngine.convert(UnitCategory.TEMPERATURE, 0.0, "c", "k"), 1e-9)
    }
}
