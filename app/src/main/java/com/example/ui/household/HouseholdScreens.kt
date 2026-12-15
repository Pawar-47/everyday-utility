package com.example.ui.household

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.HouseholdCalculatorEngine
import com.example.ui.calculators.KeyValueRow
import com.example.ui.calculators.NumField
import com.example.ui.calculators.ResultBanner
import com.example.ui.components.AppletScaffold
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.TonalSectionCard
import com.example.ui.theme.JetBrainsMono
import java.util.Locale
import kotlin.math.ceil

@Composable
fun HomeMeasureCalcScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Room, 1=Paint, 2=Tile, 3=Water Tank

    AppletScaffold(
        title = "Room, Paint, Tile & Tank",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Room Area", "Paint Qty", "Tile Qty", "Water Tank"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }
            when (tab) {
                0 -> item {
                    var roomName by remember { mutableStateOf("Living Room") }
                    var lenM by remember { mutableStateOf("5.0") }
                    var widM by remember { mutableStateOf("4.2") }
                    val rooms = remember { mutableStateListOf(Triple("Living Room", 5.0, 4.2)) }

                    val curArea = (lenM.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * (widM.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val totalSqM = rooms.sumOf { it.second * it.third }
                    val totalSqFt = totalSqM * 10.7639104

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TonalSectionCard {
                            Text("Room Dimensions (meters)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = roomName, onValueChange = { roomName = it }, label = { Text("Room Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(lenM, { lenM = it }, "Length (m)", Modifier.weight(1f))
                                NumField(widM, { widM = it }, "Width (m)", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Area: ${String.format(Locale.US, "%.2f", curArea)} m² (${String.format(Locale.US, "%.1f", curArea * 10.7639)} ft²)", style = MaterialTheme.typography.bodyMedium)
                                Button(onClick = {
                                    val l = lenM.toDoubleOrNull() ?: 0.0
                                    val w = widM.toDoubleOrNull() ?: 0.0
                                    if (l > 0 && w > 0) rooms.add(Triple(roomName.ifBlank { "Room ${rooms.size + 1}" }, l, w))
                                }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Text("Add")
                                }
                            }
                        }
                        TonalSectionCard {
                            ResultBanner("Total Area", "${String.format(Locale.US, "%.2f", totalSqM)} m²")
                            Spacer(Modifier.height(6.dp))
                            KeyValueRow("In Square Feet", "${String.format(Locale.US, "%.1f", totalSqFt)} ft²")
                            rooms.forEachIndexed { idx, (name, l, w) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("$name (${l}m × ${w}m)", style = MaterialTheme.typography.bodySmall)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${String.format(Locale.US, "%.2f", l * w)} m²", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono))
                                        IconButton(onClick = { rooms.removeAt(idx) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove room")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> item {
                    var wallW by remember { mutableStateOf("12") }
                    var wallH by remember { mutableStateOf("2.8") }
                    var doorsWinSqM by remember { mutableStateOf("3.5") }
                    var coats by remember { mutableStateOf("2") }
                    var coverage by remember { mutableStateOf("10") }

                    val gross = (wallW.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * (wallH.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val liters = HouseholdCalculatorEngine.paintLitersNeeded(
                        wallAreaSqM = gross,
                        deductionsSqM = doorsWinSqM.toDoubleOrNull() ?: 0.0,
                        coats = coats.toIntOrNull() ?: 2,
                        coverageSqMPerLiter = coverage.toDoubleOrNull() ?: 10.0
                    )
                    val gallons = liters / 3.785411784

                    TonalSectionCard {
                        Text("Paint Quantity Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(wallW, { wallW = it }, "Total Wall Width (m)", Modifier.weight(1f))
                            NumField(wallH, { wallH = it }, "Wall Height (m)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(doorsWinSqM, { doorsWinSqM = it }, "Doors/Windows (m²)", Modifier.weight(1f))
                            NumField(coats, { coats = it }, "Coats", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        NumField(coverage, { coverage = it }, "Coverage (m² per Liter)", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Paint Needed", "${String.format(Locale.US, "%.1f", liters)} L")
                        Spacer(Modifier.height(6.dp))
                        KeyValueRow("In US Gallons", "${String.format(Locale.US, "%.2f", gallons)} gal")
                        KeyValueRow("4-Liter Cans", "${ceil(liters / 4.0).toInt()} cans")
                    }
                }
                2 -> item {
                    var floorW by remember { mutableStateOf("4.0") }
                    var floorL by remember { mutableStateOf("5.0") }
                    var tileW by remember { mutableStateOf("60") }
                    var tileL by remember { mutableStateOf("60") }
                    var groutMm by remember { mutableStateOf("3") }
                    var wastePct by remember { mutableStateOf("10") }
                    var perBox by remember { mutableStateOf("4") }

                    val fw = floorW.toDoubleOrNull() ?: 0.0
                    val fl = floorL.toDoubleOrNull() ?: 0.0
                    val count = HouseholdCalculatorEngine.tilesNeeded(
                        fw, fl,
                        tileW.toDoubleOrNull() ?: 60.0,
                        tileL.toDoubleOrNull() ?: 60.0,
                        groutMm.toDoubleOrNull() ?: 0.0,
                        wastePct.toDoubleOrNull() ?: 10.0
                    )
                    val boxSize = (perBox.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val boxes = ceil(count.toDouble() / boxSize).toInt()

                    TonalSectionCard {
                        Text("Tile Quantity Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(floorW, { floorW = it }, "Surface Width (m)", Modifier.weight(1f))
                            NumField(floorL, { floorL = it }, "Surface Length (m)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(tileW, { tileW = it }, "Tile Width (cm)", Modifier.weight(1f))
                            NumField(tileL, { tileL = it }, "Tile Length (cm)", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(groutMm, { groutMm = it }, "Grout Gap (mm)", Modifier.weight(1f))
                            NumField(wastePct, { wastePct = it }, "Wastage %", Modifier.weight(1f))
                            NumField(perBox, { perBox = it }, "Tiles / Box", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Tiles Required", "$count tiles")
                        Spacer(Modifier.height(6.dp))
                        KeyValueRow("Surface Area", "${String.format(Locale.US, "%.2f", fw * fl)} m²")
                        KeyValueRow("Boxes Needed", "$boxes boxes")
                    }
                }
                else -> item {
                    var isCylindrical by remember { mutableStateOf(false) }
                    var lenM by remember { mutableStateOf("2.0") }
                    var widM by remember { mutableStateOf("1.5") }
                    var diaM by remember { mutableStateOf("1.4") }
                    var heightM by remember { mutableStateOf("1.5") }
                    var waterDepthM by remember { mutableStateOf("1.2") }

                    val h = (heightM.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val d = (waterDepthM.toDoubleOrNull() ?: 0.0).coerceIn(0.0, h)
                    val totalLiters = if (isCylindrical) {
                        HouseholdCalculatorEngine.cylindricalTankLiters(diaM.toDoubleOrNull() ?: 0.0, h)
                    } else {
                        HouseholdCalculatorEngine.rectangularTankLiters(lenM.toDoubleOrNull() ?: 0.0, widM.toDoubleOrNull() ?: 0.0, h)
                    }
                    val fillRatio = if (h > 0) d / h else 0.0
                    val currentLiters = totalLiters * fillRatio

                    TonalSectionCard {
                        OemSegmentedTabs(
                            options = listOf("Rectangular", "Cylindrical"),
                            selectedIndex = if (isCylindrical) 1 else 0,
                            onSelect = { isCylindrical = it == 1 }
                        )
                        Spacer(Modifier.height(8.dp))
                        if (isCylindrical) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(diaM, { diaM = it }, "Diameter (m)", Modifier.weight(1f))
                                NumField(heightM, { heightM = it }, "Tank Height (m)", Modifier.weight(1f))
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(lenM, { lenM = it }, "Length (m)", Modifier.weight(1f))
                                NumField(widM, { widM = it }, "Width (m)", Modifier.weight(1f))
                                NumField(heightM, { heightM = it }, "Height (m)", Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        NumField(waterDepthM, { waterDepthM = it }, "Current Water Depth (m)", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Total Capacity", "${String.format(Locale.US, "%,.0f", totalLiters)} L")
                        Spacer(Modifier.height(6.dp))
                        KeyValueRow("US Gallons", "${String.format(Locale.US, "%,.1f", totalLiters / 3.785411784)} gal")
                        KeyValueRow("Cubic Meters", "${String.format(Locale.US, "%.2f", totalLiters / 1000.0)} m³")
                        KeyValueRow("Current Volume (${(fillRatio * 100).toInt()}%)", "${String.format(Locale.US, "%,.0f", currentLiters)} L")
                    }
                }
            }
        }
    }
}

@Composable
fun GroceryRecipeScreen(
    currencySymbol: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Grocery Cost, 1=Recipe Scaler

    AppletScaffold(
        title = "Grocery Cost & Recipe Scaler",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite
    ) { mod ->
        LazyColumn(modifier = mod, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                OemSegmentedTabs(
                    options = listOf("Unit Price Compare", "Recipe Scaler"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }
            if (tab == 0) {
                item {
                    var priceA by remember { mutableStateOf("4.50") }
                    var qtyA by remember { mutableStateOf("500") }
                    var priceB by remember { mutableStateOf("7.80") }
                    var qtyB by remember { mutableStateOf("1000") }

                    fun unitPrice(price: String, quantity: String): Double? {
                        val p = price.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: return null
                        val q = quantity.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } ?: return null
                        return (p / q * 100).takeIf { it.isFinite() }
                    }
                    val unitA = unitPrice(priceA, qtyA)
                    val unitB = unitPrice(priceB, qtyB)
                    val winner = when {
                        unitA == null || unitB == null -> "Enter valid prices and positive quantities"
                        unitA < unitB -> "Option A is cheaper by ${String.format(Locale.US, "%.1f", ((unitB - unitA) / unitB) * 100)}%"
                        unitB < unitA -> "Option B is cheaper by ${String.format(Locale.US, "%.1f", ((unitA - unitB) / unitA) * 100)}%"
                        else -> "Both options have the same unit price"
                    }

                    TonalSectionCard {
                        Text("Unit Price Comparison (per 100g / 100mL)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Text("Option A", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(priceA, { priceA = it }, "Price ($currencySymbol)", Modifier.weight(1f))
                            NumField(qtyA, { qtyA = it }, "Weight / Vol", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Option B", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField(priceB, { priceB = it }, "Price ($currencySymbol)", Modifier.weight(1f))
                            NumField(qtyB, { qtyB = it }, "Weight / Vol", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(14.dp))
                        ResultBanner("Best Value", winner)
                        Spacer(Modifier.height(8.dp))
                        KeyValueRow("Option A / 100 units", unitA?.let { "$currencySymbol${String.format(Locale.US, "%.2f", it)}" } ?: "—")
                        KeyValueRow("Option B / 100 units", unitB?.let { "$currencySymbol${String.format(Locale.US, "%.2f", it)}" } ?: "—")
                    }
                }
            } else {
                item {
                    var origServings by remember { mutableStateOf("4") }
                    var targetServings by remember { mutableStateOf("6") }
                    var newIngName by remember { mutableStateOf("") }
                    var newIngQty by remember { mutableStateOf("1.5") }
                    var newIngUnit by remember { mutableStateOf("cups") }

                    val ingredients = remember {
                        mutableStateListOf(
                            Triple("All-purpose flour", 2.0, "cups"),
                            Triple("Sugar", 0.75, "cups"),
                            Triple("Milk", 250.0, "mL"),
                            Triple("Eggs", 2.0, "pcs")
                        )
                    }

                    val orig = (origServings.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                    val target = (targetServings.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                    val ratio = target / orig

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TonalSectionCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField(origServings, { origServings = it }, "Original Servings", Modifier.weight(1f))
                                NumField(targetServings, { targetServings = it }, "Target Servings", Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            val mults = listOf(0.5, 1.5, 2.0, 3.0)
                            OemSegmentedTabs(
                                options = mults.map { "${it}×" },
                                selectedIndex = -1,
                                onSelect = { idx ->
                                    val mult = mults[idx]
                                    targetServings = (orig * mult).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Scale factor: ${String.format(Locale.US, "%.2f", ratio)}×", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }

                        TonalSectionCard {
                            Text("Scaled Ingredients", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            ingredients.forEachIndexed { idx, (name, qty, unit) ->
                                val scaled = qty * ratio
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text(
                                        "${HouseholdCalculatorEngine.formatCookingFraction(scaled)} $unit",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(onClick = { ingredients.removeAt(idx) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ingredient")
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = newIngName, onValueChange = { newIngName = it }, label = { Text("Ingredient") }, singleLine = true, modifier = Modifier.weight(1.4f))
                                NumField(newIngQty, { newIngQty = it }, "Qty", Modifier.weight(0.7f))
                                OutlinedTextField(value = newIngUnit, onValueChange = { newIngUnit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.8f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = {
                                        val q = newIngQty.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } ?: return@TextButton
                                        if (newIngName.isNotBlank()) {
                                            ingredients.add(Triple(newIngName.trim(), q, newIngUnit.trim()))
                                            newIngName = ""
                                        }
                                    },
                                    enabled = newIngName.isNotBlank()
                                ) {
                                    Text("+ Add Ingredient")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
