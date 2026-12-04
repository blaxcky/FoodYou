package com.maksimowiczm.foodyou.app.ui.weight

import androidx.compose.foundation.Canvas
import com.maksimowiczm.foodyou.weight.domain.entity.BodyMeasurementEntry
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.key
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maksimowiczm.foodyou.app.ui.common.component.ArrowBackIconButton
import com.maksimowiczm.foodyou.weight.domain.entity.DailyWeightEntry
import com.maksimowiczm.foodyou.weight.domain.usecase.calculateWeightGoalPosition
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

internal val ReportBackground = Color(0xFFEAF5FC)
internal val ReportPrimary = Color(0xFF1F6FB7)
internal val ReportPrimaryDark = Color(0xFF175C9E)
internal val ReportText = Color(0xFF17212B)
internal val ReportMutedText = Color(0xFF5F7080)
internal val ReportGrid = Color(0xFFD7E2EB)
internal val ReportDivider = Color(0xFFEAF0F5)
internal val ReportSoftButton = Color(0xFFD8ECFA)
internal val ReportFieldBackground = Color(0xFFF3F9FD)
internal val ReportDanger = Color(0xFFB3261E)
private val ReportMeasurementDot = Color(0xFF9DC2E6)
private val ReportAwayFromGoal = Color(0xFFE8A060)
private val ReportCardShape = RoundedCornerShape(26.dp)
private val ChartHeight = 212.dp
private val ChartAxisWidth = 40.dp
private val ChartDateLabelHeight = 22.dp
private const val HistoryPreviewCount = 10
private const val HealthConnectScaleDeviceType = 3
private const val WeightDialogKey = -1L

@Composable
internal fun WeightReportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    enterWeightOnStart: Boolean = false,
    viewModel: WeightReportViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissionRequester =
        rememberHealthConnectWeightPermissionRequester(viewModel::onHealthConnectPermissionResult)

    WeightReportContent(
        state = state,
        onBack = onBack,
        onSaveWeight = viewModel::setWeight,
        onHealthConnectClick = permissionRequester::request,
        onToggleHidden = viewModel::setHidden,
        enterWeightOnStart = enterWeightOnStart,
        modifier = modifier,
        onSelectMeasurement = viewModel::selectMeasurement,
        onCreateMeasurementType = viewModel::createMeasurementType,
        onUpdateMeasurementType = viewModel::updateMeasurementType,
        onDeleteMeasurementType = viewModel::deleteMeasurementType,
        onMoveMeasurementType = viewModel::moveMeasurementType,
        onSaveMeasurementValue = viewModel::setMeasurementValue,
        onDeleteMeasurementEntry = viewModel::deleteMeasurementEntry,
    )
}

@Composable
internal fun WeightReportContent(
    state: WeightReportUiState,
    onBack: () -> Unit,
    onSaveWeight: (Double) -> Unit,
    onHealthConnectClick: () -> Unit,
    onToggleHidden: (String, Boolean) -> Unit = { _, _ -> },
    enterWeightOnStart: Boolean = false,
    modifier: Modifier = Modifier,
    onSelectMeasurement: (Long?) -> Unit = {},
    onCreateMeasurementType: (String, String) -> Unit = { _, _ -> },
    onUpdateMeasurementType: (Long, String, String) -> Unit = { _, _, _ -> },
    onDeleteMeasurementType: (Long) -> Unit = {},
    onMoveMeasurementType: (Long, Int) -> Unit = { _, _ -> },
    onSaveMeasurementValue: (Long, Double) -> Unit = { _, _ -> },
    onDeleteMeasurementEntry: (Long, LocalDate) -> Unit = { _, _ -> },
) {
    val custom = state.selectedMeasurement
    val customTypeId = custom?.typeId
    val selectedOption =
        custom
            ?: state.measurementOptions.firstOrNull { it.typeId == null }
            ?: MeasurementOption(
                typeId = null,
                name = WeightMeasurementName,
                unit = "kg",
                latestValue = state.currentWeightKg,
                latestDate = state.entries.maxOfOrNull { it.date },
            )

    // The pop-up belongs to the value it was opened for; switching values hides it unsaved.
    var entryDialogOpen by rememberSaveable { mutableStateOf(false) }
    var entryDialogFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var draftValue by rememberSaveable { mutableStateOf<Double?>(null) }
    val enterWeight = {
        val base = state.todayWeightKg ?: state.suggestedWeightKg
        if (base != null) {
            draftValue = (round(base * 10.0) / 10.0).coerceAtLeast(0.1)
            entryDialogFor = WeightDialogKey
            entryDialogOpen = true
        }
    }
    val enterCustomValue = {
        draftValue = custom?.latestValue?.let { (round(it * 10.0) / 10.0).coerceAtLeast(0.1) }
        entryDialogFor = customTypeId
        entryDialogOpen = true
    }
    var pendingEnterWeight by rememberSaveable { mutableStateOf(enterWeightOnStart) }
    // The initial state has no date yet; wait for the loaded report before seeding the dialog.
    LaunchedEffect(pendingEnterWeight, state.today) {
        if (pendingEnterWeight && state.today != null) {
            pendingEnterWeight = false
            enterWeight()
        }
    }
    if (entryDialogOpen && entryDialogFor == (customTypeId ?: WeightDialogKey)) {
        MeasurementEntryDialog(
            title = if (custom == null) "Neues Gewicht eintragen" else "${custom.name} eintragen",
            unit = selectedOption.unit,
            value = draftValue,
            onValueChange = { draftValue = it },
            onDismiss = { entryDialogOpen = false },
            onConfirm = {
                if (entryDialogOpen) {
                    entryDialogOpen = false
                    val value = draftValue
                    if (value != null && value > 0.0) {
                        if (customTypeId == null) onSaveWeight(value)
                        else onSaveMeasurementValue(customTypeId, value)
                    }
                }
            },
        )
    }

    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var pickerEditing by rememberSaveable { mutableStateOf(false) }
    var typeDialogOpen by rememberSaveable { mutableStateOf(false) }
    var typeDialogEditId by rememberSaveable { mutableStateOf<Long?>(null) }
    if (pickerOpen) {
        val closePicker = {
            pickerOpen = false
            pickerEditing = false
        }
        MeasurementPickerSheet(
            options = state.measurementOptions.ifEmpty { listOf(selectedOption) },
            selectedTypeId = customTypeId,
            today = state.today,
            editing = pickerEditing,
            onEditingChange = { pickerEditing = it },
            onSelect = {
                onSelectMeasurement(it)
                closePicker()
            },
            onAdd = {
                closePicker()
                typeDialogEditId = null
                typeDialogOpen = true
            },
            onEdit = {
                typeDialogEditId = it.typeId
                typeDialogOpen = true
            },
            onMove = onMoveMeasurementType,
            onDismiss = closePicker,
        )
    }
    if (typeDialogOpen) {
        val editId = typeDialogEditId
        val existing = editId?.let { id -> state.measurementOptions.firstOrNull { it.typeId == id } }
        if (editId != null && existing == null) {
            LaunchedEffect(Unit) { typeDialogOpen = false }
        } else {
            key(editId) {
                BodyMeasurementTypeDialog(
                    existing = existing,
                    onDismiss = { typeDialogOpen = false },
                    onSave = { name, unit ->
                        typeDialogOpen = false
                        if (editId == null) onCreateMeasurementType(name, unit)
                        else onUpdateMeasurementType(editId, name, unit)
                    },
                    onDelete = {
                        typeDialogOpen = false
                        if (editId != null) onDeleteMeasurementType(editId)
                    },
                )
            }
        }
    }

    var chartRange by rememberSaveable { mutableStateOf(WeightChartRange.OneYear) }
    val chartPoints =
        remember(state.entries, state.measurementEntries, customTypeId) {
            if (customTypeId == null) state.entries.map { ChartPoint(it.date, it.weightKg) }
            else state.measurementEntries.map { ChartPoint(it.date, it.value) }
        }
    val today = state.today ?: chartPoints.maxOfOrNull { it.date }
    val chartTarget = if (custom == null) state.targetWeightKg else null
    val chartModel =
        remember(chartPoints, chartRange, today, chartTarget) {
            today?.let { buildWeightChartModel(chartPoints, chartRange, it, chartTarget) }
        }

    Scaffold(modifier = modifier, containerColor = ReportBackground) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues).background(ReportBackground),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Surface(color = Color.White, tonalElevation = 0.dp, shadowElevation = 0.dp) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        WeightReportHeader(subtitle = chartRange.label, onBack = onBack)
                        MeasurementSelectorButton(
                            selected = selectedOption,
                            optionCount = state.measurementOptions.size,
                            onClick = { pickerOpen = true },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 4.dp),
                        )
                        WeightRangeSelector(
                            selected = chartRange,
                            onSelect = { chartRange = it },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 16.dp),
                        )
                        WeightChart(
                            model = chartModel,
                            range = chartRange,
                            targetWeightKg = chartTarget,
                            unit = selectedOption.unit,
                            valueName = selectedOption.name,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                        )
                    }
                }
            }
            if (custom != null && customTypeId != null) {
                customMeasurementItems(
                    option = custom,
                    entries = state.measurementEntries,
                    today = state.today,
                    onEnterValue = enterCustomValue,
                    onDeleteEntry = { date -> onDeleteMeasurementEntry(customTypeId, date) },
                )
            } else {
                weightItems(
                    state = state,
                    onEnterWeight = enterWeight,
                    onHealthConnectClick = onHealthConnectClick,
                    onToggleHidden = onToggleHidden,
                )
            }
        }
    }
}

private fun LazyListScope.weightItems(
    state: WeightReportUiState,
    onEnterWeight: () -> Unit,
    onHealthConnectClick: () -> Unit,
    onToggleHidden: (String, Boolean) -> Unit,
) {
    item {
        CurrentWeightCard(
            startWeightKg = state.startWeightKg,
            currentWeightKg = state.todayWeightKg,
            suggestedWeightKg = state.suggestedWeightKg,
            progressWeightKg = state.currentWeightKg,
            targetWeightKg = state.targetWeightKg,
            lastMeasurementDate = state.entries.maxOfOrNull { it.date },
            onEnterWeight = onEnterWeight,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
    }
    val currentBmi = calculateBmi(state.currentWeightKg ?: state.suggestedWeightKg, state.heightCm)
    if (currentBmi != null) {
        item {
            BmiCard(
                bmi = currentBmi,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
    }
    if (state.healthConnectAvailable && !state.healthConnectPermissionGranted) {
        item {
            HealthConnectCard(
                onClick = onHealthConnectClick,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
    }
    val toggleHidden = { item: HistoryItem -> onToggleHidden(item.key, !item.isHidden) }
    if (state.entries.isNotEmpty()) {
        item {
            HistoryCard(
                items = state.entries.map { it.toHistoryItem() },
                unit = "kg",
                menuLabel = { if (it.isHidden) "Wieder einblenden" else "Ausblenden" },
                menuIcon = { if (it.isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff },
                onMenuClick = toggleHidden,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
    }
    if (state.hiddenEntries.isNotEmpty()) {
        item {
            var expanded by remember { mutableStateOf(false) }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                TextButton(
                    onClick = { expanded = !expanded },
                    colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Ausgeblendete Werte (${state.hiddenEntries.size})")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector =
                            if (expanded) Icons.Filled.KeyboardArrowUp
                            else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (expanded) {
                    HistoryCard(
                        items = state.hiddenEntries.map { it.toHistoryItem() },
                        unit = "kg",
                        menuLabel = { if (it.isHidden) "Wieder einblenden" else "Ausblenden" },
                        menuIcon = { if (it.isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff },
                        onMenuClick = toggleHidden,
                        showChanges = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.customMeasurementItems(
    option: MeasurementOption,
    entries: List<BodyMeasurementEntry>,
    today: LocalDate?,
    onEnterValue: () -> Unit,
    onDeleteEntry: (LocalDate) -> Unit,
) {
    item {
        val latest = entries.firstOrNull()
        val delta = latest?.let { newest -> entries.lastOrNull()?.let { newest.value - it.value } }
        MeasurementValueCard(
            label = option.name,
            unit = option.unit,
            value = latest?.value,
            measuredLabel = latest?.date?.let { if (it == today) "heute" else formatShortDate(it) },
            changeText = delta?.takeIf { abs(it) >= 0.05 }?.let { formatChangeSinceStart(it, option.unit) },
            buttonText = "Neuen Wert eintragen",
            buttonEnabled = true,
            onEnter = onEnterValue,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
    }
    if (entries.isNotEmpty()) {
        item {
            HistoryCard(
                items = entries.map { HistoryItem(key = "${it.typeId}:${it.date}", date = it.date, value = it.value) },
                unit = option.unit,
                menuLabel = { "Löschen" },
                menuIcon = { Icons.Filled.Delete },
                onMenuClick = { onDeleteEntry(it.date) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun WeightReportHeader(subtitle: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArrowBackIconButton(onClick = onBack)
        Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
            Text(
                text = "Diätbericht",
                style = MaterialTheme.typography.headlineSmall,
                color = ReportText,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ReportMutedText,
            )
        }
        IconButton(onClick = {}) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Einstellungen",
                tint = ReportText,
            )
        }
    }
}

@Composable
private fun WeightRangeSelector(
    selected: WeightChartRange,
    onSelect: (WeightChartRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ranges = WeightChartRange.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        ranges.forEachIndexed { index, range ->
            SegmentedButton(
                selected = range == selected,
                onClick = { onSelect(range) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ranges.size),
                modifier = Modifier.semantics { contentDescription = range.label },
                colors =
                    SegmentedButtonDefaults.colors(
                        activeContainerColor = ReportSoftButton,
                        activeContentColor = ReportPrimaryDark,
                        activeBorderColor = ReportGrid,
                        inactiveContainerColor = Color.White,
                        inactiveContentColor = ReportText,
                        inactiveBorderColor = ReportGrid,
                    ),
                icon = {},
                label = { Text(range.shortLabel) },
            )
        }
    }
}

@Composable
private fun WeightChart(
    model: WeightChartModel?,
    range: WeightChartRange,
    targetWeightKg: Double?,
    unit: String,
    valueName: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(top = 14.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (model == null) {
            Box(
                modifier = Modifier.fillMaxWidth().height(ChartHeight),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Keine Messungen in diesem Zeitraum",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReportMutedText,
                )
            }
        } else {
            WeightChartCanvas(
                model = model,
                range = range,
                targetWeightKg = targetWeightKg,
                unit = unit,
                valueName = valueName,
            )
            WeightChartLegend(model = model, targetWeightKg = targetWeightKg)
        }
    }
}

@Composable
private fun WeightChartCanvas(
    model: WeightChartModel,
    range: WeightChartRange,
    targetWeightKg: Double?,
    unit: String,
    valueName: String,
    modifier: Modifier = Modifier,
) {
    var selectedIndex by remember(model) { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = ReportMutedText)
    val tooltipStyle =
        MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Medium)
    val shortRange = model.endDate.toEpochDays() - model.startDate.toEpochDays() <= 45

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .semantics { contentDescription = chartDescription(model, range, valueName, unit) }
                .pointerInput(model) {
                    detectTapGestures { offset ->
                        val index =
                            model.nearestMeasurementIndex(
                                x = offset.x,
                                plotLeft = ChartAxisWidth.toPx(),
                                plotWidth = size.width - ChartAxisWidth.toPx() - 6.dp.toPx(),
                            )
                        selectedIndex = if (index == selectedIndex) null else index
                    }
                }
                .pointerInput(model) {
                    val plotLeft = ChartAxisWidth.toPx()
                    val plotWidth = size.width - plotLeft - 6.dp.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            selectedIndex = model.nearestMeasurementIndex(offset.x, plotLeft, plotWidth)
                        }
                    ) { change, _ ->
                        selectedIndex = model.nearestMeasurementIndex(change.position.x, plotLeft, plotWidth)
                    }
                }
    ) {
        val plotLeft = ChartAxisWidth.toPx()
        val plotRight = size.width - 6.dp.toPx()
        val plotTop = 8.dp.toPx()
        val plotBottom = size.height - ChartDateLabelHeight.toPx()
        val plotWidth = plotRight - plotLeft
        val plotHeight = plotBottom - plotTop

        fun x(epochDay: Double) = plotLeft + model.xFraction(epochDay) * plotWidth
        fun y(weightKg: Double) = plotTop + model.yFraction(weightKg) * plotHeight

        model.gridWeightsKg.forEach { weight ->
            val gridY = y(weight)
            drawLine(ReportGrid, Offset(plotLeft, gridY), Offset(plotRight, gridY), 1.dp.toPx())
            val label = textMeasurer.measure(formatAxisWeight(weight), axisStyle)
            drawText(
                textLayoutResult = label,
                topLeft = Offset(plotLeft - 8.dp.toPx() - label.size.width, gridY - label.size.height / 2f),
            )
        }

        if (model.showsTarget && targetWeightKg != null) {
            val targetY = y(targetWeightKg)
            drawLine(
                color = ReportPrimary.copy(alpha = 0.55f),
                start = Offset(plotLeft, targetY),
                end = Offset(plotRight, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
            )
        }

        model.ticks.forEach { date ->
            val label = textMeasurer.measure(formatChartTick(date, shortRange), axisStyle)
            val left =
                (x(date.toEpochDays().toDouble()) - label.size.width / 2f)
                    .coerceAtMost(size.width - label.size.width)
                    .coerceAtLeast(plotLeft - 8.dp.toPx())
            drawText(textLayoutResult = label, topLeft = Offset(left, plotBottom + 6.dp.toPx()))
        }

        model.measurements.forEach { entry ->
            drawCircle(
                color = ReportMeasurementDot,
                radius = 3.dp.toPx(),
                center = Offset(x(entry.date.toEpochDays().toDouble()), y(entry.value)),
            )
        }

        if (model.trend.size >= 2) {
            drawPath(
                path = monotoneCurve(model.trend.map { Offset(x(it.epochDay), y(it.value)) }),
                color = ReportPrimary,
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        selectedIndex
            ?.let { model.measurements.getOrNull(it) }
            ?.let { entry ->
                val center = Offset(x(entry.date.toEpochDays().toDouble()), y(entry.value))
                drawLine(
                    color = ReportMutedText.copy(alpha = 0.5f),
                    start = Offset(center.x, plotTop),
                    end = Offset(center.x, plotBottom),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                )
                drawCircle(Color.White, radius = 7.dp.toPx(), center = center)
                drawCircle(ReportPrimaryDark, radius = 5.dp.toPx(), center = center)
                drawChartTooltip(
                    text =
                        textMeasurer.measure(
                            "${formatShortDate(entry.date)} · ${formatMeasurement(entry.value, unit)}",
                            tooltipStyle,
                        ),
                    anchor = center,
                    minX = plotLeft,
                    maxX = plotRight,
                    minY = plotTop,
                )
            }
    }
}

private fun DrawScope.drawChartTooltip(
    text: androidx.compose.ui.text.TextLayoutResult,
    anchor: Offset,
    minX: Float,
    maxX: Float,
    minY: Float,
) {
    val paddingH = 8.dp.toPx()
    val paddingV = 4.dp.toPx()
    val gap = 10.dp.toPx()
    val boxSize = Size(text.size.width + paddingH * 2, text.size.height + paddingV * 2)
    val left = (anchor.x - boxSize.width / 2f).coerceAtMost(maxX - boxSize.width).coerceAtLeast(minX)
    val above = anchor.y - gap - boxSize.height
    val top = if (above >= minY) above else anchor.y + gap
    drawRoundRect(
        color = ReportText,
        topLeft = Offset(left, top),
        size = boxSize,
        cornerRadius = CornerRadius(8.dp.toPx()),
    )
    drawText(textLayoutResult = text, topLeft = Offset(left + paddingH, top + paddingV))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightChartLegend(
    model: WeightChartModel,
    targetWeightKg: Double?,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(start = ChartAxisWidth),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ChartLegendItem("Messung") {
            drawCircle(ReportMeasurementDot, radius = 3.dp.toPx(), center = center)
        }
        ChartLegendItem("Trend") {
            drawLine(
                color = ReportPrimary,
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        if (targetWeightKg != null) {
            val position =
                when {
                    model.showsTarget -> ""
                    targetWeightKg < model.minWeightKg -> " (unterhalb)"
                    else -> " (oberhalb)"
                }
            ChartLegendItem("Ziel ${formatWeight(targetWeightKg)}$position") {
                drawLine(
                    color = ReportPrimary.copy(alpha = 0.55f),
                    start = Offset(0f, center.y),
                    end = Offset(size.width, center.y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
                )
            }
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, glyph: DrawScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 14.dp, height = 8.dp), onDraw = glyph)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ReportMutedText)
    }
}

@Composable
private fun CurrentWeightCard(
    startWeightKg: Double?,
    currentWeightKg: Double?,
    suggestedWeightKg: Double?,
    progressWeightKg: Double?,
    targetWeightKg: Double?,
    lastMeasurementDate: LocalDate?,
    onEnterWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayWeight = currentWeightKg ?: suggestedWeightKg
    val startDelta = progressWeightKg?.let { current -> startWeightKg?.let { current - it } }
    MeasurementValueCard(
        label = "Dein Gewicht",
        unit = "kg",
        value = displayWeight,
        measuredLabel =
            if (currentWeightKg != null) "heute" else lastMeasurementDate?.let { formatShortDate(it) },
        changeText =
            startDelta?.takeIf { abs(it) >= 0.05 }?.let { "${formatWeightChangeSinceStart(it)} seit Start" },
        buttonText = "Neues Gewicht eintragen",
        buttonEnabled = displayWeight != null,
        onEnter = onEnterWeight,
        modifier = modifier,
    ) {
        if (startWeightKg != null && targetWeightKg != null) {
            WeightGoalProgress(
                startWeightKg = startWeightKg,
                currentWeightKg = progressWeightKg,
                targetWeightKg = targetWeightKg,
            )
        }
    }
}

/** Current value of weight or a custom body measurement, with the button that opens the pop-up. */
@Composable
private fun MeasurementValueCard(
    label: String,
    unit: String,
    value: Double?,
    measuredLabel: String?,
    changeText: String?,
    buttonText: String,
    buttonEnabled: Boolean,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
) {
    Surface(
        modifier = modifier,
        shape = ReportCardShape,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = ReportMutedText,
                            modifier = Modifier.weight(1f),
                        )
                        if (value != null && measuredLabel != null) {
                            Text(
                                text = measuredLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = ReportMutedText,
                            )
                        }
                    }
                    Text(
                        text = formatHeroValue(value, unit),
                        style = MaterialTheme.typography.headlineLarge,
                        color = ReportText,
                        fontWeight = FontWeight.Bold,
                    )
                    if (changeText != null) {
                        Text(
                            text = changeText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ReportMutedText,
                        )
                    }
                }
                Button(
                    onClick = onEnter,
                    enabled = buttonEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ReportPrimary),
                ) {
                    Text(buttonText)
                }
            }
            footer()
        }
    }
}

@Composable
private fun BmiCard(bmi: Double, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = ReportCardShape,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.width(74.dp)) {
                Text(
                    text = "BMI",
                    style = MaterialTheme.typography.labelLarge,
                    color = ReportMutedText,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formatOneDecimal(bmi),
                    style = MaterialTheme.typography.titleLarge,
                    color = ReportText,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = bmiCategoryLabel(bmi),
                    style = MaterialTheme.typography.bodySmall,
                    color = ReportMutedText,
                )
            }
            BmiScale(
                bmi = bmi,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private const val BmiScaleMin = 15.0
private const val BmiScaleMax = 40.0
private val BmiScaleSegments =
    listOf(
        Triple(BmiScaleMin, 18.5, Color(0xFF8FBCE6)),
        Triple(18.5, 25.0, Color(0xFF53B96A)),
        Triple(25.0, 30.0, Color(0xFFF0C84B)),
        Triple(30.0, BmiScaleMax, Color(0xFFE05A4F)),
    )

private fun bmiScaleFraction(bmi: Double): Float =
    ((bmi.coerceIn(BmiScaleMin, BmiScaleMax) - BmiScaleMin) / (BmiScaleMax - BmiScaleMin)).toFloat()

@Composable
private fun BmiScale(bmi: Double, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
            val barHeight = 8.dp.toPx()
            val barTop = (size.height - barHeight) / 2f
            val bar =
                Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = barTop,
                            right = size.width,
                            bottom = barTop + barHeight,
                            cornerRadius = CornerRadius(barHeight / 2f),
                        )
                    )
                }
            clipPath(bar) {
                BmiScaleSegments.forEach { (from, to, color) ->
                    val left = bmiScaleFraction(from) * size.width
                    drawRect(
                        color = color,
                        topLeft = Offset(left, barTop),
                        size = Size(bmiScaleFraction(to) * size.width - left, barHeight),
                    )
                }
                BmiScaleSegments.drop(1).forEach { (from, _, _) ->
                    val boundary = bmiScaleFraction(from) * size.width
                    drawLine(
                        color = Color.White,
                        start = Offset(boundary, barTop),
                        end = Offset(boundary, barTop + barHeight),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }

            val markerX = bmiScaleFraction(bmi) * size.width
            drawLine(
                color = Color.White,
                start = Offset(markerX, 0f),
                end = Offset(markerX, size.height),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ReportText,
                start = Offset(markerX, 1.dp.toPx()),
                end = Offset(markerX, size.height - 1.dp.toPx()),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val boundaries = listOf(BmiScaleMin) + BmiScaleSegments.map { it.second }
        FractionLabels(
            fractions = boundaries.map(::bmiScaleFraction),
            modifier = Modifier.fillMaxWidth(),
        ) {
            boundaries.forEach { value ->
                Text(
                    text = formatAxisWeight(value),
                    style = MaterialTheme.typography.labelSmall,
                    color = ReportMutedText,
                )
            }
        }
    }
}

/**
 * Places each child horizontally centred on its fraction of the width, kept inside the bounds and
 * pushed left of the following child when they would overlap.
 */
@Composable
private fun FractionLabels(
    fractions: List<Float>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = constraints.maxWidth
        val gap = 6.dp.roundToPx()
        val positions =
            placeables
                .mapIndexed { index, placeable ->
                    val center = fractions.getOrElse(index) { 0f } * width
                    (center - placeable.width / 2f)
                        .roundToInt()
                        .coerceAtMost(width - placeable.width)
                        .coerceAtLeast(0)
                }
                .toMutableList()
        for (index in positions.lastIndex - 1 downTo 0) {
            positions[index] =
                positions[index].coerceAtMost(positions[index + 1] - gap - placeables[index].width).coerceAtLeast(0)
        }
        layout(width, placeables.maxOfOrNull { it.height } ?: 0) {
            placeables.forEachIndexed { index, placeable -> placeable.placeRelative(positions[index], 0) }
        }
    }
}

@Composable
private fun HealthConnectCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = ReportCardShape, color = Color.White) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.MonitorWeight, contentDescription = null, tint = ReportPrimary)
            Text("Health Connect Gewicht synchronisieren", modifier = Modifier.weight(1f))
            Button(onClick = onClick) { Text("Verbinden") }
        }
    }
}

@Composable
private fun WeightGoalProgress(
    startWeightKg: Double,
    currentWeightKg: Double?,
    targetWeightKg: Double,
    modifier: Modifier = Modifier,
) {
    val position = calculateWeightGoalPosition(startWeightKg, currentWeightKg, targetWeightKg)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Dein Ziel",
                style = MaterialTheme.typography.labelLarge,
                color = ReportMutedText,
                modifier = Modifier.weight(1f),
            )
            if (position != null && currentWeightKg != null) {
                Text(
                    text =
                        if (position >= 1.0) "Ziel erreicht"
                        else "noch ${formatWeight(abs(targetWeightKg - currentWeightKg))}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ReportPrimaryDark,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (position != null) {
            // Moving away from the target extends the bar to the left of the start marker.
            val startFraction = if (position < 0) (-position / (1 - position)).toFloat() else 0f
            val currentFraction = if (position < 0) 0f else position.coerceAtMost(1.0).toFloat()
            WeightGoalBar(
                position = position,
                startFraction = startFraction,
                currentFraction = currentFraction,
                startWeightKg = startWeightKg,
                currentWeightKg = currentWeightKg,
            )
            FractionLabels(fractions = listOf(startFraction, 1f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Start ${formatWeight(startWeightKg)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ReportMutedText,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = ReportPrimary,
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = formatWeight(targetWeightKg),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = ReportMutedText,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightGoalBar(
    position: Double,
    startFraction: Float,
    currentFraction: Float,
    startWeightKg: Double,
    currentWeightKg: Double?,
    modifier: Modifier = Modifier,
) {
    val description =
        if (position < 0 && currentWeightKg != null) {
            "${formatWeight(abs(currentWeightKg - startWeightKg))} weiter vom Ziel entfernt als zum Start"
        } else {
            "${(position.coerceIn(0.0, 1.0) * 100).roundToInt()} % des Weges zum Ziel geschafft"
        }
    Canvas(
        modifier =
            modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = description }
    ) {
        val trackHeight = 8.dp.toPx()
        val radius = CornerRadius(trackHeight / 2f)
        val trackTop = (size.height - trackHeight) / 2f
        drawRoundRect(
            color = ReportSoftButton,
            topLeft = Offset(0f, trackTop),
            size = Size(size.width, trackHeight),
            cornerRadius = radius,
        )
        if (position < 0) {
            val startX = startFraction * size.width
            drawRoundRect(
                color = ReportAwayFromGoal,
                topLeft = Offset(0f, trackTop),
                size = Size(startX, trackHeight),
                cornerRadius = radius,
            )
            drawLine(
                color = ReportText,
                start = Offset(startX, 0f),
                end = Offset(startX, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        } else if (currentFraction > 0f) {
            drawRoundRect(
                color = ReportPrimary,
                topLeft = Offset(0f, trackTop),
                size = Size(currentFraction * size.width, trackHeight),
                cornerRadius = radius,
            )
        }
        val dotRadius = 6.dp.toPx()
        val ringRadius = 8.dp.toPx()
        val dotX = (currentFraction * size.width).coerceIn(ringRadius, size.width - ringRadius)
        drawCircle(Color.White, radius = ringRadius, center = Offset(dotX, size.height / 2f))
        drawCircle(
            color = if (position < 0) ReportText else ReportPrimaryDark,
            radius = dotRadius,
            center = Offset(dotX, size.height / 2f),
        )
    }
}

/** A history row; weight entries carry their source, custom body values are always own entries. */
private data class HistoryItem(
    val key: String,
    val date: LocalDate,
    val value: Double,
    val isHidden: Boolean = false,
    val isFoodYouRecord: Boolean = true,
    val sourcePackageName: String? = null,
    val sourceDeviceType: Int? = null,
)

private fun DailyWeightEntry.toHistoryItem() =
    HistoryItem(
        key = id,
        date = date,
        value = weightKg,
        isHidden = isHidden,
        isFoodYouRecord = isFoodYouRecord,
        sourcePackageName = sourcePackageName,
        sourceDeviceType = sourceDeviceType,
    )

@Composable
private fun HistoryCard(
    items: List<HistoryItem>,
    unit: String,
    menuLabel: (HistoryItem) -> String,
    menuIcon: (HistoryItem) -> ImageVector,
    onMenuClick: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier,
    showChanges: Boolean = true,
) {
    val changesByDate = remember(items) {
        items
            .zipWithNext()
            .associate { (newer, older) -> newer.date to newer.value - older.value }
    }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val visibleItems = if (showAll) items else items.take(HistoryPreviewCount)
    Surface(
        modifier = modifier,
        shape = ReportCardShape,
        color = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            visibleItems.forEachIndexed { index, item ->
                val previous = visibleItems.getOrNull(index - 1)
                if (previous == null || previous.date.year != item.date.year || previous.date.month != item.date.month) {
                    Text(
                        text = formatMonthHeader(item.date),
                        style = MaterialTheme.typography.labelMedium,
                        color = ReportMutedText,
                        fontWeight = FontWeight.SemiBold,
                        modifier =
                            Modifier.padding(start = 18.dp, end = 18.dp, top = if (previous == null) 8.dp else 16.dp, bottom = 2.dp),
                    )
                } else {
                    HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = ReportDivider)
                }
                HistoryRow(
                    item = item,
                    unit = unit,
                    change = if (showChanges) changesByDate[item.date] else null,
                    menuLabel = menuLabel(item),
                    menuIcon = menuIcon(item),
                    onMenuClick = { onMenuClick(item) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (items.size > visibleItems.size) {
                TextButton(
                    onClick = { showAll = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = ReportPrimaryDark),
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Text("Alle ${items.size} Werte anzeigen")
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: HistoryItem,
    unit: String,
    change: Double?,
    menuLabel: String,
    menuIcon: ImageVector,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clickable(onClickLabel = "Optionen") { menuExpanded = true }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = formatShortDate(item.date),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ReportText,
                    fontWeight = FontWeight.Medium,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector =
                            if (item.isFoodYouRecord) Icons.Filled.Edit
                            else if (item.sourceDeviceType == HealthConnectScaleDeviceType) Icons.Filled.MonitorWeight
                            else Icons.Filled.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = ReportMutedText,
                    )
                    Spacer(Modifier.width(4.dp))
                    val appName = item.sourcePackageName?.let { sourceAppLabel(it) }
                    Text(
                        text = if (item.isFoodYouRecord) "FoodYou" else appName ?: "Health Connect",
                        style = MaterialTheme.typography.labelSmall,
                        color = ReportMutedText,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMeasurement(item.value, unit),
                    style = MaterialTheme.typography.titleMedium,
                    color = ReportText,
                    fontWeight = FontWeight.Bold,
                )
                if (change != null && abs(change) >= 0.05) {
                    Text(
                        text = formatSignedChange(change, unit),
                        style = MaterialTheme.typography.bodySmall,
                        color = ReportMutedText,
                    )
                }
            }
        }
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(menuLabel) },
                    leadingIcon = { Icon(imageVector = menuIcon, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onMenuClick()
                    },
                )
            }
        }
    }
}

/** Smooth curve through [points] that never overshoots between them (Fritsch–Carlson). */
private fun monotoneCurve(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    val count = points.size
    if (count == 1) return path
    val dx = FloatArray(count - 1) { points[it + 1].x - points[it].x }
    val slopes =
        FloatArray(count - 1) { if (dx[it] == 0f) 0f else (points[it + 1].y - points[it].y) / dx[it] }
    val tangents =
        FloatArray(count) { index ->
            when {
                index == 0 -> slopes[0]
                index == count - 1 -> slopes[count - 2]
                slopes[index - 1] * slopes[index] <= 0f -> 0f
                else -> (slopes[index - 1] + slopes[index]) / 2f
            }
        }
    for (index in 0 until count - 1) {
        if (slopes[index] == 0f) {
            tangents[index] = 0f
            tangents[index + 1] = 0f
            continue
        }
        val a = tangents[index] / slopes[index]
        val b = tangents[index + 1] / slopes[index]
        val length = a * a + b * b
        if (length > 9f) {
            val scale = 3f / sqrt(length)
            tangents[index] = scale * a * slopes[index]
            tangents[index + 1] = scale * b * slopes[index]
        }
    }
    for (index in 0 until count - 1) {
        val from = points[index]
        val to = points[index + 1]
        val third = dx[index] / 3f
        path.cubicTo(
            from.x + third,
            from.y + tangents[index] * third,
            to.x - third,
            to.y - tangents[index + 1] * third,
            to.x,
            to.y,
        )
    }
    return path
}

private fun WeightChartModel.nearestMeasurementIndex(x: Float, plotLeft: Float, plotWidth: Float): Int? =
    measurements.indices.minByOrNull { index ->
        abs(plotLeft + xFraction(measurements[index].date.toEpochDays().toDouble()) * plotWidth - x)
    }

private fun chartDescription(
    model: WeightChartModel,
    range: WeightChartRange,
    valueName: String,
    unit: String,
): String {
    val values = model.measurements.map { it.value }
    val title = if (valueName == WeightMeasurementName) "Gewichtsverlauf" else "Verlauf $valueName"
    return "$title, ${range.label}: ${values.size} Messungen zwischen " +
        "${formatMeasurement(values.minOrNull(), unit)} und ${formatMeasurement(values.maxOrNull(), unit)}"
}

private fun calculateBmi(weightKg: Double?, heightCm: Double?): Double? {
    val weight = weightKg?.takeIf { it > 0.0 } ?: return null
    val heightM = heightCm?.takeIf { it > 0.0 }?.div(100.0) ?: return null
    return weight / (heightM * heightM)
}

private fun bmiCategoryLabel(bmi: Double): String =
    when {
        bmi < 18.5 -> "Untergewicht"
        bmi < 25.0 -> "Normalgewicht"
        bmi < 30.0 -> "Übergewicht"
        else -> "Adipositas"
    }

private fun formatWeight(value: Double?): String = formatMeasurement(value, "kg")

private fun formatHeroValue(value: Double?, unit: String) =
    buildAnnotatedString {
        if (value == null) {
            append("-")
        } else {
            append(formatOneDecimal(value))
            if (unit.isNotBlank()) {
                withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium, color = ReportMutedText)) {
                    append(" $unit")
                }
            }
        }
    }

private fun formatWeightInput(value: Double?): String =
    value?.let { (round(it * 10.0) / 10.0).toString().replace('.', ',') } ?: ""

private fun formatAxisWeight(value: Double): String =
    if (value == round(value)) value.roundToInt().toString() else formatOneDecimal(value)

private fun formatWeightChangeSinceStart(deltaKg: Double): String {
    val value = formatWeightInput(abs(deltaKg))
    return if (deltaKg < 0) "$value kg abgenommen" else "$value kg zugenommen"
}

private fun formatSignedChange(delta: Double, unit: String): String {
    val sign = if (delta > 0) "+" else "-"
    return "$sign${formatMeasurement(abs(delta), unit)}"
}

private fun formatChangeSinceStart(delta: Double, unit: String): String =
    "${formatMeasurement(abs(delta), unit)} ${if (delta < 0) "weniger" else "mehr"} seit Start"

internal fun formatShortDate(date: LocalDate): String =
    "${germanWeekdayShort(date.dayOfWeek)}, ${date.day}. ${germanMonthShort(date.month.number)}"

private fun formatMonthHeader(date: LocalDate): String = "${germanMonthLong(date.month.number)} ${date.year}"

private fun formatChartTick(date: LocalDate, shortRange: Boolean): String =
    when {
        shortRange -> "${date.day}. ${germanMonthShort(date.month.number)}"
        date.month == Month.JANUARY -> date.year.toString()
        else -> germanMonthShort(date.month.number)
    }

private fun germanMonthLong(month: Int): String =
    when (month) {
        1 -> "Januar"
        2 -> "Februar"
        3 -> "März"
        4 -> "April"
        5 -> "Mai"
        6 -> "Juni"
        7 -> "Juli"
        8 -> "August"
        9 -> "September"
        10 -> "Oktober"
        11 -> "November"
        12 -> "Dezember"
        else -> ""
    }

private fun germanMonthShort(month: Int): String =
    when (month) {
        1 -> "Jan."
        2 -> "Feb."
        3 -> "März"
        4 -> "Apr."
        5 -> "Mai"
        6 -> "Juni"
        7 -> "Juli"
        8 -> "Aug."
        9 -> "Sep."
        10 -> "Okt."
        11 -> "Nov."
        12 -> "Dez."
        else -> ""
    }

private fun germanWeekdayShort(dayOfWeek: kotlinx.datetime.DayOfWeek): String =
    when (dayOfWeek) {
        kotlinx.datetime.DayOfWeek.MONDAY -> "Mo"
        kotlinx.datetime.DayOfWeek.TUESDAY -> "Di"
        kotlinx.datetime.DayOfWeek.WEDNESDAY -> "Mi"
        kotlinx.datetime.DayOfWeek.THURSDAY -> "Do"
        kotlinx.datetime.DayOfWeek.FRIDAY -> "Fr"
        kotlinx.datetime.DayOfWeek.SATURDAY -> "Sa"
        kotlinx.datetime.DayOfWeek.SUNDAY -> "So"
    }
