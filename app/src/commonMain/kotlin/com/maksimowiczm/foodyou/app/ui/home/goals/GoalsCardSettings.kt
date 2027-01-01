package com.maksimowiczm.foodyou.app.ui.home.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maksimowiczm.foodyou.app.ui.common.component.ArrowBackIconButton
import com.maksimowiczm.foodyou.common.domain.date.DateProvider
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.app.widget.CalorieGaugeWidgetPreview
import com.maksimowiczm.foodyou.app.widget.CalorieWidgetModel
import com.maksimowiczm.foodyou.app.widget.loadCalorieWidgetModel
import com.maksimowiczm.foodyou.app.widget.updateCalorieWidgetValues
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES
import com.maksimowiczm.foodyou.settings.domain.entity.DEFAULT_GOAL_GAUGE_STROKE_WIDTH_PERCENT
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_STEP
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_MARKER_GAP_DEGREES_STEP
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_SIZE_PERCENT_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_SIZE_PERCENT_STEP
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_STROKE_WIDTH_PERCENT_RANGE
import com.maksimowiczm.foodyou.settings.domain.entity.GOAL_GAUGE_STROKE_WIDTH_PERCENT_STEP
import com.maksimowiczm.foodyou.settings.domain.entity.GoalGaugeCapMarkerStyle
import com.maksimowiczm.foodyou.settings.domain.entity.Settings
import com.maksimowiczm.foodyou.settings.domain.entity.WeeklyDetailsStyle
import foodyou.app.generated.resources.*
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.qualifier.named

@Composable
internal fun GoalsCardSettings(
    onBack: () -> Unit,
    homeViewModelStoreOwner: ViewModelStoreOwner? = null,
    modifier: Modifier = Modifier,
) {
    val repository: UserPreferencesRepository<Settings> =
        koinInject(named(Settings::class.qualifiedName!!))
    val settings by repository.observe().collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    // The preview shows the day selected on the home screen with its real, possibly long values,
    // so other days can be tried there. Without the home screen it shows today.
    val viewModel: GoalsViewModel =
        if (homeViewModelStoreOwner != null) {
            koinViewModel(viewModelStoreOwner = homeViewModelStoreOwner)
        } else {
            val ownViewModel: GoalsViewModel = koinViewModel()
            val dateProvider: DateProvider = koinInject()
            LaunchedEffect(ownViewModel) { ownViewModel.setDate(dateProvider.now().date) }
            ownViewModel
        }
    // The widget always shows today, whichever day the card shows, and follows the settings.
    val widgetModel by
        produceState<CalorieWidgetModel?>(null, settings) {
            loadCalorieWidgetModel()?.let { value = it }
        }
    val selectedDay by viewModel.model.collectAsStateWithLifecycle()
    settings?.let { current ->
        GoalsCardSettingsContent(
            onBack = onBack,
            preview = selectedDay,
            widgetPreview = widgetModel,
            goalCardModeSwitchingEnabled = current.goalCardModeSwitchingEnabled,
            supplementalGoalsEnabled = current.supplementalGoalsEnabled,
            optimizedGoalEnabled = current.optimizedGoalEnabled,
            weeklyDetailsStyle = current.weeklyDetailsStyle,
            weeklyChartEnabled = current.weeklyChartEnabled,
            gaugeSizePercent = current.goalGaugeSizePercent,
            onModeSwitchingChange = { enabled ->
                scope.launch { repository.update { copy(goalCardModeSwitchingEnabled = enabled) } }
            },
            onSupplementalGoalsChange = { enabled ->
                scope.launch { repository.update { copy(supplementalGoalsEnabled = enabled) } }
            },
            onOptimizedGoalChange = { enabled ->
                scope.launch {
                    repository.update { copy(optimizedGoalEnabled = enabled) }
                    updateCalorieWidgetValues()
                }
            },
            onWeeklyDetailsStyleChange = { style ->
                scope.launch { repository.update { copy(weeklyDetailsStyle = style) } }
            },
            onWeeklyChartChange = { enabled ->
                scope.launch { repository.update { copy(weeklyChartEnabled = enabled) } }
            },
            onGaugeSizeChange = { percent ->
                scope.launch { repository.update { copy(goalGaugeSizePercent = percent) } }
            },
            gaugeStrokeWidthPercent = current.goalGaugeStrokeWidthPercent,
            onGaugeStrokeWidthChange = { percent ->
                scope.launch { repository.update { copy(goalGaugeStrokeWidthPercent = percent) } }
            },
            gaugeMarkerGapDegrees = current.goalGaugeMarkerGapDegrees,
            onGaugeMarkerGapChange = { degrees ->
                scope.launch { repository.update { copy(goalGaugeMarkerGapDegrees = degrees) } }
            },
            widgetGaugeMarkerGapDegrees = current.widgetGaugeMarkerGapDegrees,
            onWidgetGaugeMarkerGapChange = { degrees ->
                scope.launch {
                    repository.update { copy(widgetGaugeMarkerGapDegrees = degrees) }
                    updateCalorieWidgetValues()
                }
            },
            dietLabelSizePercent = current.goalGaugeDietLabelSizePercent,
            onDietLabelSizeChange = { percent ->
                scope.launch { repository.update { copy(goalGaugeDietLabelSizePercent = percent) } }
            },
            widgetDietLabelSizePercent = current.widgetGaugeDietLabelSizePercent,
            onWidgetDietLabelSizeChange = { percent ->
                scope.launch {
                    repository.update { copy(widgetGaugeDietLabelSizePercent = percent) }
                    updateCalorieWidgetValues()
                }
            },
            capMarkerStyle = current.goalGaugeCapMarkerStyle,
            onCapMarkerStyleChange = { style ->
                scope.launch {
                    repository.update { copy(goalGaugeCapMarkerStyle = style) }
                    updateCalorieWidgetValues()
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
internal fun GoalsCardSettingsContent(
    onBack: () -> Unit,
    preview: DaySummaryModel?,
    widgetPreview: CalorieWidgetModel? = null,
    goalCardModeSwitchingEnabled: Boolean,
    supplementalGoalsEnabled: Boolean,
    weeklyDetailsStyle: WeeklyDetailsStyle,
    weeklyChartEnabled: Boolean,
    gaugeSizePercent: Int,
    onModeSwitchingChange: (Boolean) -> Unit,
    onSupplementalGoalsChange: (Boolean) -> Unit,
    onWeeklyDetailsStyleChange: (WeeklyDetailsStyle) -> Unit,
    onWeeklyChartChange: (Boolean) -> Unit,
    onGaugeSizeChange: (Int) -> Unit,
    optimizedGoalEnabled: Boolean = true,
    onOptimizedGoalChange: (Boolean) -> Unit = {},
    gaugeStrokeWidthPercent: Int = DEFAULT_GOAL_GAUGE_STROKE_WIDTH_PERCENT,
    onGaugeStrokeWidthChange: (Int) -> Unit = {},
    gaugeMarkerGapDegrees: Int = DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
    onGaugeMarkerGapChange: (Int) -> Unit = {},
    widgetGaugeMarkerGapDegrees: Int = DEFAULT_GOAL_GAUGE_MARKER_GAP_DEGREES,
    onWidgetGaugeMarkerGapChange: (Int) -> Unit = {},
    dietLabelSizePercent: Int = DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
    onDietLabelSizeChange: (Int) -> Unit = {},
    widgetDietLabelSizePercent: Int = DEFAULT_GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT,
    onWidgetDietLabelSizeChange: (Int) -> Unit = {},
    capMarkerStyle: GoalGaugeCapMarkerStyle = GoalGaugeCapMarkerStyle.Teardrop,
    onCapMarkerStyleChange: (GoalGaugeCapMarkerStyle) -> Unit = {},
    initialSurface: CalorieRingSurface = CalorieRingSurface.Card,
    modifier: Modifier = Modifier,
) {
    var surface by rememberSaveable { mutableStateOf(initialSurface) }
    // The preview switches modes on its own, without changing the home card's mode.
    var previewMode by remember { mutableStateOf<GoalDisplayMode?>(null) }
    // The slider's value while dragging, so the preview follows it before it is saved.
    var draggedGaugeSizePercent by remember { mutableStateOf<Int?>(null) }
    val previewGaugeSizePercent = draggedGaugeSizePercent ?: gaugeSizePercent
    var draggedGaugeStrokeWidthPercent by remember { mutableStateOf<Int?>(null) }
    val previewGaugeStrokeWidthPercent = draggedGaugeStrokeWidthPercent ?: gaugeStrokeWidthPercent
    var draggedGaugeMarkerGapDegrees by remember { mutableStateOf<Int?>(null) }
    val previewGaugeMarkerGapDegrees = draggedGaugeMarkerGapDegrees ?: gaugeMarkerGapDegrees
    var draggedWidgetGaugeMarkerGapDegrees by remember { mutableStateOf<Int?>(null) }
    val shownWidgetGaugeMarkerGapDegrees =
        draggedWidgetGaugeMarkerGapDegrees ?: widgetGaugeMarkerGapDegrees
    var draggedDietLabelSizePercent by remember { mutableStateOf<Int?>(null) }
    val previewDietLabelSizePercent = draggedDietLabelSizePercent ?: dietLabelSizePercent
    var draggedWidgetDietLabelSizePercent by remember { mutableStateOf<Int?>(null) }
    val shownWidgetDietLabelSizePercent =
        draggedWidgetDietLabelSizePercent ?: widgetDietLabelSizePercent

    val previewArea: @Composable () -> Unit = {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SurfaceTabs(selected = surface, onSelect = { surface = it })
            when (surface) {
                CalorieRingSurface.Card ->
                    if (preview == null) {
                        GoalsCardSkeleton(
                            onClick = {},
                            onLongClick = {},
                            gaugeSizePercent = previewGaugeSizePercent,
                        )
                    } else {
                        CompositionLocalProvider(
                            LocalGoalGaugeCapMarkerStyle provides capMarkerStyle
                        ) {
                            GoalsCard(
                                energy = preview.energy,
                                burnedEnergy = preview.burnedEnergy,
                                netEnergy = preview.netEnergy,
                                energyGoal = preview.energyGoal,
                                showEnergyGoalValue = preview.showEnergyGoalValue,
                                goalCardModeSwitchingEnabled = goalCardModeSwitchingEnabled,
                                supplementalGoalsEnabled = supplementalGoalsEnabled,
                                optimizedGoalEnabled = optimizedGoalEnabled,
                                goalDisplayMode = previewMode ?: preview.goalDisplayMode,
                                onSelectGoalDisplayMode = { previewMode = it },
                                goalDisplaySummaries = preview.goalDisplaySummaries,
                                dietGoalDisplayModeEnabled = preview.dietGoalDisplayModeEnabled,
                                proteins = preview.proteins,
                                proteinsGoal = preview.proteinsGoal,
                                carbohydrates = preview.carbohydrates,
                                carbohydratesGoal = preview.carbohydratesGoal,
                                fats = preview.fats,
                                fatsGoal = preview.fatsGoal,
                                header = preview.header,
                                todayRemainingEnergy = preview.todayRemainingEnergy,
                                onClick = {},
                                onLongClick = {},
                                gaugeSizePercent = previewGaugeSizePercent,
                                gaugeStrokeWidthPercent = previewGaugeStrokeWidthPercent,
                                dietLabelSizePercent = previewDietLabelSizePercent,
                                gaugeMarkerGapDegrees = previewGaugeMarkerGapDegrees,
                            )
                        }
                    }
                // As tall as the plain card, so the settings below stay put when switching.
                CalorieRingSurface.Widget ->
                    Box(
                        modifier = Modifier.fillMaxWidth().height(WidgetPreviewHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        widgetPreview?.let {
                            CalorieGaugeWidgetPreview(
                                it.copy(
                                    markerGapDegrees = shownWidgetGaugeMarkerGapDegrees,
                                    dietLabelSizePercent = shownWidgetDietLabelSizePercent,
                                    capMarkerStyle = capMarkerStyle,
                                )
                            )
                        }
                    }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.headline_goals_card)) },
                navigationIcon = { ArrowBackIconButton(onBack) },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(top = paddingValues.calculateTopPadding())
        ) {
            // The preview stays in full view while the settings scroll. A low window, such as a
            // phone on its side, has no room for both, so there it scrolls with them.
            val previewPinned = maxHeight >= PinnedPreviewMinHeight
            Column(modifier = Modifier.fillMaxSize()) {
                if (previewPinned) {
                    previewArea()
                    HorizontalDivider()
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding =
                        PaddingValues(
                            bottom = paddingValues.calculateBottomPadding() + 16.dp
                        ),
                ) {
                    if (!previewPinned) item { previewArea() }
                    when (surface) {
                        CalorieRingSurface.Card -> {
                            item {
                                SettingsHeader(stringResource(Res.string.headline_only_card))
                            }
                            item {
                                GaugeSliderSetting(
                                    title = stringResource(Res.string.goal_gauge_size_title),
                                    value = previewGaugeSizePercent,
                                    valueText = "$previewGaugeSizePercent %",
                                    range = GOAL_GAUGE_SIZE_PERCENT_RANGE,
                                    step = GOAL_GAUGE_SIZE_PERCENT_STEP,
                                    onDrag = { draggedGaugeSizePercent = it },
                                    onDragFinished = {
                                        draggedGaugeSizePercent?.let(onGaugeSizeChange)
                                        draggedGaugeSizePercent = null
                                    },
                                )
                            }
                            item {
                                GaugeSliderSetting(
                                    title = stringResource(Res.string.goal_gauge_stroke_width_title),
                                    value = previewGaugeStrokeWidthPercent,
                                    valueText = "$previewGaugeStrokeWidthPercent %",
                                    range = GOAL_GAUGE_STROKE_WIDTH_PERCENT_RANGE,
                                    step = GOAL_GAUGE_STROKE_WIDTH_PERCENT_STEP,
                                    onDrag = { draggedGaugeStrokeWidthPercent = it },
                                    onDragFinished = {
                                        draggedGaugeStrokeWidthPercent?.let(onGaugeStrokeWidthChange)
                                        draggedGaugeStrokeWidthPercent = null
                                    },
                                )
                            }
                            // The diet value only sits in the ring's opening without the Optimized goal.
                            if (!optimizedGoalEnabled) {
                                item {
                                    GaugeSliderSetting(
                                        title = stringResource(Res.string.goal_gauge_diet_label_size_title),
                                        value = previewDietLabelSizePercent,
                                        valueText = "$previewDietLabelSizePercent %",
                                        range = GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE,
                                        step = GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_STEP,
                                        onDrag = { draggedDietLabelSizePercent = it },
                                        onDragFinished = {
                                            draggedDietLabelSizePercent?.let(onDietLabelSizeChange)
                                            draggedDietLabelSizePercent = null
                                        },
                                    )
                                }
                            }
                            item {
                                GaugeSliderSetting(
                                    title = stringResource(Res.string.goal_gauge_marker_gap_title),
                                    value = previewGaugeMarkerGapDegrees,
                                    valueText = "$previewGaugeMarkerGapDegrees°",
                                    range = GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE,
                                    step = GOAL_GAUGE_MARKER_GAP_DEGREES_STEP,
                                    onDrag = { draggedGaugeMarkerGapDegrees = it },
                                    onDragFinished = {
                                        draggedGaugeMarkerGapDegrees?.let(onGaugeMarkerGapChange)
                                        draggedGaugeMarkerGapDegrees = null
                                    },
                                )
                            }
                            item {
                                GoalCardSettingSwitch(
                                    title = stringResource(Res.string.goal_card_mode_switching_title),
                                    checked = goalCardModeSwitchingEnabled,
                                    onCheckedChange = onModeSwitchingChange,
                                )
                            }
                            item {
                                GoalCardSettingSwitch(
                                    title =
                                        stringResource(
                                            if (optimizedGoalEnabled) Res.string.supplemental_goals_title
                                            else Res.string.supplemental_goals_diet_title
                                        ),
                                    checked = supplementalGoalsEnabled,
                                    onCheckedChange = onSupplementalGoalsChange,
                                )
                            }
                            item {
                                GoalCardSettingSwitch(
                                    title = stringResource(Res.string.weekly_chart_title),
                                    checked = weeklyChartEnabled,
                                    onCheckedChange = onWeeklyChartChange,
                                )
                            }
                            item {
                                WeeklyDetailsStyleSetting(
                                    style = weeklyDetailsStyle,
                                    onChange = onWeeklyDetailsStyleChange,
                                )
                            }
                        }
                        CalorieRingSurface.Widget -> {
                            item {
                                SettingsHeader(stringResource(Res.string.headline_only_widget))
                            }
                            if (!optimizedGoalEnabled) {
                                item {
                                    GaugeSliderSetting(
                                        title = stringResource(Res.string.goal_gauge_diet_label_size_title),
                                        value = shownWidgetDietLabelSizePercent,
                                        valueText = "$shownWidgetDietLabelSizePercent %",
                                        range = GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_RANGE,
                                        step = GOAL_GAUGE_DIET_LABEL_SIZE_PERCENT_STEP,
                                        onDrag = { draggedWidgetDietLabelSizePercent = it },
                                        onDragFinished = {
                                            draggedWidgetDietLabelSizePercent?.let(onWidgetDietLabelSizeChange)
                                            draggedWidgetDietLabelSizePercent = null
                                        },
                                    )
                                }
                            }
                            item {
                                GaugeSliderSetting(
                                    title = stringResource(Res.string.goal_gauge_marker_gap_title),
                                    value = shownWidgetGaugeMarkerGapDegrees,
                                    valueText = "$shownWidgetGaugeMarkerGapDegrees°",
                                    range = GOAL_GAUGE_MARKER_GAP_DEGREES_RANGE,
                                    step = GOAL_GAUGE_MARKER_GAP_DEGREES_STEP,
                                    onDrag = { draggedWidgetGaugeMarkerGapDegrees = it },
                                    onDragFinished = {
                                        draggedWidgetGaugeMarkerGapDegrees?.let(onWidgetGaugeMarkerGapChange)
                                        draggedWidgetGaugeMarkerGapDegrees = null
                                    },
                                )
                            }
                        }
                    }
                    item { SettingsHeader(stringResource(Res.string.headline_card_and_widget)) }
                    item {
                        CapMarkerStyleSetting(
                            style = capMarkerStyle,
                            onChange = onCapMarkerStyleChange,
                        )
                    }
                    item {
                        GoalCardSettingSwitch(
                            title = stringResource(Res.string.optimized_goal_enabled_title),
                            checked = optimizedGoalEnabled,
                            onCheckedChange = onOptimizedGoalChange,
                        )
                    }
                }
            }
        }
    }
}

/** What the settings page previews and sets: the ring on the home screen's card or the widget's. */
internal enum class CalorieRingSurface {
    Card,
    Widget,
}

/** The height of the card without the mode buttons, a legend or a resized ring. */
private val WidgetPreviewHeight = 286.dp

/** The least height below the app bar that fits the preview and a few settings under it. */
private val PinnedPreviewMinHeight = 560.dp

/** Every setting takes at least this height, so it stays easy to hit. */
private val SettingMinHeight = 48.dp

@Composable
private fun SurfaceTabs(selected: CalorieRingSurface, onSelect: (CalorieRingSurface) -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                .padding(horizontal = 4.dp)
                .selectableGroup()
    ) {
        CalorieRingSurface.entries.forEach { surface ->
            val isSelected = surface == selected
            Box(
                modifier =
                    Modifier.weight(1f)
                        .heightIn(min = SettingMinHeight)
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(surface) },
                        )
                        .padding(vertical = 4.dp)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceContainerLowest
                            else Color.Transparent,
                            CircleShape,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        stringResource(
                            when (surface) {
                                CalorieRingSurface.Card -> Res.string.goals_card_surface_card
                                CalorieRingSurface.Widget -> Res.string.goals_card_surface_widget
                            }
                        ),
                    color =
                        if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
        modifier =
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics {
                heading()
            },
    )
}

/** One line of the page: the setting's name and its control or value at the end. */
@Composable
private fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = SettingMinHeight)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/**
 * A setting of the ring, picked in [step]s across [range]: its name, a thin slider and its value in
 * one line.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GaugeSliderSetting(
    title: String,
    value: Int,
    valueText: String,
    range: IntRange,
    step: Int,
    onDrag: (Int) -> Unit,
    onDragFinished: () -> Unit,
) {
    val valueRange = range.first.toFloat()..range.last.toFloat()
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = SettingMinHeight)
                .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.32f),
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onDrag(it.roundToInt()) },
            onValueChangeFinished = onDragFinished,
            valueRange = valueRange,
            steps = (range.last - range.first) / step - 1,
            modifier =
                Modifier.weight(0.52f).semantics {
                    contentDescription = title
                    stateDescription = valueText
                },
            thumb = {
                Box(Modifier.size(16.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            },
            track = {
                val fraction =
                    (value - range.first).toFloat() / (range.last - range.first)
                Box(
                    Modifier.fillMaxWidth()
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                ) {
                    Box(
                        Modifier.fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            },
        )
        Text(
            text = valueText,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.16f),
        )
    }
}

/** A setting with a few named values, picked from a menu that opens on its line. */
@Composable
private fun <T> MenuSetting(
    title: String,
    value: T,
    entries: List<T>,
    label: @Composable (T) -> String,
    onChange: (T) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    SettingRow(title = title, modifier = Modifier.clickable { expanded = true }) {
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label(value),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                entries.forEach { entry ->
                    DropdownMenuItem(
                        text = { Text(label(entry)) },
                        onClick = {
                            onChange(entry)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyDetailsStyleSetting(
    style: WeeklyDetailsStyle,
    onChange: (WeeklyDetailsStyle) -> Unit,
) {
    MenuSetting(
        title = stringResource(Res.string.headline_weekly_details_style),
        value = style,
        entries = WeeklyDetailsStyle.entries,
        label = { it.label() },
        onChange = onChange,
    )
}

/** Picks how a goal off the ring is marked on the ring's end cap, for the card and the widget. */
@Composable
private fun CapMarkerStyleSetting(
    style: GoalGaugeCapMarkerStyle,
    onChange: (GoalGaugeCapMarkerStyle) -> Unit,
) {
    MenuSetting(
        title = stringResource(Res.string.goal_gauge_cap_marker_title),
        value = style,
        entries = GoalGaugeCapMarkerStyle.entries,
        label = { it.label() },
        onChange = onChange,
    )
}

@Composable
private fun GoalGaugeCapMarkerStyle.label(): String =
    when (this) {
        GoalGaugeCapMarkerStyle.Teardrop -> stringResource(Res.string.goal_gauge_cap_marker_teardrop)
        GoalGaugeCapMarkerStyle.Diamond -> stringResource(Res.string.goal_gauge_cap_marker_diamond)
        GoalGaugeCapMarkerStyle.Bracket -> stringResource(Res.string.goal_gauge_cap_marker_bracket)
        GoalGaugeCapMarkerStyle.Sign -> stringResource(Res.string.goal_gauge_cap_marker_sign)
    }

@Composable
private fun WeeklyDetailsStyle.label(): String =
    when (this) {
        WeeklyDetailsStyle.Table -> stringResource(Res.string.weekly_details_style_table)
        WeeklyDetailsStyle.DifferenceBars -> stringResource(Res.string.weekly_details_style_bars)
    }

/** Shrinks the switches a little, so they do not outweigh the thin sliders. */
private const val SwitchScale = 0.75f

@Composable
private fun GoalCardSettingSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingRow(
        title = title,
        modifier =
            Modifier.toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier =
                Modifier.graphicsLayer {
                    scaleX = SwitchScale
                    scaleY = SwitchScale
                    transformOrigin = TransformOrigin(1f, 0.5f)
                },
        )
    }
}
