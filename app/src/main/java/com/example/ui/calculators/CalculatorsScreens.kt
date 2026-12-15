package com.example.ui.calculators

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.DateCalculatorEngine
import com.example.domain.ExpressionEvaluator
import com.example.domain.FinanceCalculatorEngine
import com.example.domain.HouseholdCalculatorEngine
import com.example.domain.UnitCategory
import com.example.domain.UnitConverterEngine
import com.example.ui.components.AppletScaffold
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemHeroCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.TonalSectionCard
import com.example.ui.theme.JetBrainsMono
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil

// ---------- 1. PERCENTAGE, DISCOUNT & PROFIT/LOSS ----------
@Composable
fun PercentageDiscountScreen(
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Percent, 1=Discount, 2=Profit & Loss

    AppletScaffold(
        title = "Percent, Discount & P&L",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Percentage", "Discount", "Profit / Loss"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }
            when (tab) {
                0 -> item {
                    var pct by remember { mutableStateOf("15") }
                    var base by remember { mutableStateOf("240") }
                    val p = pct.toDoubleOrNull() ?: 0.0
                    val b = base.toDoubleOrNull() ?: 0.0
                    val part = b * (p / 100.0)

                    var partA by remember { mutableStateOf("45") }
                    var wholeB by remember { mutableStateOf("180") }
                    val a = partA.toDoubleOrNull() ?: 0.0
                    val w = wholeB.toDoubleOrNull() ?: 0.0
                    val ratioPct = if (w != 0.0) (a / w) * 100.0 else 0.0

                    var oldVal by remember { mutableStateOf("100") }
                    var newVal by remember { mutableStateOf("125") }
                    val o = oldVal.toDoubleOrNull() ?: 0.0
                    val n = newVal.toDoubleOrNull() ?: 0.0
                    val changePct = if (o != 0.0) ((n - o) / o) * 100.0 else 0.0

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TonalSectionCard {
                            Text("What is X% of Y?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(pct, { pct = it }, "Percent (%)", Modifier.weight(1f))
                                NumField(base, { base = it }, "Of Value", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            ResultBanner("Result", ExpressionEvaluator.formatNumber(part))
                        }
                        TonalSectionCard {
                            Text("X is what % of Y?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(partA, { partA = it }, "Value X", Modifier.weight(1f))
                                NumField(wholeB, { wholeB = it }, "Total Y", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            ResultBanner("Percentage", "${String.format(Locale.US, "%.2f", ratioPct)}%")
                        }
                        TonalSectionCard {
                            Text("Percentage Change", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(oldVal, { oldVal = it }, "From", Modifier.weight(1f))
                                NumField(newVal, { newVal = it }, "To", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            ResultBanner(
                                if (changePct >= 0) "Increase" else "Decrease",
                                "${if (changePct >= 0) "+" else ""}${String.format(Locale.US, "%.2f", changePct)}%"
                            )
                        }
                    }
                }
                1 -> item {
                    var price by remember { mutableStateOf("120") }
                    var discount by remember { mutableStateOf("25") }
                    var tax by remember { mutableStateOf("8") }
                    val orig = price.toDoubleOrNull() ?: 0.0
                    val disc = (discount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                    val tx = (tax.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val saved = orig * (disc / 100.0)
                    val afterDisc = orig - saved
                    val taxAmt = afterDisc * (tx / 100.0)
                    val finalPrice = afterDisc + taxAmt

                    TonalSectionCard {
                        Text("Discount & Sale Price", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        NumField(price, { price = it }, "Original Price ($currencySymbol)", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(discount, { discount = it }, "Discount %", Modifier.weight(1f))
                            NumField(tax, { tax = it }, "Sales Tax %", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Final Price", "$currencySymbol${String.format(Locale.US, "%.2f", finalPrice)}")
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("You Save", "$currencySymbol${String.format(Locale.US, "%.2f", saved)}")
                        KeyValueRow("After Discount", "$currencySymbol${String.format(Locale.US, "%.2f", afterDisc)}")
                        KeyValueRow("Tax Added", "$currencySymbol${String.format(Locale.US, "%.2f", taxAmt)}")
                    }
                }
                else -> item {
                    var cost by remember { mutableStateOf("50") }
                    var selling by remember { mutableStateOf("75") }
                    val c = cost.toDoubleOrNull() ?: 0.0
                    val s = selling.toDoubleOrNull() ?: 0.0
                    val diff = s - c
                    val markup = if (c > 0) (diff / c) * 100.0 else 0.0
                    val margin = if (s > 0) (diff / s) * 100.0 else 0.0

                    TonalSectionCard {
                        Text("Profit & Loss", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(cost, { cost = it }, "Cost Price ($currencySymbol)", Modifier.weight(1f))
                            NumField(selling, { selling = it }, "Selling Price ($currencySymbol)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner(
                            if (diff >= 0) "Net Profit" else "Net Loss",
                            "$currencySymbol${String.format(Locale.US, "%.2f", kotlin.math.abs(diff))}"
                        )
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Markup (on Cost)", "${String.format(Locale.US, "%.2f", markup)}%")
                        KeyValueRow("Gross Margin (on Sale)", "${String.format(Locale.US, "%.2f", margin)}%")
                    }
                }
            }
        }
    }
}

// ---------- 2. TIP & BILL SPLIT ----------
@Composable
fun TipSplitScreen(
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var billText by remember { mutableStateOf("84.50") }
    var tipPercent by remember { mutableStateOf(15f) }
    var people by remember { mutableIntStateOf(2) }
    var roundUp by remember { mutableStateOf(false) }

    val bill = (billText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val tipAmt = bill * (tipPercent / 100.0)
    val rawTotal = bill + tipAmt
    val finalTotal = if (roundUp) ceil(rawTotal) else rawTotal
    val perPerson = finalTotal / people.coerceAtLeast(1)
    val tipPerPerson = (finalTotal - bill) / people.coerceAtLeast(1)

    AppletScaffold(
        title = "Tip & Bill Split",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                TonalSectionCard {
                    NumField(billText, { billText = it }, "Bill Amount ($currencySymbol)", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text("Tip: ${tipPercent.toInt()}%", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    val tipPresets = listOf(10, 15, 18, 20, 25)
                    OemSegmentedTabs(
                        options = tipPresets.map { "$it%" },
                        selectedIndex = tipPresets.indexOf(tipPercent.toInt()),
                        onSelect = { idx -> tipPercent = tipPresets[idx].toFloat() }
                    )
                    Slider(value = tipPercent, onValueChange = { tipPercent = it }, valueRange = 0f..40f)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Split between $people ${if (people == 1) "person" else "people"}", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { if (people > 1) people-- }) { Text("−") }
                            OutlinedButton(onClick = { if (people < 30) people++ }) { Text("+") }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Round up total", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = roundUp, onCheckedChange = { roundUp = it })
                    }
                }
            }
            item {
                OemHeroCard {
                    ResultBanner("Per Person", "$currencySymbol${String.format(Locale.US, "%.2f", perPerson)}")
                    Spacer(Modifier.height(12.dp))
                    KeyValueRow("Total Bill", "$currencySymbol${String.format(Locale.US, "%.2f", finalTotal)}")
                    KeyValueRow("Total Tip", "$currencySymbol${String.format(Locale.US, "%.2f", finalTotal - bill)}")
                    KeyValueRow("Tip / Person", "$currencySymbol${String.format(Locale.US, "%.2f", tipPerPerson)}")
                }
            }
        }
    }
}

// ---------- 3. AGE, DATE DIFF, WORKING DAYS & TIME DURATION ----------
@Composable
fun DateAgeScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0=Age, 1=Diff/Add, 2=Working Days, 3=Time Duration

    AppletScaffold(
        title = "Age, Date & Duration",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Age", "Date Diff / Add", "Working Days", "Time Duration"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }
            when (tab) {
                0 -> item {
                    var birthDate by remember { mutableStateOf(LocalDate.of(1998, 5, 15)) }
                    var asOfDate by remember { mutableStateOf(LocalDate.now()) }
                    val age = DateCalculatorEngine.calculateAge(birthDate, asOfDate)

                    TonalSectionCard {
                        Text("Date of Birth", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick = {
                            DatePickerDialog(context, { _, y, m, d ->
                                birthDate = LocalDate.of(y, m + 1, d)
                            }, birthDate.year, birthDate.monthValue - 1, birthDate.dayOfMonth).show()
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(birthDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("As Of Date", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick = {
                            DatePickerDialog(context, { _, y, m, d ->
                                asOfDate = LocalDate.of(y, m + 1, d)
                            }, asOfDate.year, asOfDate.monthValue - 1, asOfDate.dayOfMonth).show()
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(asOfDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")))
                        }
                        Spacer(Modifier.height(14.dp))
                        if (age == null) {
                            Text("Birth date must be on or before the target date.", color = MaterialTheme.colorScheme.error)
                        } else {
                            ResultBanner("Exact Age", "${age.years}y ${age.months}m ${age.days}d")
                            Spacer(Modifier.height(8.dp))
                            KeyValueRow("Total Days Lived", "${age.totalDays} days")
                            KeyValueRow("Total Weeks", "${age.totalWeeks} weeks")
                            KeyValueRow("Next Birthday In", "${age.daysUntilNextBirthday} days")
                        }
                    }
                }
                1 -> item {
                    var start by remember { mutableStateOf(LocalDate.now()) }
                    var end by remember { mutableStateOf(LocalDate.now().plusDays(45)) }
                    var offsetDays by remember { mutableStateOf("30") }
                    var offsetModeAdd by remember { mutableStateOf(true) }

                    val daysDiff = kotlin.math.abs(ChronoUnit.DAYS.between(start, end))
                    val offsetVal = offsetDays.toLongOrNull()?.takeIf { it >= 0 }
                    val shifted = offsetVal?.let { days ->
                        runCatching { if (offsetModeAdd) start.plusDays(days) else start.minusDays(days) }.getOrNull()
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TonalSectionCard {
                            Text("Difference Between Two Dates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    DatePickerDialog(context, { _, y, m, d -> start = LocalDate.of(y, m + 1, d) }, start.year, start.monthValue - 1, start.dayOfMonth).show()
                                }, modifier = Modifier.weight(1f)) { Text(start.toString()) }
                                OutlinedButton(onClick = {
                                    DatePickerDialog(context, { _, y, m, d -> end = LocalDate.of(y, m + 1, d) }, end.year, end.monthValue - 1, end.dayOfMonth).show()
                                }, modifier = Modifier.weight(1f)) { Text(end.toString()) }
                            }
                            Spacer(Modifier.height(10.dp))
                            ResultBanner("Difference", "$daysDiff days (${daysDiff / 7} wks ${daysDiff % 7} d)")
                        }
                        TonalSectionCard {
                            Text("Add / Subtract Days from Start Date", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            OemSegmentedTabs(
                                options = listOf("+ Add Days", "− Subtract Days"),
                                selectedIndex = if (offsetModeAdd) 0 else 1,
                                onSelect = { offsetModeAdd = it == 0 }
                            )
                            Spacer(Modifier.height(8.dp))
                            NumField(offsetDays, { offsetDays = it }, "Days", Modifier.fillMaxWidth())
                            Spacer(Modifier.height(10.dp))
                            ResultBanner("Result Date", shifted?.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")) ?: "Enter a valid day count")
                        }
                    }
                }
                2 -> item {
                    var start by remember { mutableStateOf(LocalDate.now()) }
                    var end by remember { mutableStateOf(LocalDate.now().plusDays(30)) }
                    var holidays by remember { mutableStateOf("0") }
                    var friSatWeekend by remember { mutableStateOf(false) }

                    val weekend = if (friSatWeekend) setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY) else setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
                    val workDays = DateCalculatorEngine.workingDaysBetween(start, end, weekend, holidays.toIntOrNull() ?: 0)
                    val calDays = kotlin.math.abs(ChronoUnit.DAYS.between(start, end)) + 1

                    TonalSectionCard {
                        Text("Working Days Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                DatePickerDialog(context, { _, y, m, d -> start = LocalDate.of(y, m + 1, d) }, start.year, start.monthValue - 1, start.dayOfMonth).show()
                            }, modifier = Modifier.weight(1f)) { Text(start.toString()) }
                            OutlinedButton(onClick = {
                                DatePickerDialog(context, { _, y, m, d -> end = LocalDate.of(y, m + 1, d) }, end.year, end.monthValue - 1, end.dayOfMonth).show()
                            }, modifier = Modifier.weight(1f)) { Text(end.toString()) }
                        }
                        Spacer(Modifier.height(8.dp))
                        NumField(holidays, { holidays = it }, "Public Holidays in Range", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Weekend is Fri–Sat (instead of Sat–Sun)", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = friSatWeekend, onCheckedChange = { friSatWeekend = it })
                        }
                        Spacer(Modifier.height(10.dp))
                        ResultBanner("Working Days", "$workDays days")
                        Spacer(Modifier.height(6.dp))
                        KeyValueRow("Inclusive Calendar Days", "$calDays days")
                    }
                }
                else -> item {
                    var startH by remember { mutableStateOf("09") }
                    var startM by remember { mutableStateOf("30") }
                    var endH by remember { mutableStateOf("17") }
                    var endM by remember { mutableStateOf("45") }
                    val sTotal = (startH.toIntOrNull() ?: 0).coerceIn(0, 23) * 60 + (startM.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val eTotal = (endH.toIntOrNull() ?: 0).coerceIn(0, 23) * 60 + (endM.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val diffMin = if (eTotal >= sTotal) eTotal - sTotal else (1440 - sTotal) + eTotal

                    TonalSectionCard {
                        Text("Time Duration (24h)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Text("Start Time", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(startH, { startH = it }, "Hour (0-23)", Modifier.weight(1f))
                            NumField(startM, { startM = it }, "Min (0-59)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("End Time", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(endH, { endH = it }, "Hour (0-23)", Modifier.weight(1f))
                            NumField(endM, { endM = it }, "Min (0-59)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        ResultBanner("Duration", "${diffMin / 60}h ${diffMin % 60}m")
                        Spacer(Modifier.height(6.dp))
                        KeyValueRow("Total Minutes", "$diffMin min")
                        KeyValueRow("Decimal Hours", String.format(Locale.US, "%.2f hrs", diffMin / 60.0))
                    }
                }
            }
        }
    }
}

// ---------- 4. LOAN EMI & INTEREST ----------
@Composable
fun LoanInterestScreen(
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=EMI, 1=Interest

    AppletScaffold(
        title = "Loan EMI & Interest",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Loan & EMI", "Simple & Compound"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }
            if (tab == 0) {
                item {
                    var principalText by remember { mutableStateOf("25000") }
                    var rateText by remember { mutableStateOf("7.5") }
                    var tenureText by remember { mutableStateOf("36") }
                    var isYears by remember { mutableStateOf(false) }

                    val principal = (principalText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val rate = (rateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val months = ((tenureText.toIntOrNull() ?: 0) * if (isYears) 12 else 1).coerceAtLeast(1)
                    val res = FinanceCalculatorEngine.calculateLoanEmi(principal, rate, months)

                    val primaryColor = MaterialTheme.colorScheme.primary
                    val tertiaryColor = MaterialTheme.colorScheme.tertiary

                    TonalSectionCard {
                        NumField(principalText, { principalText = it }, "Loan Principal ($currencySymbol)", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NumField(rateText, { rateText = it }, "Annual Rate (%)", Modifier.weight(1f))
                            NumField(tenureText, { tenureText = it }, if (isYears) "Years" else "Months", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        OemSegmentedTabs(
                            options = listOf("Months", "Years"),
                            selectedIndex = if (isYears) 1 else 0,
                            onSelect = { isYears = it == 1 }
                        )
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Monthly EMI", "$currencySymbol${String.format(Locale.US, "%,.2f", res.monthlyEmi)}")
                        Spacer(Modifier.height(10.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            drawRoundRect(color = tertiaryColor, size = size, cornerRadius = CornerRadius(20f, 20f))
                            drawRoundRect(
                                color = primaryColor,
                                size = Size(size.width * res.principalRatio, size.height),
                                cornerRadius = CornerRadius(20f, 20f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Principal", "$currencySymbol${String.format(Locale.US, "%,.2f", principal)}")
                        KeyValueRow("Total Interest", "$currencySymbol${String.format(Locale.US, "%,.2f", res.totalInterest)}")
                        KeyValueRow("Total Payable", "$currencySymbol${String.format(Locale.US, "%,.2f", res.totalPayment)}")
                    }
                }
            } else {
                item {
                    var pText by remember { mutableStateOf("10000") }
                    var rText by remember { mutableStateOf("6.0") }
                    var yText by remember { mutableStateOf("5") }
                    var isCompound by remember { mutableStateOf(true) }
                    var freq by remember { mutableIntStateOf(12) }

                    val p = (pText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val r = (rText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val y = (yText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val res = if (isCompound) {
                        FinanceCalculatorEngine.calculateCompoundInterest(p, r, y, freq)
                    } else {
                        FinanceCalculatorEngine.calculateSimpleInterest(p, r, y)
                    }

                    TonalSectionCard {
                        OemSegmentedTabs(
                            options = listOf("Compound", "Simple"),
                            selectedIndex = if (isCompound) 0 else 1,
                            onSelect = { isCompound = it == 0 }
                        )
                        Spacer(Modifier.height(10.dp))
                        NumField(pText, { pText = it }, "Principal ($currencySymbol)", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(rText, { rText = it }, "Annual Rate (%)", Modifier.weight(1f))
                            NumField(yText, { yText = it }, "Years", Modifier.weight(1f))
                        }
                        if (isCompound) {
                            Spacer(Modifier.height(10.dp))
                            val freqs = listOf(1 to "Yearly", 4 to "Quarterly", 12 to "Monthly", 365 to "Daily")
                            OemSegmentedTabs(
                                options = freqs.map { it.second },
                                selectedIndex = freqs.indexOfFirst { it.first == freq }.coerceAtLeast(0),
                                onSelect = { freq = freqs[it].first }
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Maturity Value", "$currencySymbol${String.format(Locale.US, "%,.2f", res.finalAmount)}")
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Principal", "$currencySymbol${String.format(Locale.US, "%,.2f", res.principal)}")
                        KeyValueRow("Interest Earned", "$currencySymbol${String.format(Locale.US, "%,.2f", res.interestEarned)}")
                    }
                }
            }
        }
    }
}

// ---------- 5. UNIT & COOKING CONVERTER ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialCategory: UnitCategory = UnitCategory.LENGTH,
    onBack: () -> Unit
) {
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    val units = remember(category) { UnitConverterEngine.unitsByCategory[category].orEmpty() }
    var fromId by remember(category) { mutableStateOf(units.firstOrNull()?.id ?: "") }
    var toId by remember(category) { mutableStateOf(units.getOrNull(1)?.id ?: units.firstOrNull()?.id ?: "") }
    var inputText by remember { mutableStateOf("1") }
    var selectedIngredientIdx by remember { mutableIntStateOf(1) } // Flour default

    val inputVal = inputText.toDoubleOrNull() ?: 0.0
    val converted = remember(category, inputVal, fromId, toId) {
        UnitConverterEngine.convert(category, inputVal, fromId, toId)
    }

    AppletScaffold(
        title = "Unit & Cooking Converter",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = UnitCategory.entries.map { it.label },
                    selectedIndex = UnitCategory.entries.indexOf(category),
                    onSelect = { category = UnitCategory.entries[it] }
                )
            }
            item {
                TonalSectionCard {
                    NumField(inputText, { inputText = it }, "Input Value", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    UnitPickerRow("From", units.map { it.id to "${it.name} (${it.symbol})" }, fromId) { fromId = it }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            IconButton(onClick = { val tmp = fromId; fromId = toId; toId = tmp }) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = "Swap units", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    UnitPickerRow("To", units.map { it.id to "${it.name} (${it.symbol})" }, toId) { toId = it }
                    Spacer(Modifier.height(14.dp))
                    val toSym = units.firstOrNull { it.id == toId }?.symbol ?: ""
                    ResultBanner("Converted", "${ExpressionEvaluator.formatNumber(converted)} $toSym")
                }
            }

            if (category == UnitCategory.COOKING) {
                item {
                    val ml = UnitConverterEngine.convert(UnitCategory.COOKING, inputVal, fromId, "ml")
                    val (ingName, density) = UnitConverterEngine.cookingIngredients[selectedIngredientIdx]
                    val grams = UnitConverterEngine.cookingMlToGrams(ml, density)
                    TonalSectionCard {
                        Text("Volume to Weight by Ingredient", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        OemSegmentedTabs(
                            options = UnitConverterEngine.cookingIngredients.map { it.first },
                            selectedIndex = selectedIngredientIdx,
                            onSelect = { selectedIngredientIdx = it }
                        )
                        Spacer(Modifier.height(12.dp))
                        ResultBanner("Approx. Weight ($ingName)", "${String.format(Locale.US, "%.1f", grams)} g")
                    }
                }
            }

            item {
                OemGroupedCard {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text("Quick Reference Table", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    units.forEachIndexed { idx, u ->
                        val v = UnitConverterEngine.convert(category, inputVal, fromId, u.id)
                        Box(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                            KeyValueRow(u.name, "${ExpressionEvaluator.formatNumber(v)} ${u.symbol}")
                        }
                        if (idx < units.lastIndex) OemGroupDivider()
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

// ---------- 6. FUEL MILEAGE & ELECTRICITY COST ----------
@Composable
fun FuelElectricityScreen(
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Fuel, 1=Electricity

    AppletScaffold(
        title = "Fuel & Electricity Cost",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Fuel Mileage", "Electricity & Appliance"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }
            if (tab == 0) {
                item {
                    var distKm by remember { mutableStateOf("420") }
                    var fuelLiters by remember { mutableStateOf("32") }
                    var pricePerL by remember { mutableStateOf("1.35") }
                    val d = (distKm.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val f = (fuelLiters.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val p = (pricePerL.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

                    val kmPerL = if (f > 0) d / f else 0.0
                    val lPer100Km = if (d > 0) (f / d) * 100.0 else 0.0
                    val mpgUs = kmPerL * 2.3521458
                    val tripCost = f * p
                    val costPerKm = if (d > 0) tripCost / d else 0.0

                    TonalSectionCard {
                        NumField(distKm, { distKm = it }, "Distance Driven (km)", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(fuelLiters, { fuelLiters = it }, "Fuel Used (L)", Modifier.weight(1f))
                            NumField(pricePerL, { pricePerL = it }, "Price / L ($currencySymbol)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Efficiency", "${String.format(Locale.US, "%.2f", kmPerL)} km/L")
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Liters / 100 km", String.format(Locale.US, "%.2f L/100km", lPer100Km))
                        KeyValueRow("US MPG", String.format(Locale.US, "%.1f mpg", mpgUs))
                        KeyValueRow("Total Fuel Cost", "$currencySymbol${String.format(Locale.US, "%.2f", tripCost)}")
                        KeyValueRow("Cost per km", "$currencySymbol${String.format(Locale.US, "%.3f", costPerKm)}")
                    }
                }
            } else {
                item {
                    var watts by remember { mutableStateOf("1500") }
                    var hours by remember { mutableStateOf("4") }
                    var days by remember { mutableStateOf("30") }
                    var rate by remember { mutableStateOf("0.15") }

                    val w = (watts.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val h = (hours.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 24.0)
                    val d = (days.toIntOrNull() ?: 30).coerceIn(1, 365)
                    val r = (rate.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)

                    val (kwhPeriod, costPeriod) = HouseholdCalculatorEngine.electricityMonthlyCost(w, h, d, r)
                    val (kwhDaily, costDaily) = HouseholdCalculatorEngine.electricityMonthlyCost(w, h, 1, r)
                    val (kwhYear, costYear) = HouseholdCalculatorEngine.electricityMonthlyCost(w, h, 365, r)

                    TonalSectionCard {
                        Text("Appliance / Electricity Estimator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        val presets = listOf("LED 12W" to "12", "Fan 60W" to "60", "Fridge 150W" to "150", "AC 1500W" to "1500", "Heater 2000W" to "2000")
                        OemSegmentedTabs(
                            options = presets.map { it.first },
                            selectedIndex = presets.indexOfFirst { it.second == watts },
                            onSelect = { watts = presets[it].second }
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(watts, { watts = it }, "Power (Watts)", Modifier.weight(1f))
                            NumField(hours, { hours = it }, "Hours / Day", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(days, { days = it }, "Billing Days", Modifier.weight(1f))
                            NumField(rate, { rate = it }, "Rate / kWh ($currencySymbol)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("$d-Day Cost", "$currencySymbol${String.format(Locale.US, "%.2f", costPeriod)}")
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("$d-Day Energy", "${String.format(Locale.US, "%.2f", kwhPeriod)} kWh")
                        KeyValueRow("Daily", "${String.format(Locale.US, "%.2f", kwhDaily)} kWh • $currencySymbol${String.format(Locale.US, "%.2f", costDaily)}")
                        KeyValueRow("Yearly Est.", "${String.format(Locale.US, "%.0f", kwhYear)} kWh • $currencySymbol${String.format(Locale.US, "%.2f", costYear)}")
                    }
                }
            }
        }
    }
}

// ---------- SHARED CALC UI HELPERS ----------
@Composable
fun NumField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            // Numeric parsers consume ASCII decimals; normalize common localized keyboard input.
            val normalized = next.map { c ->
                when (c) {
                    ',', '٫' -> '.'
                    '−' -> '-'
                    else -> Character.digit(c, 10).takeIf { it >= 0 }?.digitToChar() ?: c
                }
            }.joinToString("")
            if (normalized.length <= 32 && normalized.matches(Regex("^-?[0-9]*\\.?[0-9]*$"))) {
                onValueChange(normalized)
            }
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
fun ResultBanner(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitPickerRow(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedId }?.second ?: ""
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = { onSelect(id); expanded = false }
                )
            }
        }
    }
}
