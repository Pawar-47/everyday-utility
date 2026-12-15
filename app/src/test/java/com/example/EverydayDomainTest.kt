package com.example

import com.example.domain.DateCalculatorEngine
import com.example.domain.EvalResult
import com.example.domain.ExpressionEvaluator
import com.example.domain.FinanceCalculatorEngine
import com.example.domain.HouseholdCalculatorEngine
import com.example.domain.IslamicCalculations
import com.example.domain.PrayerCalcMethod
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EverydayDomainTest {

    @Test
    fun `expression evaluator handles precedence, scientific, and division by zero`() {
        val r1 = ExpressionEvaluator.evaluate("2 + 3 * 4") as EvalResult.Success
        assertEquals(14.0, r1.value, 1e-9)

        val r2 = ExpressionEvaluator.evaluate("sin(30) + cos(60)", isDegrees = true) as EvalResult.Success
        assertEquals(1.0, r2.value, 1e-6)

        val r3 = ExpressionEvaluator.evaluate("5! + sqrt(16)") as EvalResult.Success
        assertEquals(124.0, r3.value, 1e-9)

        val err = ExpressionEvaluator.evaluate("10 / 0")
        assertTrue(err is EvalResult.Error)
    }

    @Test
    fun `unit conversions match physical constants`() {
        val kmToMi = UnitConverterEngine.convert(UnitCategory.LENGTH, 1.609344, "km", "mi")
        assertEquals(1.0, kmToMi, 1e-6)

        val mToFt = UnitConverterEngine.convert(UnitCategory.LENGTH, 1.0, "m", "ft")
        assertEquals(3.28084, mToFt, 1e-4)

        val cToF = UnitConverterEngine.convert(UnitCategory.TEMPERATURE, 100.0, "c", "f")
        assertEquals(212.0, cToF, 1e-6)

        val kToC = UnitConverterEngine.convert(UnitCategory.TEMPERATURE, 0.0, "k", "c")
        assertEquals(-273.15, kToC, 1e-6)

        val gibToMib = UnitConverterEngine.convert(UnitCategory.STORAGE, 1.0, "gib", "mib")
        assertEquals(1024.0, gibToMib, 1e-6)
    }

    @Test
    fun `finance and household calculations are accurate`() {
        // $10,000 at 12% annual for 12 months => EMI ~888.49
        val loan = FinanceCalculatorEngine.calculateLoanEmi(10000.0, 12.0, 12)
        assertEquals(888.49, loan.monthlyEmi, 0.05)

        val compound = FinanceCalculatorEngine.calculateCompoundInterest(1000.0, 10.0, 2.0, 1)
        assertEquals(1210.0, compound.finalAmount, 1e-6)

        val tiles = HouseholdCalculatorEngine.tilesNeeded(4.0, 5.0, 50.0, 50.0, 0.0, 10.0)
        // 20 m^2 / 0.25 m^2 = 80 tiles + 10% = 88 tiles
        assertEquals(88, tiles)

        val tank = HouseholdCalculatorEngine.rectangularTankLiters(2.0, 1.0, 1.5)
        assertEquals(3000.0, tank, 1e-6)
    }

    @Test
    fun `date and age calculations verify known calendar cases`() {
        val age = DateCalculatorEngine.calculateAge(LocalDate.of(2000, 1, 1), LocalDate.of(2025, 1, 1))!!
        assertEquals(25, age.years)
        assertEquals(0, age.months)

        // Mon Dec 15 2025 to Fri Dec 19 2025 => 5 working days
        val workDays = DateCalculatorEngine.workingDaysBetween(
            LocalDate.of(2025, 12, 15),
            LocalDate.of(2025, 12, 19)
        )
        assertEquals(5L, workDays)
    }

    @Test
    fun `islamic qibla, prayer times, hijri, and zakat verify known values`() {
        // From London (51.5072, -0.1276), Qibla is ~119 degrees ESE
        val qiblaLondon = IslamicCalculations.calculateQiblaBearing(51.5072, -0.1276)
        assertTrue(qiblaLondon in 115.0..123.0)

        // From New York (40.7128, -74.0060), Qibla is ~58 degrees ENE
        val qiblaNy = IslamicCalculations.calculateQiblaBearing(40.7128, -74.0060)
        assertTrue(qiblaNy in 55.0..62.0)

        val schedule = IslamicCalculations.calculatePrayerTimes(
            LocalDate.of(2026, 6, 15),
            21.4225,
            39.8262,
            "Asia/Riyadh",
            PrayerCalcMethod.UMM_AL_QURA
        )
        val fajr = requireNotNull(schedule.fajr)
        val sunrise = requireNotNull(schedule.sunrise)
        val asr = requireNotNull(schedule.asr)
        val maghrib = requireNotNull(schedule.maghrib)
        val isha = requireNotNull(schedule.isha)
        assertTrue(fajr.isBefore(sunrise))
        assertTrue(sunrise.isBefore(schedule.dhuhr))
        assertTrue(schedule.dhuhr.isBefore(asr))
        assertTrue(asr.isBefore(maghrib))
        assertTrue(maghrib.isBefore(isha))

        val zakatAbove = IslamicCalculations.calculateZakat(10000.0, 0.0, 0.0, 0.0, 0.0, 2000.0, 700.0)
        assertTrue(zakatAbove.isEligible)
        assertEquals(200.0, zakatAbove.zakatDue, 1e-6)

        val zakatBelow = IslamicCalculations.calculateZakat(500.0, 0.0, 0.0, 0.0, 0.0, 0.0, 700.0)
        assertFalse(zakatBelow.isEligible)
        assertEquals(0.0, zakatBelow.zakatDue, 1e-6)

        val hijri = IslamicCalculations.gregorianToHijri(LocalDate.of(2026, 3, 20))
        assertEquals(1447, hijri.year)
    }
}
