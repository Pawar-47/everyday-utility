package com.example.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

// ---------- UNIT CONVERTER ----------
enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    WEIGHT("Weight"),
    TEMPERATURE("Temperature"),
    AREA("Area"),
    VOLUME("Volume"),
    SPEED("Speed"),
    TIME("Time"),
    STORAGE("Storage"),
    COOKING("Cooking")
}

data class UnitDef(
    val id: String,
    val name: String,
    val symbol: String,
    val factorToBase: Double // ignored for temperature
)

object UnitConverterEngine {

    val unitsByCategory: Map<UnitCategory, List<UnitDef>> = mapOf(
        UnitCategory.LENGTH to listOf(
            UnitDef("m", "Meter", "m", 1.0),
            UnitDef("km", "Kilometer", "km", 1000.0),
            UnitDef("cm", "Centimeter", "cm", 0.01),
            UnitDef("mm", "Millimeter", "mm", 0.001),
            UnitDef("mi", "Mile", "mi", 1609.344),
            UnitDef("yd", "Yard", "yd", 0.9144),
            UnitDef("ft", "Foot", "ft", 0.3048),
            UnitDef("in", "Inch", "in", 0.0254),
            UnitDef("nmi", "Nautical Mile", "nmi", 1852.0)
        ),
        UnitCategory.WEIGHT to listOf(
            UnitDef("kg", "Kilogram", "kg", 1.0),
            UnitDef("g", "Gram", "g", 0.001),
            UnitDef("mg", "Milligram", "mg", 1e-6),
            UnitDef("lb", "Pound", "lb", 0.45359237),
            UnitDef("oz", "Ounce", "oz", 0.028349523125),
            UnitDef("t", "Metric Ton", "t", 1000.0),
            UnitDef("st", "Stone", "st", 6.35029318)
        ),
        UnitCategory.TEMPERATURE to listOf(
            UnitDef("c", "Celsius", "°C", 1.0),
            UnitDef("f", "Fahrenheit", "°F", 1.0),
            UnitDef("k", "Kelvin", "K", 1.0)
        ),
        UnitCategory.AREA to listOf(
            UnitDef("sqm", "Square Meter", "m²", 1.0),
            UnitDef("sqkm", "Square Kilometer", "km²", 1_000_000.0),
            UnitDef("sqft", "Square Foot", "ft²", 0.09290304),
            UnitDef("sqyd", "Square Yard", "yd²", 0.83612736),
            UnitDef("sqin", "Square Inch", "in²", 0.00064516),
            UnitDef("ha", "Hectare", "ha", 10_000.0),
            UnitDef("acre", "Acre", "ac", 4046.8564224),
            UnitDef("marla", "Marla (272.25 ft²)", "marla", 25.29285264),
            UnitDef("kanal", "Kanal (20 Marla)", "kanal", 505.8570528)
        ),
        UnitCategory.VOLUME to listOf(
            UnitDef("l", "Liter", "L", 1.0),
            UnitDef("ml", "Milliliter", "mL", 0.001),
            UnitDef("m3", "Cubic Meter", "m³", 1000.0),
            UnitDef("gal", "US Gallon", "gal", 3.785411784),
            UnitDef("qt", "US Quart", "qt", 0.946352946),
            UnitDef("pt", "US Pint", "pt", 0.473176473),
            UnitDef("floz", "US Fluid Ounce", "fl oz", 0.0295735295625),
            UnitDef("cup", "US Cup", "cup", 0.2365882365)
        ),
        UnitCategory.SPEED to listOf(
            UnitDef("kmh", "Kilometers / hour", "km/h", 1.0 / 3.6),
            UnitDef("ms", "Meters / second", "m/s", 1.0),
            UnitDef("mph", "Miles / hour", "mph", 0.44704),
            UnitDef("kn", "Knot", "kn", 0.5144444444),
            UnitDef("fts", "Feet / second", "ft/s", 0.3048)
        ),
        UnitCategory.TIME to listOf(
            UnitDef("s", "Second", "s", 1.0),
            UnitDef("ms", "Millisecond", "ms", 0.001),
            UnitDef("min", "Minute", "min", 60.0),
            UnitDef("hr", "Hour", "hr", 3600.0),
            UnitDef("day", "Day", "d", 86400.0),
            UnitDef("wk", "Week", "wk", 604800.0),
            UnitDef("yr", "Year (365d)", "yr", 31536000.0)
        ),
        UnitCategory.STORAGE to listOf(
            UnitDef("b", "Byte", "B", 1.0),
            UnitDef("kb", "Kilobyte (SI 10³)", "KB", 1_000.0),
            UnitDef("kib", "Kibibyte (2¹⁰)", "KiB", 1_024.0),
            UnitDef("mb", "Megabyte (SI 10⁶)", "MB", 1_000_000.0),
            UnitDef("mib", "Mebibyte (2²⁰)", "MiB", 1_048_576.0),
            UnitDef("gb", "Gigabyte (SI 10⁹)", "GB", 1_000_000_000.0),
            UnitDef("gib", "Gibibyte (2³⁰)", "GiB", 1_073_741_824.0),
            UnitDef("tb", "Terabyte (SI 10¹²)", "TB", 1_000_000_000_000.0),
            UnitDef("tib", "Tebibyte (2⁴⁰)", "TiB", 1_099_511_627_776.0)
        ),
        UnitCategory.COOKING to listOf(
            UnitDef("cup_us", "US Cup", "cup", 236.5882365),
            UnitDef("cup_met", "Metric Cup (250 mL)", "m-cup", 250.0),
            UnitDef("tbsp", "Tablespoon (US)", "tbsp", 14.7867648),
            UnitDef("tsp", "Teaspoon (US)", "tsp", 4.92892159),
            UnitDef("ml", "Milliliter", "mL", 1.0),
            UnitDef("floz", "Fluid Ounce", "fl oz", 29.5735296),
            UnitDef("pt", "Pint (US)", "pt", 473.176473)
        )
    )

    fun convert(category: UnitCategory, value: Double, fromId: String, toId: String): Double {
        if (fromId == toId) return value
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (fromId) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            return when (toId) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        }
        val list = unitsByCategory[category].orEmpty()
        val from = list.firstOrNull { it.id == fromId } ?: return value
        val to = list.firstOrNull { it.id == toId } ?: return value
        return value * from.factorToBase / to.factorToBase
    }

    // Cooking volume <-> grams by ingredient density (grams per mL)
    val cookingIngredients: List<Pair<String, Double>> = listOf(
        "Water / Milk" to 1.00,
        "All-Purpose Flour" to 0.53,
        "Granulated Sugar" to 0.85,
        "Brown Sugar (packed)" to 0.93,
        "Butter" to 0.96,
        "Cooking Oil" to 0.92,
        "Honey / Syrup" to 1.42,
        "Rolled Oats" to 0.38,
        "Rice (uncooked)" to 0.85,
        "Cocoa Powder" to 0.42
    )

    fun cookingMlToGrams(ml: Double, densityGPerMl: Double): Double = ml * densityGPerMl
}

// ---------- DATE & TIME CALCULATORS ----------
data class AgeBreakdown(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val daysUntilNextBirthday: Long
)

object DateCalculatorEngine {
    fun calculateAge(birthDate: LocalDate, asOfDate: LocalDate = LocalDate.now()): AgeBreakdown? {
        if (birthDate.isAfter(asOfDate)) return null
        val period = Period.between(birthDate, asOfDate)
        val totalDays = ChronoUnit.DAYS.between(birthDate, asOfDate)
        fun birthdayInYear(year: Int): LocalDate {
            val monthLength = java.time.YearMonth.of(year, birthDate.monthValue).lengthOfMonth()
            return LocalDate.of(year, birthDate.monthValue, minOf(birthDate.dayOfMonth, monthLength))
        }
        var nextBday = birthdayInYear(asOfDate.year)
        if (nextBday.isBefore(asOfDate)) {
            nextBday = birthdayInYear(asOfDate.year + 1)
        }
        val daysUntil = ChronoUnit.DAYS.between(asOfDate, nextBday)
        return AgeBreakdown(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            daysUntilNextBirthday = daysUntil
        )
    }

    fun workingDaysBetween(
        start: LocalDate,
        end: LocalDate,
        weekendDays: Set<DayOfWeek> = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
        holidaysCount: Int = 0
    ): Long {
        val (from, to) = if (start.isAfter(end)) end to start else start to end
        val days = ChronoUnit.DAYS.between(from, to) + 1
        var count = days / 7 * (7 - weekendDays.size)
        repeat((days % 7).toInt()) { offset ->
            if (from.dayOfWeek.plus(offset.toLong()) !in weekendDays) count++
        }
        return (count - holidaysCount.coerceAtLeast(0)).coerceAtLeast(0L)
    }
}

// ---------- FINANCIAL CALCULATORS ----------
data class LoanResult(
    val monthlyEmi: Double,
    val totalPayment: Double,
    val totalInterest: Double,
    val principalRatio: Float
)

data class InterestResult(
    val principal: Double,
    val interestEarned: Double,
    val finalAmount: Double
)

object FinanceCalculatorEngine {
    fun calculateLoanEmi(principal: Double, annualRatePercent: Double, tenureMonths: Int): LoanResult {
        if (principal <= 0 || tenureMonths <= 0) {
            return LoanResult(0.0, 0.0, 0.0, 1f)
        }
        val monthlyRate = annualRatePercent / 12.0 / 100.0
        val emi = if (monthlyRate <= 0.0) {
            principal / tenureMonths
        } else {
            val denominator = -Math.expm1(-tenureMonths * Math.log1p(monthlyRate))
            principal * (monthlyRate / denominator)
        }
        val totalPayment = emi * tenureMonths
        val totalInterest = (totalPayment - principal).coerceAtLeast(0.0)
        val ratio = if (totalPayment > 0) (principal / totalPayment).toFloat().coerceIn(0f, 1f) else 1f
        return LoanResult(emi, totalPayment, totalInterest, ratio)
    }

    fun calculateSimpleInterest(principal: Double, annualRatePercent: Double, years: Double): InterestResult {
        val interest = principal * (annualRatePercent / 100.0) * years
        return InterestResult(principal, interest, principal + interest)
    }

    fun calculateCompoundInterest(
        principal: Double,
        annualRatePercent: Double,
        years: Double,
        compoundsPerYear: Int
    ): InterestResult {
        val n = compoundsPerYear.coerceAtLeast(1)
        val r = annualRatePercent / 100.0
        val amount = principal * (1.0 + r / n).pow(n * years)
        return InterestResult(principal, amount - principal, amount)
    }
}

// ---------- HOUSEHOLD CALCULATORS ----------
object HouseholdCalculatorEngine {
    fun paintLitersNeeded(
        wallAreaSqM: Double,
        deductionsSqM: Double,
        coats: Int,
        coverageSqMPerLiter: Double
    ): Double {
        val netArea = (wallAreaSqM - deductionsSqM).coerceAtLeast(0.0)
        if (coverageSqMPerLiter <= 0.0 || coats <= 0) return 0.0
        return (netArea * coats) / coverageSqMPerLiter
    }

    fun tilesNeeded(
        surfaceWidthM: Double,
        surfaceLengthM: Double,
        tileWidthCm: Double,
        tileLengthCm: Double,
        groutMm: Double,
        wastagePercent: Double
    ): Int {
        if (surfaceWidthM <= 0 || surfaceLengthM <= 0 || tileWidthCm <= 0 || tileLengthCm <= 0) return 0
        val areaSqM = surfaceWidthM * surfaceLengthM
        val gapMm = groutMm.coerceAtLeast(0.0)
        val effectiveTileW = (tileWidthCm + gapMm / 10.0) / 100.0
        val effectiveTileL = (tileLengthCm + gapMm / 10.0) / 100.0
        val tileArea = effectiveTileW * effectiveTileL
        val raw = areaSqM / tileArea
        return ceil(raw * (1.0 + wastagePercent.coerceAtLeast(0.0) / 100.0)).toInt()
    }

    fun rectangularTankLiters(lengthM: Double, widthM: Double, heightM: Double): Double =
        (lengthM.coerceAtLeast(0.0) * widthM.coerceAtLeast(0.0) * heightM.coerceAtLeast(0.0) * 1000.0)

    fun cylindricalTankLiters(diameterM: Double, heightM: Double): Double {
        val r = diameterM.coerceAtLeast(0.0) / 2.0
        return PI * r * r * heightM.coerceAtLeast(0.0) * 1000.0
    }

    fun electricityMonthlyCost(watts: Double, hoursPerDay: Double, days: Int, ratePerKwh: Double): Pair<Double, Double> {
        val kwh = (watts / 1000.0) * hoursPerDay * days
        return kwh to (kwh * ratePerKwh)
    }

    fun formatCookingFraction(amount: Double): String {
        if (amount <= 0) return "0"
        val whole = amount.toInt()
        val frac = amount - whole
        val fractions = listOf(
            0.0 to "",
            0.125 to "⅛",
            0.25 to "¼",
            0.333 to "⅓",
            0.375 to "⅜",
            0.5 to "½",
            0.625 to "⅝",
            0.667 to "⅔",
            0.75 to "¾",
            0.875 to "⅞",
            1.0 to ""
        )
        val closest = fractions.minByOrNull { kotlin.math.abs(it.first - frac) }!!
        if (closest.first == 1.0) return (whole + 1).toString()
        if (closest.second.isNotEmpty() && kotlin.math.abs(closest.first - frac) < 0.04) {
            return if (whole > 0) "$whole ${closest.second}" else closest.second
        }
        return ((amount * 100.0).roundToInt() / 100.0).let {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
        }
    }
}
