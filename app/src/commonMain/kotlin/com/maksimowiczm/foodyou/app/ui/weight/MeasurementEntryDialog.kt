package com.maksimowiczm.foodyou.app.ui.weight

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.round
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val AdjustRepeatStartMillis = 550L
private const val AdjustRepeatMillis = 175L
private val MeasurementInputPattern = Regex("""\d{0,4}(,\d?)?""")

/**
 * The entry pop-up shared by weight and custom body measurements: ±0.1 steps, and tapping the
 * number lets the user type it. Without a [value] it starts with an empty, focused field.
 */
@Composable
internal fun MeasurementEntryDialog(
    title: String,
    unit: String,
    value: Double?,
    onValueChange: (Double?) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(value == null) }
    var text by
        rememberSaveable(stateSaver = TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(formatMeasurementInput(value)))
        }
    // ± buttons change the value; keep the typed text in step unless it already means that value.
    LaunchedEffect(value) {
        if (parseMeasurementInput(text.text) != value) {
            val formatted = formatMeasurementInput(value)
            text = TextFieldValue(formatted, TextRange(formatted.length))
        }
    }
    val canConfirm = value != null && value > 0.0
    val stepLabel = formatMeasurement(0.1, unit)

    AlertDialog(
        modifier = Modifier.padding(horizontal = 16.dp),
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = ReportText,
        textContentColor = ReportText,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (editing) {
                    MeasurementInputField(
                        text = text,
                        unit = unit,
                        onTextChange = { next ->
                            val normalized = next.text.replace('.', ',')
                            if (MeasurementInputPattern.matches(normalized)) {
                                text = next.copy(text = normalized)
                                onValueChange(parseMeasurementInput(normalized))
                            }
                        },
                        onDone = { if (canConfirm) onConfirm() },
                    )
                } else {
                    Text(
                        text = formatMeasurement(value, unit),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier =
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .clickable(onClickLabel = "Zahl eintippen") {
                                    val formatted = formatMeasurementInput(value)
                                    text = TextFieldValue(formatted, TextRange(0, formatted.length))
                                    editing = true
                                }
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MeasurementAdjustButton(
                        icon = { Icon(Icons.Filled.Remove, contentDescription = "$stepLabel abziehen") },
                        enabled = value != null && value > 0.1,
                        onClick = { value?.let { onValueChange((round(it * 10.0) - 1.0) / 10.0) } },
                    )
                    Text(stepLabel, style = MaterialTheme.typography.labelLarge)
                    MeasurementAdjustButton(
                        icon = { Icon(Icons.Filled.Add, contentDescription = "$stepLabel addieren") },
                        enabled = value != null,
                        onClick = { value?.let { onValueChange((round(it * 10.0) + 1.0) / 10.0) } },
                    )
                }
                Text(
                    text = if (editing) "Eine Nachkommastelle" else "Zahl antippen zum Eintippen",
                    style = MaterialTheme.typography.labelSmall,
                    color = ReportMutedText,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = canConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
            ) { Text("Übernehmen") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
            ) { Text("Abbrechen") }
        },
    )
}

@Composable
private fun MeasurementInputField(
    text: TextFieldValue,
    unit: String,
    onTextChange: (TextFieldValue) -> Unit,
    onDone: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val style =
        MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            color = ReportText,
            textAlign = TextAlign.End,
        )
    Row(
        modifier =
            Modifier.background(ReportFieldBackground, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .padding(horizontal = 14.dp)
                .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(modifier = Modifier.width(128.dp)) {
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(ReportPrimary),
                keyboardOptions =
                    KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier =
                    Modifier.fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = if (unit.isBlank()) "Wert" else "Wert in $unit" },
            )
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(2.dp).background(ReportPrimary))
        }
        if (unit.isNotBlank()) {
            Text(
                text = unit,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
                color = ReportMutedText,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun MeasurementAdjustButton(
    icon: @Composable () -> Unit,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    Surface(
        modifier =
            modifier
                .size(38.dp)
                .adjustPressHandler(enabled = enabled, onClick = { currentOnClick() })
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    if (!enabled) disabled()
                    onClick {
                        if (enabled) currentOnClick()
                        enabled
                    }
                },
        shape = RoundedCornerShape(19.dp),
        color = if (enabled) ReportSoftButton else ReportDivider,
        contentColor = if (enabled) ReportPrimaryDark else ReportMutedText,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { icon() }
    }
}

private fun Modifier.adjustPressHandler(enabled: Boolean, onClick: () -> Unit): Modifier =
    pointerInput(enabled) {
        if (!enabled) return@pointerInput
        coroutineScope {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                onClick()
                val repeatJob =
                    launch {
                        delay(AdjustRepeatStartMillis)
                        while (isActive) {
                            onClick()
                            delay(AdjustRepeatMillis)
                        }
                    }
                do {
                    val event = awaitPointerEvent()
                } while (event.changes.any { it.pressed })
                repeatJob.cancel()
            }
        }
    }

/** A typed value in German notation ("92,5" or "92.5"); null when empty or not above zero. */
internal fun parseMeasurementInput(text: String): Double? =
    text.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }?.let { round(it * 10.0) / 10.0 }

private fun formatMeasurementInput(value: Double?): String = value?.let(::formatOneDecimal) ?: ""

/** "92,5 cm", or just "92,5" for a measurement without unit; "-" without a value. */
internal fun formatMeasurement(value: Double?, unit: String): String =
    value?.let { if (unit.isBlank()) formatOneDecimal(it) else "${formatOneDecimal(it)} $unit" } ?: "-"

internal fun formatOneDecimal(value: Double): String =
    (round(value * 10.0) / 10.0).toString().replace('.', ',')
