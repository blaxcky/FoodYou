package com.maksimowiczm.foodyou.app.ui.weight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate

/** Replaces a tab row: shows the body value on screen and opens the picker with all of them. */
@Composable
internal fun MeasurementSelectorButton(
    selected: MeasurementOption,
    optionCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier =
            modifier
                .heightIn(min = 56.dp)
                .background(ReportFieldBackground, shape)
                .border(1.dp, ReportGrid, shape)
                .clickable(role = Role.Button, onClickLabel = "Körperwert wählen", onClick = onClick)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Körperwert wählen, angezeigt: ${selected.name}"
                }
                .padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (optionCount > 1) "Körperwert · $optionCount zur Auswahl" else "Körperwert",
                style = MaterialTheme.typography.labelMedium,
                color = ReportMutedText,
            )
            Text(
                text = selected.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ReportText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected.latestValue != null) {
            Text(
                text = formatMeasurement(selected.latestValue, selected.unit),
                style = MaterialTheme.typography.titleSmall,
                color = ReportMutedText,
            )
        }
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = ReportPrimaryDark)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeasurementPickerSheet(
    options: List<MeasurementOption>,
    selectedTypeId: Long?,
    today: LocalDate?,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    onSelect: (Long?) -> Unit,
    onAdd: () -> Unit,
    onEdit: (MeasurementOption) -> Unit,
    onMove: (Long, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        MeasurementPickerContent(
            options = options,
            selectedTypeId = selectedTypeId,
            today = today,
            editing = editing,
            onEditingChange = onEditingChange,
            onSelect = onSelect,
            onAdd = onAdd,
            onEdit = onEdit,
            onMove = onMove,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

/** All body values with their latest number, so many of them stay easy to find. */
@Composable
internal fun MeasurementPickerContent(
    options: List<MeasurementOption>,
    selectedTypeId: Long?,
    today: LocalDate?,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    onSelect: (Long?) -> Unit,
    onAdd: () -> Unit,
    onEdit: (MeasurementOption) -> Unit,
    onMove: (Long, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val customOptions = options.filter { it.typeId != null }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Körperwert wählen",
                style = MaterialTheme.typography.titleLarge,
                color = ReportText,
                modifier = Modifier.weight(1f),
            )
            if (customOptions.isNotEmpty()) {
                TextButton(
                    onClick = { onEditingChange(!editing) },
                    colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
                ) { Text(if (editing) "Fertig" else "Bearbeiten") }
            }
        }
        options.forEachIndexed { index, option ->
            if (index > 0 && options[index - 1].typeId != selectedTypeId && option.typeId != selectedTypeId) {
                HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = ReportDivider)
            }
            val customIndex = customOptions.indexOf(option)
            MeasurementPickerRow(
                option = option,
                selected = option.typeId == selectedTypeId,
                today = today,
                editing = editing && option.typeId != null,
                canMoveUp = customIndex > 0,
                canMoveDown = customIndex in 0 until customOptions.lastIndex,
                onClick = { onSelect(option.typeId) },
                onEdit = { onEdit(option) },
                onMove = { offset -> option.typeId?.let { onMove(it, offset) } },
            )
        }
        OutlinedButton(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp).heightIn(min = 48.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ReportPrimaryDark),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Körperwert hinzufügen")
        }
    }
}

@Composable
private fun MeasurementPickerRow(
    option: MeasurementOption,
    selected: Boolean,
    today: LocalDate?,
    editing: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
) {
    val subtitle =
        when (val date = option.latestDate) {
            null -> "Noch kein Wert"
            today -> "heute"
            else -> formatShortDate(date)
        }
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(if (selected) ReportSoftButton else Color.White)
                .clickable(enabled = !editing, role = Role.Button, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(start = 24.dp, end = if (editing) 8.dp else 20.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) ReportPrimaryDark else ReportText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ReportMutedText)
        }
        if (editing) {
            IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "${option.name} nach oben")
            }
            IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "${option.name} nach unten")
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "${option.name} bearbeiten", tint = ReportPrimaryDark)
            }
        } else {
            Text(
                text = option.latestValue?.let { formatMeasurement(it, option.unit) } ?: "",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ReportText,
            )
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = ReportPrimaryDark)
            } else {
                Spacer(Modifier.width(24.dp))
            }
        }
    }
}
