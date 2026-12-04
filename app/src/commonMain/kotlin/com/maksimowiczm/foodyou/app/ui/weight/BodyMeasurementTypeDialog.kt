package com.maksimowiczm.foodyou.app.ui.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

private val UnitSuggestions = listOf("cm", "mm", "%", "in")

/**
 * Creates a body measurement, or edits [existing] (name, unit, delete). Deleting asks first, because
 * it removes every value of the measurement.
 */
@Composable
internal fun BodyMeasurementTypeDialog(
    existing: MeasurementOption?,
    onDismiss: () -> Unit,
    onSave: (name: String, unit: String) -> Unit,
    onDelete: () -> Unit = {},
) {
    val name = rememberTextFieldState(existing?.name ?: "")
    val unit = rememberTextFieldState(existing?.unit ?: "cm")
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color.White,
            titleContentColor = ReportText,
            textContentColor = ReportText,
            title = { Text("${existing.name} löschen?") },
            text = {
                Text(
                    when (existing.entryCount) {
                        0 -> "Der Körperwert wird entfernt."
                        1 -> "Der Körperwert und sein eingetragener Wert werden entfernt."
                        else -> "Der Körperwert und alle ${existing.entryCount} eingetragenen Werte werden entfernt."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ReportDanger),
                ) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
                ) { Text("Abbrechen") }
            },
        )
        return
    }

    AlertDialog(
        modifier = Modifier.padding(horizontal = 16.dp),
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = ReportText,
        textContentColor = ReportText,
        title = { Text(if (existing == null) "Körperwert anlegen" else "Körperwert bearbeiten") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    state = name,
                    label = { Text("Name") },
                    inputTransformation = InputTransformation.maxLength(40),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    colors = reportTextFieldColors(),
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        state = unit,
                        label = { Text("Einheit") },
                        inputTransformation = InputTransformation.maxLength(12),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        colors = reportTextFieldColors(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UnitSuggestions.forEach { suggestion ->
                            FilterChip(
                                selected = unit.text.trim() == suggestion,
                                onClick = { unit.setTextAndPlaceCursorAtEnd(suggestion) },
                                label = { Text(suggestion) },
                                colors =
                                    FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ReportSoftButton,
                                        selectedLabelColor = ReportPrimaryDark,
                                    ),
                            )
                        }
                    }
                }
                Text(
                    text = "Werte werden wie beim Gewicht mit einer Nachkommastelle gespeichert, ein Wert pro Tag.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ReportMutedText,
                )
                if (existing != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = ReportDanger),
                    ) { Text("Körperwert löschen") }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.text.toString(), unit.text.toString()) },
                enabled = name.text.isNotBlank(),
                colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
            ) { Text(if (existing == null) "Anlegen" else "Speichern") }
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
private fun reportTextFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ReportPrimary,
        focusedLabelColor = ReportPrimaryDark,
        cursorColor = ReportPrimary,
        unfocusedBorderColor = ReportGrid,
    )
