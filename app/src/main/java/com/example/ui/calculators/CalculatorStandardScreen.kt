package com.example.ui.calculators

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.EvalResult
import com.example.domain.ExpressionEvaluator
import com.example.ui.components.AppletScaffold
import com.example.ui.components.OemGroupDivider
import com.example.ui.components.OemGroupedCard
import com.example.ui.components.OemSegmentedTabs
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorStandardScreen(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var expression by remember { mutableStateOf("") }
    var isScientific by remember { mutableStateOf(false) }
    var isDegrees by remember { mutableStateOf(true) }
    var showHistory by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val history = remember { mutableStateListOf<Pair<String, String>>() }

    val livePreview = remember(expression, isDegrees) {
        if (expression.isBlank()) ""
        else when (val res = ExpressionEvaluator.evaluate(expression, isDegrees)) {
            is EvalResult.Success -> res.formatted
            is EvalResult.Error -> ""
        }
    }

    fun append(token: String) {
        errorMessage = null
        expression += token
    }

    fun evaluateNow() {
        if (expression.isBlank()) return
        when (val res = ExpressionEvaluator.evaluate(expression, isDegrees)) {
            is EvalResult.Success -> {
                history.add(0, expression to res.formatted)
                if (history.size > 30) history.removeAt(history.lastIndex)
                expression = if (res.value < 0) "(${res.value})" else res.value.toString()
                errorMessage = null
            }
            is EvalResult.Error -> {
                errorMessage = res.message
            }
        }
    }

    if (showHistory) {
        ModalBottomSheet(
            onDismissRequest = { showHistory = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calculation History",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { history.clear() }) {
                            Text("Clear all")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Completed calculations appear here",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    OemGroupedCard {
                        LazyColumn(modifier = Modifier.height(280.dp)) {
                            items(history) { (expr, ans) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expression = expr
                                            showHistory = false
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = expr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "= $ans",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OemGroupDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    AppletScaffold(
        title = "Calculator",
        onBack = onBack,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        actions = {
            IconButton(onClick = { showHistory = true }) {
                Icon(
                    Icons.Rounded.History,
                    contentDescription = "Calculation history",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { mod ->
        Column(
            modifier = mod
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Mode Switcher Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OemSegmentedTabs(
                    options = listOf("Standard", "Scientific"),
                    selectedIndex = if (isScientific) 1 else 0,
                    onSelect = { isScientific = it == 1 },
                    modifier = Modifier.weight(1f)
                )
                AnimatedVisibility(visible = isScientific) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .clickable { isDegrees = !isDegrees }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = if (isDegrees) "DEG" else "RAD",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Display Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(enabled = livePreview.isNotBlank() || expression.isNotBlank()) {
                        val copyVal = livePreview.ifBlank { expression }
                        copyToClipboard(context, "Calculation", copyVal)
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Tap result to copy",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = expression.ifBlank { "0" },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontSize = if (expression.length > 13) 30.sp else 42.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("calc_expression_display")
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMessage ?: livePreview,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                        color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_preview_display")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Scientific keys
            AnimatedVisibility(visible = isScientific) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    val sciRow1 = listOf(
                        "sin" to "sin(", "cos" to "cos(", "tan" to "tan(",
                        "ln" to "ln(", "log" to "log(", "√" to "√("
                    )
                    val sciRow2 = listOf(
                        "xʸ" to "^", "x²" to "^2", "n!" to "!",
                        "π" to "π", "e" to "e", "(" to "(", ")" to ")"
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sciRow1.forEach { (lbl, tok) ->
                            CalcSciKey(lbl, Modifier.weight(1f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                append(tok)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sciRow2.forEach { (lbl, tok) ->
                            CalcSciKey(lbl, Modifier.weight(1f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                append(tok)
                            }
                        }
                    }
                }
            }

            // OEM Keypad
            val rows = listOf(
                listOf("AC", "( )", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "DEL", "=")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val isEquals = key == "="
                            val isAc = key == "AC"
                            val isOp = key in listOf("÷", "×", "−", "+", "%", "( )")
                            val bg = when {
                                isEquals -> MaterialTheme.colorScheme.primary
                                isAc -> MaterialTheme.colorScheme.tertiaryContainer
                                isOp -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val fg = when {
                                isEquals -> MaterialTheme.colorScheme.onPrimary
                                isAc -> MaterialTheme.colorScheme.onTertiaryContainer
                                isOp -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            CalcPadKey(
                                label = key,
                                bg = bg,
                                fg = fg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (isScientific) 56.dp else 64.dp)
                                    .testTag("calc_key_$key"),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (key) {
                                        "AC" -> { expression = ""; errorMessage = null }
                                        "DEL" -> {
                                            if (expression.isNotEmpty()) {
                                                expression = expression.dropLast(1)
                                            }
                                            errorMessage = null
                                        }
                                        "=" -> evaluateNow()
                                        "( )" -> {
                                            val openCount = expression.count { it == '(' }
                                            val closeCount = expression.count { it == ')' }
                                            val last = expression.lastOrNull()
                                            if (openCount > closeCount && last != null && (last.isDigit() || last == ')' || last == 'π' || last == 'e')) {
                                                append(")")
                                            } else {
                                                append("(")
                                            }
                                        }
                                        else -> append(key)
                                    }
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CalcSciKey(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CalcPadKey(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (label == "DEL") {
            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = fg)
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}
