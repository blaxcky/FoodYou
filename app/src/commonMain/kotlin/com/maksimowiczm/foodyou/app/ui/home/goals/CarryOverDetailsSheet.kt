package com.maksimowiczm.foodyou.app.ui.home.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maksimowiczm.foodyou.common.compose.utility.LocalDateFormatter
import foodyou.app.generated.resources.Res
import foodyou.app.generated.resources.neutral_today_short
import foodyou.app.generated.resources.weekly_carry_over
import foodyou.app.generated.resources.weekly_carry_over_chart_title
import foodyou.app.generated.resources.weekly_carry_over_day_above
import foodyou.app.generated.resources.weekly_carry_over_day_below
import foodyou.app.generated.resources.weekly_carry_over_day_drops
import foodyou.app.generated.resources.weekly_carry_over_day_on_goal
import foodyou.app.generated.resources.weekly_carry_over_day_paid_off
import foodyou.app.generated.resources.weekly_carry_over_details_expired
import foodyou.app.generated.resources.weekly_carry_over_details_open
import foodyou.app.generated.resources.weekly_carry_over_details_progress
import foodyou.app.generated.resources.weekly_carry_over_details_reachable
import foodyou.app.generated.resources.weekly_carry_over_discard
import foodyou.app.generated.resources.weekly_carry_over_goal_higher
import foodyou.app.generated.resources.weekly_carry_over_goal_limited
import foodyou.app.generated.resources.weekly_carry_over_goal_lower
import foodyou.app.generated.resources.weekly_carry_over_goal_same
import foodyou.app.generated.resources.weekly_carry_over_goal_today
import foodyou.app.generated.resources.weekly_carry_over_legend_old
import foodyou.app.generated.resources.weekly_carry_over_legend_planned
import foodyou.app.generated.resources.weekly_carry_over_legend_week
import foodyou.app.generated.resources.weekly_carry_over_paid_off
import foodyou.app.generated.resources.weekly_carry_over_plan_balanced
import foodyou.app.generated.resources.weekly_carry_over_plan_drops
import foodyou.app.generated.resources.weekly_carry_over_plan_expires
import foodyou.app.generated.resources.weekly_carry_over_plan_moves_on
import foodyou.app.generated.resources.weekly_carry_over_plan_paid_off
import foodyou.app.generated.resources.weekly_carry_over_plan_week_open
import foodyou.app.generated.resources.weekly_carry_over_week_ahead
import foodyou.app.generated.resources.weekly_carry_over_week_ahead_description
import foodyou.app.generated.resources.weekly_carry_over_week_surplus
import foodyou.app.generated.resources.weekly_carry_over_week_surplus_moves_on
import foodyou.app.generated.resources.weekly_carry_over_week_surplus_next
import foodyou.app.generated.resources.weekly_carry_over_week_surplus_now
import foodyou.app.generated.resources.weekly_carry_over_week_surplus_past
import foodyou.app.generated.resources.weekly_carry_over_without
import kotlin.math.abs
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.stringResource

private val CarryOverPaidOffColor = Color(0xFF3B8F5C)
private val CarryOverHatchColor = WeeklyOverGoalTextColor
private val CarryOverHatchBackgroundColor = Color(0xFFF3DDE2)
private val CarryOverSelectedDayColor = Color(0xFFEDF3F8)
private val CarryOverGoalBoxColor = Color(0xFFFFF6E0)
private val CarryOverGoalBoxTextColor = Color(0xFF6B4800)
private val CarryOverMaxBarHeight = 88.dp
private val CarryOverBarWidth = 20.dp
private val CarryOverDiscardRowMinWidth = 300.dp
private const val CarryOverPlannedAlpha = 0.45f

/** What became of the surplus taken over from last week and what it does to today's diet goal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CarryOverDetailsSheet(
    carryOverKcal: Int,
    progress: DietCarryOverProgress,
    today: LocalDate,
    onDrop: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = GoalsCardColor,
        contentColor = GoalsTextColor,
    ) {
        CarryOverDetails(
            carryOverKcal = carryOverKcal,
            progress = progress,
            today = today,
            onDrop = onDrop,
            modifier =
                Modifier.verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
        )
    }
}

@Composable
internal fun CarryOverDetails(
    carryOverKcal: Int,
    progress: DietCarryOverProgress,
    today: LocalDate,
    onDrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.weekly_carry_over),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        CarryOverStatus(carryOverKcal, progress)
        if (progress.weekBalanceKcal != 0) {
            Column {
                HorizontalDivider(color = GoalsTrackColor)
                CarryOverWeekBalance(progress)
                HorizontalDivider(color = GoalsTrackColor)
            }
        }
        CarryOverDays(carryOverKcal, progress.days, today)
        progress.goal?.let { goal ->
            CarryOverGoalBox(goal)
            if (progress.openKcal > 0) CarryOverDiscard(goal, onDrop)
        }
    }
}

/** How much is still open, with a bar of the part already paid off. */
@Composable
private fun CarryOverStatus(carryOverKcal: Int, progress: DietCarryOverProgress) {
    val openKcal = progress.openKcal
    val paidKcal = (carryOverKcal - openKcal).coerceAtLeast(0)
    val running = progress.goal != null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text =
                    if (openKcal == 0) stringResource(Res.string.weekly_carry_over_paid_off)
                    else "${openKcal.digits()} kcal",
                color = if (openKcal == 0) DietGoalReachedTextColor else WeeklyOverGoalTextColor,
                style =
                    MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = interNumberFontFamily(),
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.5).sp,
                    ),
                modifier = Modifier.alignByBaseline(),
            )
            if (openKcal > 0) {
                Text(
                    text =
                        stringResource(
                            if (running) Res.string.weekly_carry_over_details_open
                            else Res.string.weekly_carry_over_details_expired
                        ),
                    color = GoalsMutedTextColor,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (paidKcal > 0) {
                Box(
                    Modifier.weight(paidKcal.toFloat())
                        .fillMaxHeight()
                        .background(CarryOverPaidOffColor)
                )
            }
            if (openKcal > 0) {
                Box(Modifier.weight(openKcal.toFloat()).fillMaxHeight().hatched())
            }
        }
        Text(
            text =
                stringResource(
                    Res.string.weekly_carry_over_details_progress,
                    paidKcal.digits(),
                    carryOverKcal.digits(),
                ),
            color = GoalsMutedTextColor,
            style = MaterialTheme.typography.labelMedium,
        )
        val expiringKcal = progress.days.lastOrNull()?.openCarryOverKcal ?: 0
        if (running && expiringKcal > 0) {
            Text(
                text =
                    stringResource(
                        Res.string.weekly_carry_over_details_reachable,
                        (openKcal - expiringKcal).coerceAtLeast(0).digits(),
                        expiringKcal.digits(),
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The week's own surplus, or its lead once the old one is paid off. */
@Composable
private fun CarryOverWeekBalance(progress: DietCarryOverProgress) {
    val ahead = progress.weekBalanceKcal < 0
    val movesOnKcal = progress.days.lastOrNull()?.openWeekSurplusKcal ?: 0
    Row(
        modifier =
            Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics(
                mergeDescendants = true
            ) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(12.dp)
                .background(
                    if (ahead) WeeklyColumnUnderBarColor else WeeklyOverGoalBarColor,
                    RoundedCornerShape(3.dp),
                )
        )
        Column(Modifier.weight(1f)) {
            Text(
                text =
                    stringResource(
                        if (ahead) Res.string.weekly_carry_over_week_ahead
                        else Res.string.weekly_carry_over_week_surplus
                    ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text =
                    when {
                        ahead -> stringResource(Res.string.weekly_carry_over_week_ahead_description)
                        progress.goal == null ->
                            stringResource(Res.string.weekly_carry_over_week_surplus_past)
                        movesOnKcal > 0 ->
                            stringResource(
                                Res.string.weekly_carry_over_week_surplus_moves_on,
                                movesOnKcal.digits(),
                            )
                        progress.openKcal > 0 ->
                            stringResource(Res.string.weekly_carry_over_week_surplus_next)
                        else -> stringResource(Res.string.weekly_carry_over_week_surplus_now)
                    },
                color = GoalsMutedTextColor,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Text(
            text = "${progress.weekBalanceKcal.signedGroupedDigits()} kcal",
            color = if (ahead) DietGoalReachedTextColor else WeeklyOverGoalTextColor,
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = interNumberFontFamily(),
                    fontWeight = FontWeight.Medium,
                ),
            maxLines = 1,
        )
    }
}

/**
 * What is open at the end of each day: the surplus taken over at the bottom, hatched, and the week's
 * own on top. The days ahead are pale; the selected day is put into words below.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CarryOverDays(carryOverKcal: Int, days: List<DietCarryOverDay>, today: LocalDate) {
    if (days.isEmpty()) return
    val initialIndex = days.indexOfFirst { it.date == today }.takeIf { it >= 0 } ?: days.lastIndex
    var selectedIndex by rememberSaveable(days.first().date.toString()) { mutableIntStateOf(initialIndex) }
    val maxOpen = days.maxOf { it.openCarryOverKcal + it.openWeekSurplusKcal }.coerceAtLeast(1)
    val descriptions = days.mapIndexed { index, day ->
        day.description(
            previousCarryOverKcal = days.getOrNull(index - 1)?.openCarryOverKcal ?: carryOverKcal,
            isToday = day.date == today,
            isLast = index == days.lastIndex,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.weekly_carry_over_chart_title),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CarryOverLegendItem(stringResource(Res.string.weekly_carry_over_legend_old)) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).hatched())
            }
            CarryOverLegendItem(stringResource(Res.string.weekly_carry_over_legend_week)) {
                Box(
                    Modifier.size(12.dp).background(WeeklyOverGoalBarColor, RoundedCornerShape(3.dp))
                )
            }
            if (days.any { it.planned }) {
                CarryOverLegendItem(stringResource(Res.string.weekly_carry_over_legend_planned)) {
                    Box(
                        Modifier.size(12.dp)
                            .alpha(CarryOverPlannedAlpha)
                            .background(WeeklyOverGoalBarColor, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
            days.forEachIndexed { index, day ->
                CarryOverDayColumn(
                    day = day,
                    maxOpenKcal = maxOpen,
                    isToday = day.date == today,
                    selected = index == selectedIndex,
                    description = descriptions[index],
                    onClick = { selectedIndex = index },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
        Text(
            text = descriptions[selectedIndex.coerceIn(descriptions.indices)],
            style = MaterialTheme.typography.bodyMedium,
            // Two lines stay reserved so the sheet does not jump between the days.
            minLines = 2,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun CarryOverDayColumn(
    day: DietCarryOverDay,
    maxOpenKcal: Int,
    isToday: Boolean,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openKcal = day.openCarryOverKcal + day.openWeekSurplusKcal
    val barAlpha = if (day.planned) CarryOverPlannedAlpha else 1f
    val dayName =
        LocalDateFormatter.current.weekDayNamesShort[day.date.dayOfWeek.isoDayNumber - 1]
            .trimEnd('.')
    fun barHeight(kcal: Int) = (CarryOverMaxBarHeight * (kcal.toFloat() / maxOpenKcal)).coerceAtLeast(3.dp)

    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) CarryOverSelectedDayColor else Color.Transparent)
                .selectable(selected = selected, onClick = onClick)
                .clearAndSetSemantics { contentDescription = description }
                .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Bottom),
    ) {
        Text(
            text = openKcal.digits(),
            fontFamily = interNumberFontFamily(),
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = 1,
            softWrap = false,
        )
        if (day.openWeekSurplusKcal > 0) {
            Box(
                Modifier.size(CarryOverBarWidth, barHeight(day.openWeekSurplusKcal))
                    .alpha(barAlpha)
                    .background(WeeklyOverGoalBarColor, RoundedCornerShape(4.dp, 4.dp, 1.dp, 1.dp))
            )
        }
        if (day.openCarryOverKcal > 0) {
            Box(
                Modifier.size(CarryOverBarWidth, barHeight(day.openCarryOverKcal))
                    .alpha(barAlpha)
                    .clip(RoundedCornerShape(2.dp))
                    .hatched()
            )
        }
        Box(
            Modifier.size(28.dp, 2.dp)
                .background(
                    if (openKcal == 0) CarryOverPaidOffColor else WeeklyGoalLineColor,
                    RoundedCornerShape(1.dp),
                )
        )
        Text(
            text = dayName,
            color = if (day.planned && !isToday) GoalsMutedTextColor else GoalsTextColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun CarryOverLegendItem(label: String, swatch: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        swatch()
        Text(
            text = label,
            color = GoalsMutedTextColor,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** What the day did, or will do on its goal, to what is open. */
@Composable
private fun DietCarryOverDay.description(
    previousCarryOverKcal: Int,
    isToday: Boolean,
    isLast: Boolean,
): String {
    val name =
        if (isToday) stringResource(Res.string.neutral_today_short)
        else LocalDateFormatter.current.weekDayNames[date.dayOfWeek.isoDayNumber - 1]
    val sentences = mutableListOf<String>()
    when {
        goalKcal != null && isLast && openCarryOverKcal + openWeekSurplusKcal > 0 -> Unit
        goalKcal != null && openCarryOverKcal > 0 ->
            sentences +=
                stringResource(
                    Res.string.weekly_carry_over_plan_drops,
                    name,
                    goalKcal.digits(),
                    openCarryOverKcal.digits(),
                )
        goalKcal != null && previousCarryOverKcal > 0 ->
            sentences +=
                stringResource(
                    Res.string.weekly_carry_over_plan_paid_off,
                    name,
                    goalKcal.digits(),
                )
        goalKcal != null && openWeekSurplusKcal > 0 ->
            sentences +=
                stringResource(
                    Res.string.weekly_carry_over_plan_week_open,
                    name,
                    goalKcal.digits(),
                    openWeekSurplusKcal.digits(),
                )
        goalKcal != null ->
            sentences +=
                stringResource(
                    Res.string.weekly_carry_over_plan_balanced,
                    name,
                    goalKcal.digits(),
                )
        balanceKcal > 0 ->
            sentences +=
                stringResource(Res.string.weekly_carry_over_day_above, name, balanceKcal.digits())
        balanceKcal < 0 -> {
            sentences +=
                stringResource(
                    Res.string.weekly_carry_over_day_below,
                    name,
                    abs(balanceKcal).digits(),
                )
            if (openCarryOverKcal > 0) {
                sentences +=
                    stringResource(
                        Res.string.weekly_carry_over_day_drops,
                        previousCarryOverKcal.digits(),
                        openCarryOverKcal.digits(),
                    )
            } else if (previousCarryOverKcal > 0) {
                sentences += stringResource(Res.string.weekly_carry_over_day_paid_off)
            }
        }
        else -> sentences += stringResource(Res.string.weekly_carry_over_day_on_goal, name)
    }
    if (isLast && planned) {
        if (openCarryOverKcal > 0) {
            sentences +=
                stringResource(Res.string.weekly_carry_over_plan_expires, openCarryOverKcal.digits())
        }
        if (openWeekSurplusKcal > 0) {
            sentences +=
                stringResource(
                    Res.string.weekly_carry_over_plan_moves_on,
                    openWeekSurplusKcal.digits(),
                )
        }
    }
    return sentences.joinToString(" ")
}

@Composable
private fun CarryOverGoalBox(goal: DietCarryOverGoal) {
    val reductionKcal = goal.plainGoalKcal - goal.goalKcal
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .background(CarryOverGoalBoxColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(Res.string.weekly_carry_over_goal_today),
            color = CarryOverGoalBoxTextColor,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            text = "${goal.goalKcal.digits()} kcal",
            style =
                MaterialTheme.typography.titleLarge.copy(fontFamily = interNumberFontFamily()),
        )
        Text(
            text =
                when {
                    goal.limitedToDeficitKcal != null ->
                        stringResource(
                            Res.string.weekly_carry_over_goal_limited,
                            goal.limitedToDeficitKcal.digits(),
                        )
                    reductionKcal == 0 -> stringResource(Res.string.weekly_carry_over_goal_same)
                    else ->
                        stringResource(
                            if (reductionKcal > 0) Res.string.weekly_carry_over_goal_lower
                            else Res.string.weekly_carry_over_goal_higher,
                            abs(reductionKcal).digits(),
                            goal.plainGoalKcal.digits(),
                        )
                },
            color = CarryOverGoalBoxTextColor,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** Dropping the surplus, next to what that would do to today's goal; stacked where space is tight. */
@Composable
private fun CarryOverDiscard(goal: DietCarryOverGoal, onDrop: () -> Unit) {
    val effect: @Composable (Modifier) -> Unit = { modifier ->
        Text(
            text =
                stringResource(
                    Res.string.weekly_carry_over_without,
                    goal.withoutCarryOverKcal.digits(),
                ),
            color = GoalsMutedTextColor,
            style = MaterialTheme.typography.labelMedium,
            modifier = modifier,
        )
    }
    val button: @Composable (Modifier) -> Unit = { modifier ->
        FilledTonalButton(
            onClick = onDrop,
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = GoalsTrackColor,
                    contentColor = GoalsProgressColor,
                ),
            modifier = modifier.heightIn(min = 44.dp),
        ) {
            Text(stringResource(Res.string.weekly_carry_over_discard))
        }
    }
    BoxWithConstraints {
        if (maxWidth < CarryOverDiscardRowMinWidth * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                effect(Modifier)
                button(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                effect(Modifier.weight(1f))
                button(Modifier)
            }
        }
    }
}

/** Grouped digits that never wrap inside the number. */
private fun Int.digits(): String = toString().groupDigits().replace(' ', '\u00A0')

/** Diagonal stripes, which tell the old surplus apart from the week's own without relying on color. */
private fun Modifier.hatched(): Modifier = clipToBounds().drawBehind {
    drawRect(CarryOverHatchBackgroundColor)
    val step = 5.dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(
            color = CarryOverHatchColor,
            start = Offset(x, size.height),
            end = Offset(x + size.height, 0f),
            strokeWidth = 1.5.dp.toPx(),
        )
        x += step
    }
}
